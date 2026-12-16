package com.vaibhavseth.doit.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.vaibhavseth.doit.MainActivity
import com.vaibhavseth.doit.R
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import com.vaibhavseth.doit.receiver.NotificationActionReceiver
import com.vaibhavseth.doit.receiver.TimerAlarmReceiver
import com.vaibhavseth.doit.ui.alert.ReminderAlertActivity
import com.vaibhavseth.doit.ui.snooze.SnoozePickerActivity
import java.time.LocalTime

class NotificationHelper(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels() {
        val notifSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: notifSound

        val notifAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val lowChannel = NotificationChannel(
            CHANNEL_REMINDERS_LOW,
            "Low Priority Reminders (Silent)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notification only with no tone for low priority reminders"
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val mediumChannel = NotificationChannel(
            CHANNEL_REMINDERS_MEDIUM,
            "Medium Priority Reminders (Notification Tone)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Reminder notifications with standard notification tone"
            enableVibration(true)
            setSound(notifSound, notifAudioAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val highChannel = NotificationChannel(
            CHANNEL_REMINDERS_HIGH,
            "High Priority Reminders (Alarm Tone)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Urgent reminder notifications with alarm tone"
            enableVibration(true)
            setSound(alarmSound, alarmAudioAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val quietChannel = NotificationChannel(
            CHANNEL_REMINDERS_SILENT,
            "Quiet Hours Reminders",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Silent notifications delivered during Quiet Hours or DND"
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val timerChannel = NotificationChannel(
            CHANNEL_TIMERS,
            "Countdown Timers",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Countdown timer completion alerts"
            enableVibration(true)
            setSound(alarmSound, alarmAudioAttrs)
        }

        notificationManager.createNotificationChannels(
            listOf(lowChannel, mediumChannel, highChannel, quietChannel, timerChannel)
        )
    }

    fun hasPostNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canUseFullScreenIntent(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            notificationManager.canUseFullScreenIntent()
        } else {
            true
        }
    }

    fun isQuietNow(settings: NotificationSettingsEntity, priority: Priority): Boolean {
        if (settings.respectDnd) {
            val filter = notificationManager.currentInterruptionFilter
            if (filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
                filter == NotificationManager.INTERRUPTION_FILTER_ALARMS ||
                (filter == NotificationManager.INTERRUPTION_FILTER_PRIORITY &&
                    !(settings.allowHighPriorityInQuietHours && priority == Priority.HIGH))
            ) {
                return true
            }
        }
        if (!settings.quietHoursEnabled) return false
        if (settings.allowHighPriorityInQuietHours && priority == Priority.HIGH) return false

        val now = LocalTime.now()
        val nowMins = now.hour * 60 + now.minute
        val start = settings.quietStartMinutes
        val end = settings.quietEndMinutes
        return if (start <= end) {
            nowMins in start until end
        } else {
            nowMins >= start || nowMins < end
        }
    }

    fun showReminderNotification(
        reminder: ReminderEntity,
        occurrenceId: String,
        repeatCount: Int,
        settings: NotificationSettingsEntity
    ) {
        if (!hasPostNotificationPermission()) return
        ensureChannels()

        val quiet = isQuietNow(settings, reminder.priority)
        val channelId = channelIdForPriority(reminder.priority, quiet)
        val notifId = notificationIdForReminder(reminder.id)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_REMINDER_ID, reminder.id)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val iSawItPendingIntent = actionPendingIntent(
            action = NotificationActionReceiver.ACTION_I_SAW_IT,
            reminderId = reminder.id,
            occurrenceId = occurrenceId,
            requestCode = notifId + 1
        )
        val donePendingIntent = actionPendingIntent(
            action = NotificationActionReceiver.ACTION_DONE,
            reminderId = reminder.id,
            occurrenceId = occurrenceId,
            requestCode = notifId + 2
        )

        val snoozeIntent = Intent(context, SnoozePickerActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SnoozePickerActivity.EXTRA_REMINDER_ID, reminder.id)
            putExtra(SnoozePickerActivity.EXTRA_OCCURRENCE_ID, occurrenceId)
            putExtra(SnoozePickerActivity.EXTRA_TITLE, reminder.title)
        }
        val snoozePendingIntent = PendingIntent.getActivity(
            context,
            notifId + 3,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = buildString {
            if (reminder.description.isNotBlank()) {
                append(reminder.description)
            } else {
                append("Time is now.")
            }
            if (repeatCount > 0) {
                append(" • Alert #${repeatCount + 1}")
            }
        }

        val publicFallback = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("DoIt")
            .setContentText("You have an active reminder")
            .build()

        val isSilent = quiet || reminder.priority == Priority.LOW
        val compatPriority = when {
            quiet -> NotificationCompat.PRIORITY_LOW
            reminder.priority == Priority.LOW -> NotificationCompat.PRIORITY_DEFAULT
            reminder.priority == Priority.MEDIUM -> NotificationCompat.PRIORITY_HIGH
            else -> NotificationCompat.PRIORITY_MAX
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(reminder.title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(compatPriority)
            .setCategory(
                if (reminder.priority == Priority.HIGH) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER
            )
            .setSilent(isSilent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .setContentIntent(openPendingIntent)
            .addAction(0, "I SAW IT", iSawItPendingIntent)
            .addAction(0, "DONE", donePendingIntent)
            .addAction(0, "SNOOZE", snoozePendingIntent)

        if (settings.hideLockScreenContent) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            builder.setPublicVersion(publicFallback)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }

        if (reminder.priority == Priority.HIGH && !quiet && settings.useFullScreenWhenAllowed && canUseFullScreenIntent()) {
            val alertIntent = Intent(context, ReminderAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
                putExtra(ReminderAlertActivity.EXTRA_REMINDER_ID, reminder.id)
                putExtra(ReminderAlertActivity.EXTRA_OCCURRENCE_ID, occurrenceId)
                putExtra(ReminderAlertActivity.EXTRA_TITLE, reminder.title)
                putExtra(ReminderAlertActivity.EXTRA_DESCRIPTION, contentText)
                putExtra(ReminderAlertActivity.EXTRA_PLAY_ALARM, true)
            }
            val alertPendingIntent = PendingIntent.getActivity(
                context,
                notifId + 4,
                alertIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(alertPendingIntent, true)
        }

        runCatching {
            notificationManager.notify(notifId, builder.build())
        }
    }

    fun dismissReminderNotification(reminderId: String) {
        notificationManager.cancel(notificationIdForReminder(reminderId))
    }

    fun showTimerCompleteNotification(
        timerId: String,
        label: String,
        repeatCount: Int
    ) {
        if (!hasPostNotificationPermission()) return
        ensureChannels()

        val notifId = notificationIdForTimer(timerId)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_ROUTE, "timer")
        }
        val openPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissIntent = Intent(context, TimerAlarmReceiver::class.java).apply {
            action = TimerAlarmReceiver.ACTION_DISMISS_TIMER
            putExtra(TimerAlarmReceiver.EXTRA_TIMER_ID, timerId)
        }
        val dismissPi = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val text = if (repeatCount > 0) "$label finished • Alert #${repeatCount + 1}" else "$label finished"

        val notification = NotificationCompat.Builder(context, CHANNEL_TIMERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Timer Complete")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openPi)
            .addAction(0, "DISMISS", dismissPi)
            .build()

        runCatching {
            notificationManager.notify(notifId, notification)
        }
    }

    fun dismissTimerNotification(timerId: String) {
        notificationManager.cancel(notificationIdForTimer(timerId))
    }

    private fun actionPendingIntent(
        action: String,
        reminderId: String,
        occurrenceId: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(NotificationActionReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(NotificationActionReceiver.EXTRA_OCCURRENCE_ID, occurrenceId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_REMINDERS_LOW = "doit_reminders_low_v3"
        const val CHANNEL_REMINDERS_MEDIUM = "doit_reminders_medium_v3"
        const val CHANNEL_REMINDERS_HIGH = "doit_reminders_high_v3"
        const val CHANNEL_REMINDERS_SILENT = "doit_reminders_silent_v3"
        const val CHANNEL_TIMERS = "doit_timers"

        fun channelIdForPriority(priority: Priority, quiet: Boolean): String {
            if (quiet) return CHANNEL_REMINDERS_SILENT
            return when (priority) {
                Priority.LOW -> CHANNEL_REMINDERS_LOW
                Priority.MEDIUM -> CHANNEL_REMINDERS_MEDIUM
                Priority.HIGH -> CHANNEL_REMINDERS_HIGH
            }
        }

        fun notificationIdForReminder(reminderId: String): Int {
            return 10_000 + ((reminderId.hashCode() and 0x000FFFFF) * 10)
        }

        fun notificationIdForTimer(timerId: String): Int {
            return 2_000_000 + ((timerId.hashCode() and 0x000FFFFF) * 10)
        }
    }
}
