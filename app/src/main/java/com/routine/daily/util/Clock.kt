package com.routine.daily.util

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Emits at a regular interval, used to periodically re-derive time-dependent UI state.
 * The first emission is immediate; subsequent emissions occur every [periodMillis].
 */
fun tickFlow(periodMillis: Long): Flow<Long> = flow {
    while (true) {
        emit(System.currentTimeMillis())
        delay(periodMillis)
    }
}

/** Emits the current [LocalDate] whenever it changes (checked each minute). */
fun currentDateFlow(): Flow<LocalDate> = flow {
    var last: LocalDate? = null
    while (true) {
        val now = LocalDate.now()
        if (now != last) {
            emit(now)
            last = now
        }
        delay(MINUTE_MS)
    }
}

/** Emits the current [LocalTime] approximately once a minute. */
fun currentTimeFlow(): Flow<LocalTime> = flow {
    while (true) {
        emit(LocalTime.now())
        delay(MINUTE_MS)
    }
}

fun nowDateTime(): LocalDateTime = LocalDateTime.now()

private const val MINUTE_MS = 60_000L
