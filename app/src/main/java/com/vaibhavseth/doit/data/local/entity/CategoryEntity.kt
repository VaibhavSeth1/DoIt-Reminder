package com.vaibhavseth.doit.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val iconName: String,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)
