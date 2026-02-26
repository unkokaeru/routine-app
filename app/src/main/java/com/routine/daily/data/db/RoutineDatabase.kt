package com.routine.daily.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.routine.daily.data.db.dao.ItemCompletionDao
import com.routine.daily.data.db.dao.RoutineDao
import com.routine.daily.data.db.dao.RoutineItemDao
import com.routine.daily.data.db.dao.TagDao
import com.routine.daily.data.db.entity.ItemCompletionEntity
import com.routine.daily.data.db.entity.RoutineEntity
import com.routine.daily.data.db.entity.RoutineItemEntity
import com.routine.daily.data.db.entity.TagEntity

@Database(
    entities = [
        TagEntity::class,
        RoutineEntity::class,
        RoutineItemEntity::class,
        ItemCompletionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RoutineDatabase : RoomDatabase() {
    abstract fun tagDao(): TagDao
    abstract fun routineDao(): RoutineDao
    abstract fun routineItemDao(): RoutineItemDao
    abstract fun itemCompletionDao(): ItemCompletionDao
}
