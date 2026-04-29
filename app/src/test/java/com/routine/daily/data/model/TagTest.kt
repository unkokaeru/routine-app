package com.routine.daily.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TagTest {

    private val date = LocalDate.of(2026, 1, 5) // Monday

    @Test fun `manual tag returns currentValue regardless of date`() {
        val tag = Tag(
            id = "x",
            name = "X",
            behavior = TagBehavior.MANUAL,
            currentValue = true,
            lastUpdatedDate = LocalDate.of(2024, 1, 1),
        )
        assertTrue(tag.resolveValueForDate(date))
        assertTrue(tag.resolveValueForDate(date.plusDays(100)))
    }

    @Test fun `scheduled tag is true on its days`() {
        val tag = Tag(
            id = "weekday",
            name = "Weekday",
            behavior = TagBehavior.SCHEDULED,
            scheduledDays = listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
        )
        assertTrue(tag.resolveValueForDate(LocalDate.of(2026, 1, 5))) // Monday
        assertTrue(tag.resolveValueForDate(LocalDate.of(2026, 1, 6))) // Tuesday
        assertFalse(tag.resolveValueForDate(LocalDate.of(2026, 1, 7))) // Wednesday
    }

    @Test fun `alternate tag flips each day relative to anchor`() {
        val anchor = LocalDate.of(2026, 1, 1)
        val tag = Tag(
            id = "alt",
            name = "Alt",
            behavior = TagBehavior.ALTERNATE,
            currentValue = true,
            lastUpdatedDate = anchor,
        )
        // anchor day: returns currentValue
        assertEquals(true, tag.resolveValueForDate(anchor))
        // +1: flipped
        assertEquals(false, tag.resolveValueForDate(anchor.plusDays(1)))
        // +2: same as anchor
        assertEquals(true, tag.resolveValueForDate(anchor.plusDays(2)))
        // +3: flipped again
        assertEquals(false, tag.resolveValueForDate(anchor.plusDays(3)))
    }

    @Test fun `alternate tag with null anchor uses date itself`() {
        val tag = Tag(
            id = "alt",
            name = "Alt",
            behavior = TagBehavior.ALTERNATE,
            currentValue = false,
            lastUpdatedDate = null,
        )
        assertEquals(false, tag.resolveValueForDate(date))
    }
}
