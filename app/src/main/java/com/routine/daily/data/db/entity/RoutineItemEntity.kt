package com.routine.daily.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "routine_items",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("routineId"),
        Index("parentId"),
    ],
)
data class RoutineItemEntity(
    @PrimaryKey
    val id: String,
    val routineId: String,
    val parentId: String? = null,
    val title: String,
    val description: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val sortOrder: Int = 0,
    val condition: String? = null,
    val nestingLevel: Int = 0,
)
