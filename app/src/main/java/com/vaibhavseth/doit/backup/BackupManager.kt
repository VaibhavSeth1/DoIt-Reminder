package com.vaibhavseth.doit.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.vaibhavseth.doit.data.local.DoItDatabase
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.AttachmentType
import com.vaibhavseth.doit.data.local.entity.CategoryEntity
import com.vaibhavseth.doit.data.local.entity.ChecklistItemEntity
import com.vaibhavseth.doit.data.local.entity.HistoryEntity
import com.vaibhavseth.doit.data.local.entity.HistoryEventType
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.data.local.entity.OccurrenceState
import com.vaibhavseth.doit.data.local.entity.PreferenceEntity
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.RecurrenceEndType
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import com.vaibhavseth.doit.data.local.entity.ReminderOccurrenceEntity
import com.vaibhavseth.doit.data.local.entity.ReminderStatus
import com.vaibhavseth.doit.data.local.entity.ReminderTagCrossRef
import com.vaibhavseth.doit.data.local.entity.TagEntity
import com.vaibhavseth.doit.data.local.entity.TimerSessionEntity
import com.vaibhavseth.doit.data.local.entity.TimerState
import com.vaibhavseth.doit.data.local.entity.VoiceNoteEntity
import com.vaibhavseth.doit.data.repository.ReminderRepository
import com.vaibhavseth.doit.media.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupResult(
    val success: Boolean,
    val message: String,
    val remindersCount: Int = 0,
    val mediaCount: Int = 0
)

class BackupManager(
    private val context: Context,
    private val db: DoItDatabase,
    private val mediaRepository: MediaRepository,
    private val reminderRepository: ReminderRepository
) {
    private val localBackupsDir: File
        get() = File(context.filesDir, "backups").apply { mkdirs() }

    fun listLocalBackups(): List<File> {
        return localBackupsDir.listFiles { f -> f.isFile && f.name.endsWith(".zip") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun deleteLocalBackup(file: File): Boolean {
        return runCatching { file.delete() }.getOrDefault(false)
    }

    suspend fun exportToLocalBackup(): BackupResult = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val destFile = File(localBackupsDir, "doit_backup_$stamp.zip")
        try {
            FileOutputStream(destFile).use { fos ->
                exportToStream(fos)
            }
        } catch (t: Throwable) {
            destFile.delete()
            BackupResult(false, "Local backup failed: ${t.message ?: "Unknown error"}")
        }
    }

    suspend fun restoreFromLocalBackup(file: File): BackupResult = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) return@withContext BackupResult(false, "Backup file no longer exists.")
            FileInputStream(file).use { fis ->
                restoreFromStream(fis)
            }
        } catch (t: Throwable) {
            BackupResult(false, "Restore failed: ${t.message ?: "Corrupt archive"}")
        }
    }

    suspend fun exportToUri(destUri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                exportToStream(out)
            } ?: BackupResult(false, "Unable to open destination file.")
        } catch (t: Throwable) {
            BackupResult(false, "Export failed: ${t.message ?: "Permission or file error"}")
        }
    }

    private suspend fun exportToStream(out: OutputStream): BackupResult {
        return try {
            val reminders = db.reminderDao().getAllRemindersSync()
            val occurrences = db.reminderDao().getAllOccurrencesSync()
            val attachments = db.reminderDao().getAllAttachmentsSync()
            val checklist = db.reminderDao().getAllChecklistItemsSync()
            val tagRefs = db.reminderDao().getAllTagCrossRefsSync()
            val categories = db.categoryDao().getAllSync()
            val tags = db.tagDao().getAllSync()
            val voiceNotes = db.voiceNoteDao().getAllSync()
            val timers = db.timerDao().getAllSync()
            val settings = db.notificationSettingsDao().getSettingsSync() ?: NotificationSettingsEntity()
            val history = db.historyDao().getAllSync()
            val prefs = db.preferenceDao().getAllSync()

            val dbJson = JSONObject().apply {
                put("categories", JSONArray().apply {
                    categories.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id); put("name", c.name); put("colorHex", c.colorHex)
                            put("iconName", c.iconName); put("isDefault", c.isDefault); put("sortOrder", c.sortOrder)
                        })
                    }
                })
                put("tags", JSONArray().apply {
                    tags.forEach { t ->
                        put(JSONObject().apply { put("id", t.id); put("name", t.name); put("colorHex", t.colorHex) })
                    }
                })
                put("reminders", JSONArray().apply {
                    reminders.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id); put("title", r.title); put("description", r.description)
                            put("dueAtMillis", r.dueAtMillis ?: JSONObject.NULL)
                            put("status", r.status.name); put("priority", r.priority.name)
                            put("categoryId", r.categoryId ?: JSONObject.NULL)
                            put("isPinned", r.isPinned)
                            put("recurrenceType", r.recurrenceType.name)
                            put("recurrenceInterval", r.recurrenceInterval)
                            put("recurrenceIntervalUnit", r.recurrenceIntervalUnit)
                            put("recurrenceWeekdaysMask", r.recurrenceWeekdaysMask)
                            put("recurrenceTimesCsv", r.recurrenceTimesCsv)
                            put("recurrenceEndType", r.recurrenceEndType.name)
                            put("recurrenceEndAtMillis", r.recurrenceEndAtMillis ?: JSONObject.NULL)
                            put("repeatNotifyEnabled", r.repeatNotifyEnabled)
                            put("repeatIntervalMinutes", r.repeatIntervalMinutes)
                            put("repeatMaxDurationMinutes", r.repeatMaxDurationMinutes)
                            put("alarmRequestCode", r.alarmRequestCode)
                            put("createdAtMillis", r.createdAtMillis)
                            put("updatedAtMillis", r.updatedAtMillis)
                            put("completedAtMillis", r.completedAtMillis ?: JSONObject.NULL)
                            put("archivedAtMillis", r.archivedAtMillis ?: JSONObject.NULL)
                        })
                    }
                })
                put("occurrences", JSONArray().apply {
                    occurrences.forEach { o ->
                        put(JSONObject().apply {
                            put("id", o.id); put("reminderId", o.reminderId)
                            put("scheduledAtMillis", o.scheduledAtMillis)
                            put("nextAlertAtMillis", o.nextAlertAtMillis)
                            put("firstAlertAtMillis", o.firstAlertAtMillis ?: JSONObject.NULL)
                            put("repeatCount", o.repeatCount)
                            put("state", o.state.name)
                            put("snoozedUntilMillis", o.snoozedUntilMillis ?: JSONObject.NULL)
                            put("acknowledgedAtMillis", o.acknowledgedAtMillis ?: JSONObject.NULL)
                            put("completedAtMillis", o.completedAtMillis ?: JSONObject.NULL)
                        })
                    }
                })
                put("checklist_items", JSONArray().apply {
                    checklist.forEach { ch ->
                        put(JSONObject().apply {
                            put("id", ch.id); put("reminderId", ch.reminderId); put("text", ch.text)
                            put("isCompleted", ch.isCompleted); put("sortOrder", ch.sortOrder)
                        })
                    }
                })
                put("tag_refs", JSONArray().apply {
                    tagRefs.forEach { ref ->
                        put(JSONObject().apply { put("reminderId", ref.reminderId); put("tagId", ref.tagId) })
                    }
                })
                put("attachments", JSONArray().apply {
                    attachments.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id); put("reminderId", a.reminderId); put("type", a.type.name)
                            put("fileName", File(a.filePath).name)
                            put("thumbName", a.thumbnailPath?.let { File(it).name } ?: JSONObject.NULL)
                            put("displayName", a.displayName); put("mimeType", a.mimeType)
                            put("durationMillis", a.durationMillis); put("sizeBytes", a.sizeBytes)
                            put("createdAtMillis", a.createdAtMillis)
                        })
                    }
                })
                put("voice_notes", JSONArray().apply {
                    voiceNotes.forEach { v ->
                        put(JSONObject().apply {
                            put("id", v.id); put("title", v.title); put("fileName", File(v.filePath).name)
                            put("durationMillis", v.durationMillis); put("transcript", v.transcript)
                            put("linkedReminderId", v.linkedReminderId ?: JSONObject.NULL)
                            put("createdAtMillis", v.createdAtMillis); put("updatedAtMillis", v.updatedAtMillis)
                        })
                    }
                })
                put("timer_sessions", JSONArray().apply {
                    timers.forEach { ts ->
                        put(JSONObject().apply {
                            put("id", ts.id); put("label", ts.label); put("durationMillis", ts.durationMillis)
                            put("remainingMillis", ts.remainingMillis); put("state", ts.state.name)
                            put("repeatAlertOnComplete", ts.repeatAlertOnComplete)
                            put("repeatIntervalMinutes", ts.repeatIntervalMinutes)
                            put("isPreset", ts.isPreset); put("createdAtMillis", ts.createdAtMillis)
                        })
                    }
                })
                put("notification_settings", JSONObject().apply {
                    put("defaultRepeatEnabled", settings.defaultRepeatEnabled)
                    put("defaultRepeatIntervalMinutes", settings.defaultRepeatIntervalMinutes)
                    put("defaultMaxDurationMinutes", settings.defaultMaxDurationMinutes)
                    put("quietHoursEnabled", settings.quietHoursEnabled)
                    put("quietStartMinutes", settings.quietStartMinutes)
                    put("quietEndMinutes", settings.quietEndMinutes)
                    put("allowHighPriorityInQuietHours", settings.allowHighPriorityInQuietHours)
                    put("respectDnd", settings.respectDnd)
                    put("vibrateEnabled", settings.vibrateEnabled)
                    put("hideLockScreenContent", settings.hideLockScreenContent)
                    put("useFullScreenWhenAllowed", settings.useFullScreenWhenAllowed)
                })
                put("history", JSONArray().apply {
                    history.forEach { h ->
                        put(JSONObject().apply {
                            put("id", h.id); put("reminderId", h.reminderId ?: JSONObject.NULL)
                            put("eventType", h.eventType.name); put("summary", h.summary)
                            put("occurredAtMillis", h.occurredAtMillis)
                        })
                    }
                })
                put("preferences", JSONArray().apply {
                    prefs.forEach { p ->
                        put(JSONObject().apply {
                            put("key", p.key); put("value", p.value); put("updatedAtMillis", p.updatedAtMillis)
                        })
                    }
                })
            }

            val dbBytes = dbJson.toString().toByteArray(Charsets.UTF_8)
            val checksums = JSONObject()
            checksums.put("database.json", sha256(dbBytes))

            var mediaExported = 0
            val mediaFiles = linkedMapOf<String, File>()
            attachments.forEach { a ->
                val f = File(a.filePath)
                if (f.exists()) mediaFiles["media/${f.name}"] = f
                a.thumbnailPath?.let { tp ->
                    val tf = File(tp)
                    if (tf.exists()) mediaFiles["media/thumbs/${tf.name}"] = tf
                }
            }
            voiceNotes.forEach { v ->
                val f = File(v.filePath)
                if (f.exists()) mediaFiles["media/${f.name}"] = f
            }

            ZipOutputStream(BufferedOutputStream(out)).use { zos ->
                zos.putNextEntry(ZipEntry("database.json"))
                zos.write(dbBytes)
                zos.closeEntry()

                for ((entryName, file) in mediaFiles) {
                    val digest = MessageDigest.getInstance("SHA-256")
                    zos.putNextEntry(ZipEntry(entryName))
                    FileInputStream(file).use { fis ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = fis.read(buf)
                            if (read <= 0) break
                            digest.update(buf, 0, read)
                            zos.write(buf, 0, read)
                        }
                    }
                    zos.closeEntry()
                    checksums.put(entryName, digest.digest().joinToString("") { "%02x".format(it) })
                    mediaExported++
                }

                val manifest = JSONObject().apply {
                    put("app", "Do it.")
                    put("schemaVersion", 1)
                    put("exportedAtMillis", System.currentTimeMillis())
                    put("checksums", checksums)
                }.toString().toByteArray(Charsets.UTF_8)

                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(manifest)
                zos.closeEntry()
            }

            BackupResult(
                success = true,
                message = "Exported ${reminders.size} reminders & $mediaExported media files cleanly.",
                remindersCount = reminders.size,
                mediaCount = mediaExported
            )
        } catch (t: Throwable) {
            BackupResult(false, "Export failed: ${t.message ?: "Unknown error"}")
        }
    }

    suspend fun restoreFromUri(sourceUri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
                restoreFromStream(rawIn)
            } ?: BackupResult(false, "Unable to read backup archive.")
        } catch (t: Throwable) {
            BackupResult(false, "Restore failed: ${t.message ?: "Permission or file error"}")
        }
    }

    private suspend fun restoreFromStream(rawIn: InputStream): BackupResult {
        val tempDir = File(context.cacheDir, "restore_${System.currentTimeMillis()}").apply { mkdirs() }
        return try {
            val extractedChecksums = mutableMapOf<String, String>()
            var manifestJson: JSONObject? = null
            var dbJsonBytes: ByteArray? = null

            ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val cleanName = entry.name.replace("\\", "/")
                        if (cleanName.contains("..")) {
                            throw SecurityException("Unsafe zip entry path: $cleanName")
                        }
                        when (cleanName) {
                            "manifest.json" -> {
                                manifestJson = JSONObject(zis.readBytes().toString(Charsets.UTF_8))
                            }
                            "database.json" -> {
                                dbJsonBytes = zis.readBytes()
                                extractedChecksums["database.json"] = sha256(dbJsonBytes!!)
                            }
                            else -> {
                                val outFile = File(tempDir, cleanName)
                                outFile.parentFile?.mkdirs()
                                val digest = MessageDigest.getInstance("SHA-256")
                                FileOutputStream(outFile).use { fos ->
                                    val buf = ByteArray(16 * 1024)
                                    while (true) {
                                        val read = zis.read(buf)
                                        if (read <= 0) break
                                        digest.update(buf, 0, read)
                                        fos.write(buf, 0, read)
                                    }
                                }
                                extractedChecksums[cleanName] = digest.digest().joinToString("") { "%02x".format(it) }
                            }
                        }
                    }
                    zosCloseEntrySafely(zis)
                    entry = zis.nextEntry
                }
            }

            val manifest = manifestJson ?: return BackupResult(false, "Missing manifest.json — invalid backup.")
            val dbBytes = dbJsonBytes ?: return BackupResult(false, "Missing database.json — invalid backup.")
            val expectedChecksums = manifest.optJSONObject("checksums")
                ?: return BackupResult(false, "Missing checksums in manifest — invalid backup.")
            val keys = expectedChecksums.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val expected = expectedChecksums.getString(k)
                val actual = extractedChecksums[k]
                if (expected != actual) {
                    return BackupResult(false, "Integrity check failed for $k. Restore aborted.")
                }
            }

            val root = JSONObject(dbBytes.toString(Charsets.UTF_8))

            // Copy verified media files into private directories
            var mediaRestored = 0
            val mediaStaging = File(tempDir, "media")
            if (mediaStaging.exists()) {
                mediaStaging.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        val targetDir = when {
                            file.name.endsWith(".m4a") || file.name.endsWith(".aac") || file.name.endsWith(".mp3") -> mediaRepository.audioDir
                            file.name.endsWith(".mp4") || file.name.endsWith(".mkv") -> mediaRepository.videosDir
                            else -> mediaRepository.photosDir
                        }
                        file.copyTo(File(targetDir, file.name), overwrite = true)
                        mediaRestored++
                    }
                }
                File(mediaStaging, "thumbs").takeIf { it.exists() }?.listFiles()?.forEach { thumb ->
                    if (thumb.isFile) {
                        thumb.copyTo(File(mediaRepository.thumbsDir, thumb.name), overwrite = true)
                    }
                }
            }

            val categories = parseCategories(root.optJSONArray("categories"))
            val tags = parseTags(root.optJSONArray("tags"))
            val reminders = parseReminders(root.optJSONArray("reminders"))
            val occurrences = parseOccurrences(root.optJSONArray("occurrences"))
            val checklist = parseChecklist(root.optJSONArray("checklist_items"))
            val tagRefs = parseTagRefs(root.optJSONArray("tag_refs"))
            val attachments = parseAttachments(root.optJSONArray("attachments"))
            val voiceNotes = parseVoiceNotes(root.optJSONArray("voice_notes"))
            val timers = parseTimers(root.optJSONArray("timer_sessions"))
            val settings = parseSettings(root.optJSONObject("notification_settings"))
            val history = parseHistory(root.optJSONArray("history"))
            val prefs = parsePreferences(root.optJSONArray("preferences"))

            db.withTransaction {
                db.reminderDao().deleteAllReminders()
                db.categoryDao().deleteAll()
                db.tagDao().deleteAll()
                db.voiceNoteDao().deleteAll()
                db.timerDao().deleteAll()
                db.historyDao().deleteAll()
                db.preferenceDao().deleteAll()

                if (categories.isNotEmpty()) db.categoryDao().insertAll(categories)
                else db.categoryDao().insertDefaults(DoItDatabase.DEFAULT_CATEGORIES)

                if (tags.isNotEmpty()) db.tagDao().insertAll(tags)
                if (reminders.isNotEmpty()) db.reminderDao().insertAllReminders(reminders)
                if (occurrences.isNotEmpty()) db.reminderDao().upsertOccurrences(occurrences)
                if (checklist.isNotEmpty()) db.reminderDao().upsertChecklistItems(checklist)
                if (tagRefs.isNotEmpty()) db.reminderDao().insertTagCrossRefs(tagRefs)
                if (attachments.isNotEmpty()) db.reminderDao().upsertAttachments(attachments)
                if (voiceNotes.isNotEmpty()) db.voiceNoteDao().insertAll(voiceNotes)
                if (timers.isNotEmpty()) db.timerDao().insertAll(timers)
                if (settings != null) db.notificationSettingsDao().upsert(settings)
                if (history.isNotEmpty()) db.historyDao().insertAll(history)
                if (prefs.isNotEmpty()) db.preferenceDao().insertAll(prefs)
            }

            reminderRepository.rescheduleAllPendingAlarms()
            BackupResult(
                success = true,
                message = "Integrity verified! Restored ${reminders.size} reminders & $mediaRestored media files.",
                remindersCount = reminders.size,
                mediaCount = mediaRestored
            )
        } catch (t: Throwable) {
            BackupResult(false, "Restore failed: ${t.message ?: "Corrupt archive"}")
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun zosCloseEntrySafely(zis: ZipInputStream) {
        runCatching { zis.closeEntry() }
    }

    private fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }

    private fun parseCategories(arr: JSONArray?): List<CategoryEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(CategoryEntity(o.getString("id"), o.getString("name"), o.getLong("colorHex"), o.getString("iconName"), o.getBoolean("isDefault"), o.getInt("sortOrder")))
        }
    }

    private fun parseTags(arr: JSONArray?): List<TagEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(TagEntity(o.getString("id"), o.getString("name"), o.getLong("colorHex")))
        }
    }

    private fun parseReminders(arr: JSONArray?): List<ReminderEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ReminderEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    description = o.optString("description", ""),
                    dueAtMillis = if (o.isNull("dueAtMillis")) null else o.getLong("dueAtMillis"),
                    status = ReminderStatus.valueOf(o.getString("status")),
                    priority = Priority.valueOf(o.getString("priority")),
                    categoryId = if (o.isNull("categoryId")) null else o.getString("categoryId"),
                    isPinned = o.optBoolean("isPinned", false),
                    recurrenceType = RecurrenceType.valueOf(o.optString("recurrenceType", "NONE")),
                    recurrenceInterval = o.optInt("recurrenceInterval", 1),
                    recurrenceIntervalUnit = o.optString("recurrenceIntervalUnit", "DAYS"),
                    recurrenceWeekdaysMask = o.optInt("recurrenceWeekdaysMask", 0),
                    recurrenceTimesCsv = o.optString("recurrenceTimesCsv", ""),
                    recurrenceEndType = RecurrenceEndType.valueOf(o.optString("recurrenceEndType", "FOREVER")),
                    recurrenceEndAtMillis = if (o.isNull("recurrenceEndAtMillis")) null else o.getLong("recurrenceEndAtMillis"),
                    repeatNotifyEnabled = o.optBoolean("repeatNotifyEnabled", true),
                    repeatIntervalMinutes = o.optInt("repeatIntervalMinutes", 5),
                    repeatMaxDurationMinutes = o.optInt("repeatMaxDurationMinutes", 60),
                    alarmRequestCode = o.optInt("alarmRequestCode", 0),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
                    completedAtMillis = if (o.isNull("completedAtMillis")) null else o.getLong("completedAtMillis"),
                    archivedAtMillis = if (o.isNull("archivedAtMillis")) null else o.getLong("archivedAtMillis")
                )
            )
        }
    }

    private fun parseOccurrences(arr: JSONArray?): List<ReminderOccurrenceEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ReminderOccurrenceEntity(
                    id = o.getString("id"),
                    reminderId = o.getString("reminderId"),
                    scheduledAtMillis = o.getLong("scheduledAtMillis"),
                    nextAlertAtMillis = o.getLong("nextAlertAtMillis"),
                    firstAlertAtMillis = if (o.isNull("firstAlertAtMillis")) null else o.getLong("firstAlertAtMillis"),
                    repeatCount = o.optInt("repeatCount", 0),
                    state = OccurrenceState.valueOf(o.getString("state")),
                    snoozedUntilMillis = if (o.isNull("snoozedUntilMillis")) null else o.getLong("snoozedUntilMillis"),
                    acknowledgedAtMillis = if (o.isNull("acknowledgedAtMillis")) null else o.getLong("acknowledgedAtMillis"),
                    completedAtMillis = if (o.isNull("completedAtMillis")) null else o.getLong("completedAtMillis")
                )
            )
        }
    }

    private fun parseChecklist(arr: JSONArray?): List<ChecklistItemEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(ChecklistItemEntity(o.getString("id"), o.getString("reminderId"), o.getString("text"), o.getBoolean("isCompleted"), o.getInt("sortOrder")))
        }
    }

    private fun parseTagRefs(arr: JSONArray?): List<ReminderTagCrossRef> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(ReminderTagCrossRef(o.getString("reminderId"), o.getString("tagId")))
        }
    }

    private fun parseAttachments(arr: JSONArray?): List<AttachmentEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val type = AttachmentType.valueOf(o.getString("type"))
            val fileName = o.getString("fileName")
            val targetDir = when (type) {
                AttachmentType.PHOTO -> mediaRepository.photosDir
                AttachmentType.VIDEO -> mediaRepository.videosDir
                AttachmentType.AUDIO -> mediaRepository.audioDir
            }
            val thumbName = if (o.isNull("thumbName")) null else o.getString("thumbName")
            add(
                AttachmentEntity(
                    id = o.getString("id"),
                    reminderId = o.getString("reminderId"),
                    type = type,
                    filePath = File(targetDir, fileName).absolutePath,
                    thumbnailPath = thumbName?.let { File(mediaRepository.thumbsDir, it).absolutePath },
                    displayName = o.getString("displayName"),
                    mimeType = o.getString("mimeType"),
                    durationMillis = o.optLong("durationMillis", 0L),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parseVoiceNotes(arr: JSONArray?): List<VoiceNoteEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val fileName = o.getString("fileName")
            add(
                VoiceNoteEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    filePath = File(mediaRepository.audioDir, fileName).absolutePath,
                    durationMillis = o.optLong("durationMillis", 0L),
                    transcript = o.optString("transcript", ""),
                    linkedReminderId = if (o.isNull("linkedReminderId")) null else o.getString("linkedReminderId"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parseTimers(arr: JSONArray?): List<TimerSessionEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                TimerSessionEntity(
                    id = o.getString("id"),
                    label = o.getString("label"),
                    durationMillis = o.getLong("durationMillis"),
                    remainingMillis = o.getLong("remainingMillis"),
                    state = TimerState.valueOf(o.optString("state", "IDLE")),
                    repeatAlertOnComplete = o.optBoolean("repeatAlertOnComplete", true),
                    repeatIntervalMinutes = o.optInt("repeatIntervalMinutes", 1),
                    isPreset = o.optBoolean("isPreset", false),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parseSettings(o: JSONObject?): NotificationSettingsEntity? {
        if (o == null) return null
        return NotificationSettingsEntity(
            id = "default",
            defaultRepeatEnabled = o.optBoolean("defaultRepeatEnabled", true),
            defaultRepeatIntervalMinutes = o.optInt("defaultRepeatIntervalMinutes", 5),
            defaultMaxDurationMinutes = o.optInt("defaultMaxDurationMinutes", 60),
            quietHoursEnabled = o.optBoolean("quietHoursEnabled", false),
            quietStartMinutes = o.optInt("quietStartMinutes", 22 * 60),
            quietEndMinutes = o.optInt("quietEndMinutes", 7 * 60),
            allowHighPriorityInQuietHours = o.optBoolean("allowHighPriorityInQuietHours", true),
            respectDnd = o.optBoolean("respectDnd", true),
            vibrateEnabled = o.optBoolean("vibrateEnabled", true),
            hideLockScreenContent = o.optBoolean("hideLockScreenContent", false),
            useFullScreenWhenAllowed = o.optBoolean("useFullScreenWhenAllowed", false)
        )
    }

    private fun parseHistory(arr: JSONArray?): List<HistoryEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                HistoryEntity(
                    id = o.getString("id"),
                    reminderId = if (o.isNull("reminderId")) null else o.getString("reminderId"),
                    eventType = HistoryEventType.valueOf(o.getString("eventType")),
                    summary = o.getString("summary"),
                    occurredAtMillis = o.optLong("occurredAtMillis", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parsePreferences(arr: JSONArray?): List<PreferenceEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(PreferenceEntity(o.getString("key"), o.getString("value"), o.optLong("updatedAtMillis", System.currentTimeMillis())))
        }
    }
}
