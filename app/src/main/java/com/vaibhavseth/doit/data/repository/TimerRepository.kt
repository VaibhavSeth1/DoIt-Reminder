package com.vaibhavseth.doit.data.repository

import com.vaibhavseth.doit.alarm.AlarmScheduler
import com.vaibhavseth.doit.alarm.NotificationHelper
import com.vaibhavseth.doit.data.local.dao.TimerDao
import com.vaibhavseth.doit.data.local.entity.TimerSessionEntity
import com.vaibhavseth.doit.data.local.entity.TimerState
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TimerRepository(
    private val timerDao: TimerDao,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper
) {
    fun observeSessions(): Flow<List<TimerSessionEntity>> = timerDao.observeSessions()

    suspend fun startNewTimer(
        label: String,
        durationMillis: Long,
        repeatAlertOnComplete: Boolean,
        repeatIntervalMinutes: Int
    ): TimerSessionEntity {
        val now = System.currentTimeMillis()
        val safeDuration = durationMillis.coerceAtLeast(1_000L)
        val existingRunning = timerDao.getRunningSessionSync()
        if (existingRunning != null) {
            pauseTimer(existingRunning.id)
        }
        val id = UUID.randomUUID().toString()
        val endAt = now + safeDuration
        val session = TimerSessionEntity(
            id = id,
            label = label.trim().ifBlank { "Countdown Timer" },
            durationMillis = safeDuration,
            remainingMillis = safeDuration,
            state = TimerState.RUNNING,
            startedAtMillis = now,
            endAtMillis = endAt,
            repeatAlertOnComplete = repeatAlertOnComplete,
            repeatIntervalMinutes = repeatIntervalMinutes.coerceAtLeast(1),
            isPreset = false,
            createdAtMillis = now
        )
        timerDao.upsert(session)
        alarmScheduler.scheduleTimerAlarm(
            timerId = id,
            label = session.label,
            triggerAtMillis = endAt,
            repeatOnComplete = repeatAlertOnComplete,
            repeatIntervalMinutes = session.repeatIntervalMinutes
        )
        return session
    }

    suspend fun pauseTimer(timerId: String) {
        val session = timerDao.getById(timerId) ?: return
        if (session.state != TimerState.RUNNING) return
        val now = System.currentTimeMillis()
        val remaining = ((session.endAtMillis ?: now) - now).coerceAtLeast(0L)
        alarmScheduler.cancelTimerAlarm(timerId)
        timerDao.upsert(
            session.copy(
                state = TimerState.PAUSED,
                remainingMillis = remaining,
                endAtMillis = null
            )
        )
    }

    suspend fun resumeTimer(timerId: String) {
        val session = timerDao.getById(timerId) ?: return
        if (session.state != TimerState.PAUSED) return
        val now = System.currentTimeMillis()
        val remaining = session.remainingMillis.coerceAtLeast(1_000L)
        val endAt = now + remaining
        timerDao.upsert(
            session.copy(
                state = TimerState.RUNNING,
                startedAtMillis = now,
                endAtMillis = endAt
            )
        )
        alarmScheduler.scheduleTimerAlarm(
            timerId = timerId,
            label = session.label,
            triggerAtMillis = endAt,
            repeatOnComplete = session.repeatAlertOnComplete,
            repeatIntervalMinutes = session.repeatIntervalMinutes
        )
    }

    suspend fun resetTimer(timerId: String) {
        val session = timerDao.getById(timerId) ?: return
        alarmScheduler.cancelTimerAlarm(timerId)
        notificationHelper.dismissTimerNotification(timerId)
        timerDao.upsert(
            session.copy(
                state = TimerState.IDLE,
                remainingMillis = session.durationMillis,
                startedAtMillis = null,
                endAtMillis = null
            )
        )
    }

    suspend fun dismissCompletedTimer(timerId: String) {
        alarmScheduler.cancelTimerAlarm(timerId)
        notificationHelper.dismissTimerNotification(timerId)
        resetTimer(timerId)
    }

    suspend fun deleteTimer(timerId: String) {
        alarmScheduler.cancelTimerAlarm(timerId)
        notificationHelper.dismissTimerNotification(timerId)
        timerDao.deleteById(timerId)
    }

    suspend fun rescheduleRunningTimerIfAny() {
        val running = timerDao.getRunningSessionSync() ?: return
        val endAt = running.endAtMillis ?: return
        alarmScheduler.scheduleTimerAlarm(
            timerId = running.id,
            label = running.label,
            triggerAtMillis = endAt.coerceAtLeast(System.currentTimeMillis() + 1_000L),
            repeatOnComplete = running.repeatAlertOnComplete,
            repeatIntervalMinutes = running.repeatIntervalMinutes
        )
    }
}
