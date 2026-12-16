package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "voice_notes",
    indices = [Index("createdAtMillis"), Index("linkedReminderId")]
)
data class VoiceNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val durationMillis: Long = 0L,
    val transcript: String = "",
    val linkedReminderId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
