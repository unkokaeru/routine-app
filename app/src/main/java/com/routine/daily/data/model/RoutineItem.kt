package com.routine.daily.data.model

import java.time.LocalTime

data class RoutineItem(
    val id: String,
    val routineId: String,
    val parentId: String? = null,
    val title: String,
    val description: String? = null,
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val sortOrder: Int = 0,
    val condition: String? = null,
    val nestingLevel: Int = 0,
    val completionStatus: CompletionStatus = CompletionStatus.PENDING,
)
