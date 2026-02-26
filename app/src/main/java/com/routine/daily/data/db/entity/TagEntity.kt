package com.routine.daily.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val behavior: String,
    val scheduledDays: String? = null,
    val currentValue: Boolean = false,
    val lastUpdatedDate: String? = null,
    val sortOrder: Int = 0,
)
