package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminder_occurrences",
    foreignKeys = [
        ForeignKey(
            entity = ReminderEntity::class,
            parentColumns = ["id"],
            childColumns = ["reminderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("reminderId"),
        Index("scheduledAtMillis"),
        Index("state")
    ]
)
data class ReminderOccurrenceEntity(
    @PrimaryKey val id: String,
    val reminderId: String,
    val scheduledAtMillis: Long,
    val nextAlertAtMillis: Long,
    val firstAlertAtMillis: Long? = null,
    val repeatCount: Int = 0,
    val state: OccurrenceState = OccurrenceState.PENDING,
    val snoozedUntilMillis: Long? = null,
    val acknowledgedAtMillis: Long? = null,
    val completedAtMillis: Long? = null
)
