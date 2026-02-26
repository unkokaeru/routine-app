package com.routine.daily.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.routine.daily.data.db.entity.RoutineItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineItemDao {

    @Query("SELECT * FROM routine_items WHERE routineId = :routineId ORDER BY sortOrder ASC")
    fun observeByRoutine(routineId: String): Flow<List<RoutineItemEntity>>

    @Query("SELECT * FROM routine_items WHERE routineId = :routineId ORDER BY sortOrder ASC")
    suspend fun getByRoutine(routineId: String): List<RoutineItemEntity>

    @Query("SELECT * FROM routine_items WHERE id = :id")
    suspend fun getById(id: String): RoutineItemEntity?

    @Query("SELECT * FROM routine_items WHERE parentId = :parentId ORDER BY sortOrder ASC")
    suspend fun getChildren(parentId: String): List<RoutineItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RoutineItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<RoutineItemEntity>)

    @Update
    suspend fun update(item: RoutineItemEntity)

    @Delete
    suspend fun delete(item: RoutineItemEntity)

    @Query("DELETE FROM routine_items WHERE routineId = :routineId")
    suspend fun deleteByRoutine(routineId: String)

    @Query("DELETE FROM routine_items")
    suspend fun deleteAll()

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM routine_items WHERE routineId = :routineId AND parentId IS :parentId")
    suspend fun getNextSortOrder(routineId: String, parentId: String?): Int
}
