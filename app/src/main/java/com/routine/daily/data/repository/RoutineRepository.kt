package com.routine.daily.data.repository

import com.routine.daily.data.db.dao.RoutineDao
import com.routine.daily.data.db.dao.RoutineItemDao
import com.routine.daily.data.model.Mappers.toDomain
import com.routine.daily.data.model.Mappers.toEntity
import com.routine.daily.data.model.Routine
import com.routine.daily.data.model.RoutineItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineRepository @Inject constructor(
    private val routineDao: RoutineDao,
    private val routineItemDao: RoutineItemDao,
) {

    fun observeAllRoutines(): Flow<List<Routine>> =
        routineDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun getAllRoutines(): List<Routine> =
        routineDao.getAll().map { it.toDomain() }

    suspend fun getRoutineForDay(day: DayOfWeek): Routine? =
        routineDao.getAll()
            .map { it.toDomain() }
            .firstOrNull { day in it.applicableDays }

    suspend fun getRoutineById(id: String): Routine? =
        routineDao.getById(id)?.toDomain()

    suspend fun saveRoutine(routine: Routine) {
        routineDao.upsert(routine.toEntity())
    }

    suspend fun deleteRoutine(routine: Routine) {
        routineDao.delete(routine.toEntity())
    }

    fun observeItemsByRoutine(routineId: String): Flow<List<RoutineItem>> =
        routineItemDao.observeByRoutine(routineId).map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun getItemsByRoutine(routineId: String): List<RoutineItem> =
        routineItemDao.getByRoutine(routineId).map { it.toDomain() }

    suspend fun getItemById(id: String): RoutineItem? =
        routineItemDao.getById(id)?.toDomain()

    suspend fun saveItem(item: RoutineItem) {
        routineItemDao.upsert(item.toEntity())
    }

    suspend fun saveItems(items: List<RoutineItem>) {
        routineItemDao.upsertAll(items.map { it.toEntity() })
    }

    suspend fun deleteItem(item: RoutineItem) {
        routineItemDao.delete(item.toEntity())
    }

    suspend fun getNextSortOrder(routineId: String, parentId: String?): Int =
        routineItemDao.getNextSortOrder(routineId, parentId)
}
