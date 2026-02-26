package com.routine.daily.data.repository

import com.routine.daily.data.db.dao.DailySummary
import com.routine.daily.data.db.dao.ItemCompletionDao
import com.routine.daily.data.db.entity.ItemCompletionEntity
import com.routine.daily.data.model.CompletionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CompletionRepository @Inject constructor(
    private val completionDao: ItemCompletionDao,
) {

    fun observeCompletions(date: LocalDate): Flow<Map<String, CompletionStatus>> =
        completionDao.observeByDate(date.toString()).map { entities ->
            entities.associate { it.itemId to CompletionStatus.valueOf(it.status) }
        }

    suspend fun getCompletions(date: LocalDate): Map<String, CompletionStatus> =
        completionDao.getByDate(date.toString())
            .associate { it.itemId to CompletionStatus.valueOf(it.status) }

    suspend fun markCompleted(itemId: String, date: LocalDate) {
        completionDao.upsert(
            ItemCompletionEntity(
                date = date.toString(),
                itemId = itemId,
                status = CompletionStatus.COMPLETED.name,
                completedAt = LocalDateTime.now().toString(),
            ),
        )
    }

    suspend fun markSkipped(itemId: String, date: LocalDate) {
        completionDao.upsert(
            ItemCompletionEntity(
                date = date.toString(),
                itemId = itemId,
                status = CompletionStatus.SKIPPED.name,
                completedAt = LocalDateTime.now().toString(),
            ),
        )
    }

    suspend fun markPending(itemId: String, date: LocalDate) {
        completionDao.upsert(
            ItemCompletionEntity(
                date = date.toString(),
                itemId = itemId,
                status = CompletionStatus.PENDING.name,
                completedAt = null,
            ),
        )
    }

    suspend fun initializeForDate(date: LocalDate, itemIds: List<String>) {
        val existing = completionDao.getByDate(date.toString()).map { it.itemId }.toSet()
        val newCompletions = itemIds
            .filter { it !in existing }
            .map { itemId ->
                ItemCompletionEntity(
                    date = date.toString(),
                    itemId = itemId,
                    status = CompletionStatus.PENDING.name,
                    completedAt = null,
                )
            }
        if (newCompletions.isNotEmpty()) {
            completionDao.upsertAll(newCompletions)
        }
    }

    suspend fun getDailySummaries(
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<DailySummary> =
        completionDao.getDailySummaries(startDate.toString(), endDate.toString())

    suspend fun getFullCompletionDates(): List<LocalDate> =
        completionDao.getFullCompletionDates().map { LocalDate.parse(it) }

    suspend fun calculateCurrentStreak(): Int {
        val completionDates = getFullCompletionDates().toSet()
        if (completionDates.isEmpty()) return 0

        var streak = 0
        var current = LocalDate.now()

        if (current !in completionDates) {
            current = current.minusDays(1)
        }

        while (current in completionDates) {
            streak++
            current = current.minusDays(1)
        }

        return streak
    }
}
