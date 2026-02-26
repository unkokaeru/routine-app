package com.routine.daily.di

import android.content.Context
import androidx.room.Room
import com.routine.daily.data.db.RoutineDatabase
import com.routine.daily.data.db.dao.ItemCompletionDao
import com.routine.daily.data.db.dao.RoutineDao
import com.routine.daily.data.db.dao.RoutineItemDao
import com.routine.daily.data.db.dao.TagDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): RoutineDatabase =
        Room.databaseBuilder(
            context,
            RoutineDatabase::class.java,
            "routine_database",
        ).build()

    @Provides
    fun provideTagDao(db: RoutineDatabase): TagDao = db.tagDao()

    @Provides
    fun provideRoutineDao(db: RoutineDatabase): RoutineDao = db.routineDao()

    @Provides
    fun provideRoutineItemDao(db: RoutineDatabase): RoutineItemDao = db.routineItemDao()

    @Provides
    fun provideItemCompletionDao(db: RoutineDatabase): ItemCompletionDao = db.itemCompletionDao()
}
