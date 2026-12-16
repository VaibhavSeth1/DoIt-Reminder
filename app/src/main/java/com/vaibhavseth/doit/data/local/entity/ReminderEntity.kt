package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("status"),
        Index("dueAtMillis"),
        Index("categoryId"),
        Index("isPinned"),
        Index("alarmRequestCode")
    ]
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val dueAtMillis: Long? = null,
    val status: ReminderStatus = ReminderStatus.INBOX,
    val priority: Priority = Priority.MEDIUM,
    val categoryId: String? = null,
    val isPinned: Boolean = false,
    val recurrenceType: RecurrenceType = RecurrenceType.NONE,
    val recurrenceInterval: Int = 1,
    val recurrenceIntervalUnit: String = "DAYS", // HOURS, DAYS, WEEKS, MONTHS
    val recurrenceWeekdaysMask: Int = 0, // Bitmask: Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64
    val recurrenceTimesCsv: String = "", // e.g. "09:00,14:00,20:00"
    val recurrenceEndType: RecurrenceEndType = RecurrenceEndType.FOREVER,
    val recurrenceEndAtMillis: Long? = null,
    val repeatNotifyEnabled: Boolean = true,
    val repeatIntervalMinutes: Int = 5,
    val repeatMaxDurationMinutes: Int = 60,
    val alarmRequestCode: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null,
    val archivedAtMillis: Long? = null
)
