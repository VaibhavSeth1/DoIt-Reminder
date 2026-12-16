package com.vaibhavseth.doit.data.local.entity

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class ReminderWithDetails(
    @Embedded val reminder: ReminderEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity? = null,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ReminderTagCrossRef::class,
            parentColumn = "reminderId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "reminderId"
    )
    val checklistItems: List<ChecklistItemEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "reminderId"
    )
    val attachments: List<AttachmentEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "reminderId"
    )
    val occurrences: List<ReminderOccurrenceEntity> = emptyList()
)
