package com.routine.daily.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ImportExportData(
    val version: Int = 1,
    val tags: List<ImportTag> = emptyList(),
    val routines: List<ImportRoutine> = emptyList(),
)

@Serializable
data class ImportTag(
    val id: String,
    val name: String,
    val behavior: String,
    val scheduledDays: List<String> = emptyList(),
    val defaultValue: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
data class ImportRoutine(
    val id: String,
    val name: String,
    val applicableDays: List<String>,
    val items: List<ImportRoutineItem> = emptyList(),
)

@Serializable
data class ImportRoutineItem(
    val id: String,
    val title: String,
    val description: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val condition: String? = null,
    val children: List<ImportRoutineItem> = emptyList(),
)
