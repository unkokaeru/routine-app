package com.routine.daily.data.repository

import com.routine.daily.data.db.dao.TagDao
import com.routine.daily.data.model.Mappers.toDomain
import com.routine.daily.data.model.Mappers.toEntity
import com.routine.daily.data.model.Tag
import com.routine.daily.data.model.TagBehavior
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TagRepository @Inject constructor(
    private val tagDao: TagDao,
) {

    fun observeAll(): Flow<List<Tag>> =
        tagDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun getAll(): List<Tag> =
        tagDao.getAll().map { it.toDomain() }

    suspend fun getById(id: String): Tag? =
        tagDao.getById(id)?.toDomain()

    suspend fun save(tag: Tag) {
        tagDao.upsert(tag.toEntity())
    }

    suspend fun delete(tag: Tag) {
        tagDao.delete(tag.toEntity())
    }

    suspend fun toggleManualTag(id: String) {
        val tag = tagDao.getById(id) ?: return
        val today = LocalDate.now().toString()
        tagDao.updateValue(id, !tag.currentValue, today)
    }

    suspend fun resolveTagValuesForDate(date: LocalDate): Map<String, Boolean> {
        val tags = getAll()
        return tags.associate { tag -> tag.id to tag.resolveValueForDate(date) }
    }

    suspend fun advanceAlternateTags(date: LocalDate) {
        val tags = getAll().filter { it.behavior == TagBehavior.ALTERNATE }
        for (tag in tags) {
            val newValue = tag.resolveValueForDate(date)
            tagDao.updateValue(tag.id, newValue, date.toString())
        }
    }
}
