package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "timer_sessions",
    indices = [Index("state"), Index("isPreset")]
)
data class TimerSessionEntity(
    @PrimaryKey val id: String,
    val label: String,
    val durationMillis: Long,
    val remainingMillis: Long,
    val state: TimerState = TimerState.IDLE,
    val startedAtMillis: Long? = null,
    val endAtMillis: Long? = null,
    val repeatAlertOnComplete: Boolean = true,
    val repeatIntervalMinutes: Int = 1,
    val isPreset: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
