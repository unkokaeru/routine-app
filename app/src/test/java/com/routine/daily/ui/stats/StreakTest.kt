package com.routine.daily.ui.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakTest {

    @Test fun `empty list is zero`() {
        assertEquals(0, longestConsecutiveRun(emptyList()))
    }

    @Test fun `single date is one`() {
        assertEquals(1, longestConsecutiveRun(listOf(LocalDate.of(2026, 1, 1))))
    }

    @Test fun `consecutive dates count up`() {
        val start = LocalDate.of(2026, 1, 1)
        val dates = (0..4L).map { start.plusDays(it) }
        assertEquals(5, longestConsecutiveRun(dates))
    }

    @Test fun `longest run from disjoint segments`() {
        val dates = listOf(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 2),
            LocalDate.of(2026, 1, 5),
            LocalDate.of(2026, 1, 6),
            LocalDate.of(2026, 1, 7),
            LocalDate.of(2026, 1, 8),
        )
        assertEquals(4, longestConsecutiveRun(dates))
    }

    @Test fun `duplicate dates do not extend run`() {
        // The duplicate breaks the run, but the next consecutive day still counts.
        val dates = listOf(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 2),
        )
        assertEquals(2, longestConsecutiveRun(dates))
    }
}
