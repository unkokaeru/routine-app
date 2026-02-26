package com.routine.daily.data.model

import java.time.DayOfWeek
import java.time.LocalDate

data class Tag(
    val id: String,
    val name: String,
    val behavior: TagBehavior,
    val scheduledDays: List<DayOfWeek> = emptyList(),
    val currentValue: Boolean = false,
    val lastUpdatedDate: LocalDate? = null,
    val sortOrder: Int = 0,
) {

    fun resolveValueForDate(date: LocalDate): Boolean = when (behavior) {
        TagBehavior.MANUAL -> currentValue
        TagBehavior.ALTERNATE -> resolveAlternateValue(date)
        TagBehavior.SCHEDULED -> date.dayOfWeek in scheduledDays
    }

    private fun resolveAlternateValue(date: LocalDate): Boolean {
        val anchor = lastUpdatedDate ?: date
        val daysBetween = java.time.temporal.ChronoUnit.DAYS.between(anchor, date)
        return if (daysBetween % 2 == 0L) currentValue else !currentValue
    }
}
