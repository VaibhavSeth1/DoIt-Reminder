package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history",
    indices = [Index("reminderId"), Index("occurredAtMillis")]
)
data class HistoryEntity(
    @PrimaryKey val id: String,
    val reminderId: String? = null,
    val eventType: HistoryEventType,
    val summary: String,
    val occurredAtMillis: Long = System.currentTimeMillis()
)
