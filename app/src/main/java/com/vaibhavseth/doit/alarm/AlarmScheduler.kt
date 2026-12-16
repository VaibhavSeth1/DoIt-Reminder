package com.vaibhavseth.doit.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.vaibhavseth.doit.MainActivity
import com.vaibhavseth.doit.receiver.ReminderAlarmReceiver
import com.vaibhavseth.doit.receiver.TimerAlarmReceiver

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleReminderAlarm(
        reminderId: String,
        occurrenceId: String,
        requestCode: Int,
        triggerAtMillis: Long,
        isRepeatAlert: Boolean = false,
        isHighPriority: Boolean = false
    ) {
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 500L)
        val pendingIntent = buildReminderPendingIntent(
            reminderId = reminderId,
            occurrenceId = occurrenceId,
            requestCode = requestCode,
            isRepeatAlert = isRepeatAlert
        )
        if (isHighPriority && canScheduleExactAlarms()) {
            try {
                val showIntent = PendingIntent.getActivity(
                    context,
                    requestCode + 50_000,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("reminder_id", reminderId)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(safeTrigger, showIntent),
                    pendingIntent
                )
                return
            } catch (_: Throwable) {
                // Fall through to exact/inexact idle-safe scheduling if OEM denies alarm clock
            }
        }
        scheduleExactOrFallback(safeTrigger, pendingIntent)
    }

    fun cancelReminderAlarm(reminderId: String, requestCode: Int) {
        val pendingIntent = buildReminderPendingIntent(
            reminderId = reminderId,
            occurrenceId = "",
            requestCode = requestCode,
            isRepeatAlert = false
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun scheduleTimerAlarm(
        timerId: String,
        label: String,
        triggerAtMillis: Long,
        repeatOnComplete: Boolean,
        repeatIntervalMinutes: Int
    ) {
        val intent = Intent(context, TimerAlarmReceiver::class.java).apply {
            action = TimerAlarmReceiver.ACTION_TIMER_COMPLETE
            putExtra(TimerAlarmReceiver.EXTRA_TIMER_ID, timerId)
            putExtra(TimerAlarmReceiver.EXTRA_TIMER_LABEL, label)
            putExtra(TimerAlarmReceiver.EXTRA_REPEAT, repeatOnComplete)
            putExtra(TimerAlarmReceiver.EXTRA_REPEAT_MINUTES, repeatIntervalMinutes)
        }
        val requestCode = timerRequestCode(timerId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 500L), pendingIntent)
    }

    fun cancelTimerAlarm(timerId: String) {
        val intent = Intent(context, TimerAlarmReceiver::class.java).apply {
            action = TimerAlarmReceiver.ACTION_TIMER_COMPLETE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            timerRequestCode(timerId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun scheduleExactOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            } catch (_: Throwable) {
                // Fall back gracefully if exact alarm permission was revoked or OEM limit reached
            }
        }
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun buildReminderPendingIntent(
        reminderId: String,
        occurrenceId: String,
        requestCode: Int,
        isRepeatAlert: Boolean
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_REMINDER_ALARM
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(ReminderAlarmReceiver.EXTRA_OCCURRENCE_ID, occurrenceId)
            putExtra(ReminderAlarmReceiver.EXTRA_IS_REPEAT, isRepeatAlert)
        }
        val code = if (requestCode > 0) requestCode else stableRequestCode(reminderId)
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun stableRequestCode(id: String): Int {
            val raw = id.hashCode() and 0x0FFFFFFF
            return if (raw == 0) 1001 else raw
        }

        fun timerRequestCode(timerId: String): Int {
            return 0x20000000 or (timerId.hashCode() and 0x0FFFFFFF)
        }
    }
}
