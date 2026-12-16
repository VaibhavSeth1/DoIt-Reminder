package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notification_settings")
data class NotificationSettingsEntity(
    @PrimaryKey val id: String = "default",
    val defaultRepeatEnabled: Boolean = true,
    val defaultRepeatIntervalMinutes: Int = 5,
    val defaultMaxDurationMinutes: Int = 60,
    val quietHoursEnabled: Boolean = false,
    val quietStartMinutes: Int = 22 * 60, // 22:00
    val quietEndMinutes: Int = 7 * 60,   // 07:00
    val allowHighPriorityInQuietHours: Boolean = true,
    val respectDnd: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val hideLockScreenContent: Boolean = false,
    val useFullScreenWhenAllowed: Boolean = false
)
