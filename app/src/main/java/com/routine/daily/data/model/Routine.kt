package com.routine.daily.data.model

import java.time.DayOfWeek

data class Routine(
    val id: String,
    val name: String,
    val applicableDays: List<DayOfWeek>,
    val sortOrder: Int = 0,
)
