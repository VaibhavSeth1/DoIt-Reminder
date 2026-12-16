package com.vaibhavseth.doit.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vaibhavseth.doit.DoItApplication
import com.vaibhavseth.doit.data.local.entity.HistoryEntity
import com.vaibhavseth.doit.data.local.entity.HistoryEventType
import com.vaibhavseth.doit.data.local.entity.TimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

class TimerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val timerId = intent.getStringExtra(EXTRA_TIMER_ID) ?: return
        val app = context.applicationContext as DoItApplication
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_DISMISS_TIMER -> {
                        app.alarmScheduler.cancelTimerAlarm(timerId)
                        app.notificationHelper.dismissTimerNotification(timerId)
                        val session = app.database.timerDao().getById(timerId)
                        if (session != null && session.state == TimerState.COMPLETED) {
                            app.database.timerDao().upsert(
                                session.copy(state = TimerState.IDLE, remainingMillis = session.durationMillis, endAtMillis = null)
                            )
                        }
                    }
                    ACTION_TIMER_COMPLETE -> {
                        val session = app.database.timerDao().getById(timerId)
                        val label = intent.getStringExtra(EXTRA_TIMER_LABEL) ?: session?.label ?: "Timer"
                        val repeat = intent.getBooleanExtra(EXTRA_REPEAT, session?.repeatAlertOnComplete ?: false)
                        val repeatInterval = intent.getIntExtra(EXTRA_REPEAT_MINUTES, session?.repeatIntervalMinutes ?: 1)
                        val repeatCount = intent.getIntExtra(EXTRA_REPEAT_COUNT, 0)

                        if (session != null && session.state == TimerState.PAUSED) {
                            return@launch
                        }
                        if (session != null && session.state == TimerState.IDLE && repeatCount > 0) {
                            return@launch
                        }

                        if (session != null && session.state == TimerState.RUNNING) {
                            app.database.timerDao().upsert(
                                session.copy(state = TimerState.COMPLETED, remainingMillis = 0L, endAtMillis = null)
                            )
                            app.database.historyDao().insert(
                                HistoryEntity(
                                    id = UUID.randomUUID().toString(),
                                    eventType = HistoryEventType.TIMER_COMPLETED,
                                    summary = "Timer finished: $label"
                                )
                            )
                        }

                        app.notificationHelper.showTimerCompleteNotification(timerId, label, repeatCount)

                        if (repeat && repeatCount < 10) {
                            val nextIntent = Intent(context, TimerAlarmReceiver::class.java).apply {
                                action = ACTION_TIMER_COMPLETE
                                putExtra(EXTRA_TIMER_ID, timerId)
                                putExtra(EXTRA_TIMER_LABEL, label)
                                putExtra(EXTRA_REPEAT, true)
                                putExtra(EXTRA_REPEAT_MINUTES, repeatInterval)
                                putExtra(EXTRA_REPEAT_COUNT, repeatCount + 1)
                            }
                            val nextTrigger = System.currentTimeMillis() + repeatInterval.coerceAtLeast(1) * 60_000L
                            val pi = android.app.PendingIntent.getBroadcast(
                                context,
                                com.vaibhavseth.doit.alarm.AlarmScheduler.timerRequestCode(timerId),
                                nextIntent,
                                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                            )
                            val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                            if (app.alarmScheduler.canScheduleExactAlarms()) {
                                try {
                                    am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, nextTrigger, pi)
                                } catch (_: SecurityException) {
                                    am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, nextTrigger, pi)
                                }
                            } else {
                                am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, nextTrigger, pi)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TIMER_COMPLETE = "com.vaibhavseth.doit.ACTION_TIMER_COMPLETE"
        const val ACTION_DISMISS_TIMER = "com.vaibhavseth.doit.ACTION_DISMISS_TIMER"
        const val EXTRA_TIMER_ID = "extra_timer_id"
        const val EXTRA_TIMER_LABEL = "extra_timer_label"
        const val EXTRA_REPEAT = "extra_repeat"
        const val EXTRA_REPEAT_MINUTES = "extra_repeat_minutes"
        const val EXTRA_REPEAT_COUNT = "extra_repeat_count"
    }
}
