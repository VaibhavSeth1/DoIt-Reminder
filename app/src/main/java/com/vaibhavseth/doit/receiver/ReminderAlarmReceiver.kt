package com.vaibhavseth.doit.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.vaibhavseth.doit.DoItApplication
import com.vaibhavseth.doit.data.local.entity.OccurrenceState
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.ReminderStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMINDER_ALARM) return
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val occurrenceId = intent.getStringExtra(EXTRA_OCCURRENCE_ID).orEmpty()

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DoIt::ReminderAlarmWakeLock")?.apply {
                setReferenceCounted(false)
                acquire(10_000L)
            }
        }.getOrNull()

        val pendingResult = goAsync()
        val app = context.applicationContext as DoItApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = app.database
                val reminderDao = db.reminderDao()
                val reminder = reminderDao.getReminderById(reminderId) ?: return@launch
                if (reminder.status != ReminderStatus.SCHEDULED) return@launch

                val occ = occurrenceId.takeIf { it.isNotBlank() }?.let { reminderDao.getOccurrenceById(it) }
                    ?: reminderDao.getActiveOccurrenceForReminder(reminderId)
                    ?: return@launch

                if (occ.state == OccurrenceState.ACKNOWLEDGED ||
                    occ.state == OccurrenceState.COMPLETED ||
                    occ.state == OccurrenceState.SKIPPED
                ) {
                    return@launch
                }

                val now = System.currentTimeMillis()
                val firstAlert = occ.firstAlertAtMillis ?: now
                val settings = app.reminderRepository.getNotificationSettingsSync()

                app.notificationHelper.showReminderNotification(
                    reminder = reminder,
                    occurrenceId = occ.id,
                    repeatCount = occ.repeatCount,
                    settings = settings
                )

                val elapsedMinutes = (now - firstAlert) / 60_000L
                if (reminder.repeatNotifyEnabled && elapsedMinutes < reminder.repeatMaxDurationMinutes) {
                    val nextTrigger = now + reminder.repeatIntervalMinutes.coerceAtLeast(1) * 60_000L
                    val updated = occ.copy(
                        firstAlertAtMillis = firstAlert,
                        nextAlertAtMillis = nextTrigger,
                        repeatCount = occ.repeatCount + 1,
                        state = OccurrenceState.ALERTING
                    )
                    reminderDao.upsertOccurrence(updated)
                    app.alarmScheduler.scheduleReminderAlarm(
                        reminderId = reminder.id,
                        occurrenceId = updated.id,
                        requestCode = reminder.alarmRequestCode,
                        triggerAtMillis = nextTrigger,
                        isRepeatAlert = true,
                        isHighPriority = reminder.priority == Priority.HIGH
                    )
                } else {
                    reminderDao.upsertOccurrence(
                        occ.copy(
                            firstAlertAtMillis = firstAlert,
                            state = OccurrenceState.ALERTING
                        )
                    )
                }
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMINDER_ALARM = "com.vaibhavseth.doit.ACTION_REMINDER_ALARM"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_OCCURRENCE_ID = "extra_occurrence_id"
        const val EXTRA_IS_REPEAT = "extra_is_repeat"
    }
}
