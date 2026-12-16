package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = ReminderEntity::class,
            parentColumns = ["id"],
            childColumns = ["reminderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("reminderId"), Index("type")]
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val reminderId: String,
    val type: AttachmentType,
    val filePath: String,
    val thumbnailPath: String? = null,
    val displayName: String,
    val mimeType: String,
    val durationMillis: Long = 0L,
    val sizeBytes: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)
