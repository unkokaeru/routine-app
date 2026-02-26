package com.routine.daily.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.routine.daily.data.db.entity.ItemCompletionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemCompletionDao {

    @Query("SELECT * FROM item_completions WHERE date = :date")
    fun observeByDate(date: String): Flow<List<ItemCompletionEntity>>

    @Query("SELECT * FROM item_completions WHERE date = :date")
    suspend fun getByDate(date: String): List<ItemCompletionEntity>

    @Query("SELECT * FROM item_completions WHERE itemId = :itemId AND date = :date")
    suspend fun get(itemId: String, date: String): ItemCompletionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(completion: ItemCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(completions: List<ItemCompletionEntity>)

    @Query("DELETE FROM item_completions WHERE date = :date")
    suspend fun deleteByDate(date: String)

    @Query("DELETE FROM item_completions")
    suspend fun deleteAll()

    @Query(
        """
        SELECT date, 
               COUNT(*) as total,
               SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) as completed
        FROM item_completions
        WHERE date >= :startDate AND date <= :endDate
        GROUP BY date
        ORDER BY date ASC
        """
    )
    suspend fun getDailySummaries(startDate: String, endDate: String): List<DailySummary>

    @Query(
        """
        SELECT date
        FROM item_completions
        WHERE status = 'COMPLETED'
        GROUP BY date
        HAVING COUNT(*) = (
            SELECT COUNT(*) FROM item_completions WHERE item_completions.date = date
        )
        ORDER BY date DESC
        """
    )
    suspend fun getFullCompletionDates(): List<String>
}

data class DailySummary(
    val date: String,
    val total: Int,
    val completed: Int,
)
