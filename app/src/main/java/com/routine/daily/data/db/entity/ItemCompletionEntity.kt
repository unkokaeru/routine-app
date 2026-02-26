package com.routine.daily.data.db.entity

import androidx.room.Entity

@Entity(
    tableName = "item_completions",
    primaryKeys = ["date", "itemId"],
)
data class ItemCompletionEntity(
    val date: String,
    val itemId: String,
    val status: String,
    val completedAt: String? = null,
)
