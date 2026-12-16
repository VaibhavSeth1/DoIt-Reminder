package com.vaibhavseth.doit.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.core.content.FileProvider
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.AttachmentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class MediaRepository(private val context: Context) {

    private val mediaRoot: File by lazy {
        File(context.filesDir, "media").apply { mkdirs() }
    }
    val photosDir: File by lazy { File(mediaRoot, "photos").apply { mkdirs() } }
    val videosDir: File by lazy { File(mediaRoot, "videos").apply { mkdirs() } }
    val audioDir: File by lazy { File(mediaRoot, "audio").apply { mkdirs() } }
    val thumbsDir: File by lazy { File(mediaRoot, "thumbs").apply { mkdirs() } }
    private val cameraCacheDir: File by lazy { File(context.cacheDir, "camera").apply { mkdirs() } }

    // Memory-bounded LRU cache for decoded thumbnails
    private val maxCacheBytes = (Runtime.getRuntime().maxMemory() / 16L).toInt().coerceAtLeast(2 * 1024 * 1024)
    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun createCameraPhotoTarget(): Pair<File, Uri>? = runCatching {
        cameraCacheDir.mkdirs()
        val file = File(cameraCacheDir, "cam_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        file to uri
    }.getOrNull()

    fun createCameraVideoTarget(): Pair<File, Uri>? = runCatching {
        cameraCacheDir.mkdirs()
        val file = File(cameraCacheDir, "vid_${UUID.randomUUID()}.mp4")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        file to uri
    }.getOrNull()

    fun createAudioOutputFile(): File {
        audioDir.mkdirs()
        return File(audioDir, "rec_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a")
    }

    fun createPrivatePhotoFile(): File {
        photosDir.mkdirs()
        return File(photosDir, "${UUID.randomUUID()}.jpg")
    }

    fun createPrivateVideoFile(): File {
        videosDir.mkdirs()
        return File(videosDir, "${UUID.randomUUID()}.mp4")
    }

    suspend fun finalizePrivateFile(
        file: File,
        type: AttachmentType
    ): AttachmentEntity? = withContext(Dispatchers.IO) {
        try {
            if (!file.exists() || file.length() == 0L) {
                file.delete()
                return@withContext null
            }
            val id = file.nameWithoutExtension
            val mime = when (type) {
                AttachmentType.PHOTO -> "image/jpeg"
                AttachmentType.VIDEO -> "video/mp4"
                AttachmentType.AUDIO -> "audio/mp4"
            }
            finalizeAttachment(id, type, file, mime)
        } catch (_: Throwable) {
            null
        }
    }

    fun getShareableUri(filePath: String): Uri? = runCatching {
        val f = File(filePath)
        if (!f.exists()) return@runCatching null
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
    }.getOrNull()

    suspend fun importUriToPrivateAttachment(
        uri: Uri,
        forcedType: AttachmentType? = null
    ): AttachmentEntity? = withContext(Dispatchers.IO) {
        try {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: when (forcedType) {
                AttachmentType.PHOTO -> "image/jpeg"
                AttachmentType.VIDEO -> "video/mp4"
                AttachmentType.AUDIO -> "audio/mp4"
                null -> "application/octet-stream"
            }
            val type = forcedType ?: when {
                mime.startsWith("image/") -> AttachmentType.PHOTO
                mime.startsWith("video/") -> AttachmentType.VIDEO
                mime.startsWith("audio/") -> AttachmentType.AUDIO
                else -> AttachmentType.PHOTO
            }

            val ext = when (type) {
                AttachmentType.PHOTO -> if (mime.contains("png")) "png" else "jpg"
                AttachmentType.VIDEO -> "mp4"
                AttachmentType.AUDIO -> "m4a"
            }
            val targetDir = when (type) {
                AttachmentType.PHOTO -> photosDir
                AttachmentType.VIDEO -> videosDir
                AttachmentType.AUDIO -> audioDir
            }.apply { mkdirs() }
            val id = UUID.randomUUID().toString()
            val destFile = File(targetDir, "${id}.$ext")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext null

            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                return@withContext null
            }

            finalizeAttachment(id, type, destFile, mime)
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun persistCameraFile(
        tempFile: File,
        type: AttachmentType
    ): AttachmentEntity? = withContext(Dispatchers.IO) {
        try {
            if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
            val id = UUID.randomUUID().toString()
            val ext = if (type == AttachmentType.PHOTO) "jpg" else "mp4"
            val dir = (if (type == AttachmentType.PHOTO) photosDir else videosDir).apply { mkdirs() }
            val destFile = File(dir, "$id.$ext")
            tempFile.copyTo(destFile, overwrite = true)
            tempFile.delete()
            val mime = if (type == AttachmentType.PHOTO) "image/jpeg" else "video/mp4"
            finalizeAttachment(id, type, destFile, mime)
        } catch (_: Throwable) {
            null
        }
    }

    private fun finalizeAttachment(
        id: String,
        type: AttachmentType,
        file: File,
        mime: String
    ): AttachmentEntity {
        var thumbPath: String? = null
        var duration = 0L

        when (type) {
            AttachmentType.PHOTO -> {
                thumbsDir.mkdirs()
                val thumbFile = File(thumbsDir, "${id}_thumb.jpg")
                if (generatePhotoThumbnail(file, thumbFile, 320)) {
                    thumbPath = thumbFile.absolutePath
                }
            }
            AttachmentType.VIDEO -> {
                thumbsDir.mkdirs()
                val thumbFile = File(thumbsDir, "${id}_thumb.jpg")
                val info = extractVideoMetadataAndThumb(file, thumbFile)
                duration = info.first
                if (info.second) thumbPath = thumbFile.absolutePath
            }
            AttachmentType.AUDIO -> {
                duration = readMediaDuration(file)
            }
        }

        return AttachmentEntity(
            id = id,
            reminderId = "",
            type = type,
            filePath = file.absolutePath,
            thumbnailPath = thumbPath,
            displayName = file.name,
            mimeType = mime,
            durationMillis = duration,
            sizeBytes = file.length()
        )
    }

    private fun generatePhotoThumbnail(source: File, dest: File, maxDim: Int): Boolean {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, opts)
            var sample = 1
            while ((opts.outWidth / sample) > maxDim * 2 || (opts.outHeight / sample) > maxDim * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeFile(source.absolutePath, decodeOpts) ?: return false
            FileOutputStream(dest).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            bmp.recycle()
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun extractVideoMetadataAndThumb(source: File, dest: File): Pair<Long, Boolean> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(source.absolutePath)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            var saved = false
            if (frame != null) {
                FileOutputStream(dest).use { out ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
                frame.recycle()
                saved = true
            }
            dur to saved
        } catch (_: Throwable) {
            0L to false
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun readMediaDuration(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun loadSampledBitmap(path: String, maxSizePx: Int = 512): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$path#$maxSizePx"
        bitmapCache.get(key)?.let { return@withContext it }
        val file = File(path)
        if (!file.exists()) return@withContext null
        return@withContext try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while ((bounds.outWidth / sample) > maxSizePx * 2 || (bounds.outHeight / sample) > maxSizePx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)?.also { bmp ->
                bitmapCache.put(key, bmp)
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun deleteMediaFiles(paths: List<String?>) {
        paths.filterNotNull().forEach { path ->
            runCatching { File(path).delete() }
        }
    }
}
