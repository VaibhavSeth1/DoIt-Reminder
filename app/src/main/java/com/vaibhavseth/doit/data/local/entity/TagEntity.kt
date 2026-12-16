package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long = 0xFF3B82F6
)

@Entity(
    tableName = "reminder_tag_cross_ref",
    primaryKeys = ["reminderId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = ReminderEntity::class,
            parentColumns = ["id"],
            childColumns = ["reminderId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("reminderId"), Index("tagId")]
)
data class ReminderTagCrossRef(
    val reminderId: String,
    val tagId: String
)
