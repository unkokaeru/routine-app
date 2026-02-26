package com.routine.daily.data.repository

import com.routine.daily.data.db.dao.ItemCompletionDao
import com.routine.daily.data.db.dao.RoutineDao
import com.routine.daily.data.db.dao.RoutineItemDao
import com.routine.daily.data.db.dao.TagDao
import com.routine.daily.data.db.entity.RoutineEntity
import com.routine.daily.data.db.entity.RoutineItemEntity
import com.routine.daily.data.db.entity.TagEntity
import com.routine.daily.data.model.ImportExportData
import com.routine.daily.data.model.ImportRoutine
import com.routine.daily.data.model.ImportRoutineItem
import com.routine.daily.data.model.ImportTag
import com.routine.daily.data.model.Mappers.toDomain
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImportExportRepository @Inject constructor(
    private val tagDao: TagDao,
    private val routineDao: RoutineDao,
    private val routineItemDao: RoutineItemDao,
    private val completionDao: ItemCompletionDao,
) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun importData(jsonString: String): Result<Unit> = runCatching {
        val data = json.decodeFromString<ImportExportData>(jsonString)

        completionDao.deleteAll()
        routineItemDao.deleteAll()
        routineDao.deleteAll()
        tagDao.deleteAll()

        val tagEntities = data.tags.mapIndexed { index, tag ->
            TagEntity(
                id = tag.id,
                name = tag.name,
                behavior = tag.behavior.uppercase(),
                scheduledDays = tag.scheduledDays
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString(",") { it.uppercase() },
                currentValue = tag.defaultValue,
                lastUpdatedDate = LocalDate.now().toString(),
                sortOrder = tag.sortOrder.takeIf { it > 0 } ?: index,
            )
        }
        tagDao.upsertAll(tagEntities)

        data.routines.forEachIndexed { routineIndex, importRoutine ->
            val routineEntity = RoutineEntity(
                id = importRoutine.id,
                name = importRoutine.name,
                applicableDays = importRoutine.applicableDays.joinToString(",") { it.uppercase() },
                sortOrder = routineIndex,
            )
            routineDao.upsert(routineEntity)

            val flatItems = mutableListOf<RoutineItemEntity>()
            flattenItems(
                items = importRoutine.items,
                routineId = importRoutine.id,
                parentId = null,
                nestingLevel = 0,
                output = flatItems,
                sortCounter = SortCounter(),
            )
            routineItemDao.upsertAll(flatItems)
        }
    }

    suspend fun exportData(): String {
        val tags = tagDao.getAll().map { entity ->
            val domain = entity.toDomain()
            ImportTag(
                id = domain.id,
                name = domain.name,
                behavior = domain.behavior.name,
                scheduledDays = domain.scheduledDays.map { it.name },
                defaultValue = domain.currentValue,
                sortOrder = domain.sortOrder,
            )
        }

        val routines = routineDao.getAll().map { routineEntity ->
            val routine = routineEntity.toDomain()
            val items = routineItemDao.getByRoutine(routine.id)
            val tree = buildItemTree(items)
            ImportRoutine(
                id = routine.id,
                name = routine.name,
                applicableDays = routine.applicableDays.map { it.name },
                items = tree,
            )
        }

        return json.encodeToString(
            ImportExportData.serializer(),
            ImportExportData(tags = tags, routines = routines),
        )
    }

    private fun flattenItems(
        items: List<ImportRoutineItem>,
        routineId: String,
        parentId: String?,
        nestingLevel: Int,
        output: MutableList<RoutineItemEntity>,
        sortCounter: SortCounter,
    ) {
        items.forEach { item ->
            val order = sortCounter.next()
            output.add(
                RoutineItemEntity(
                    id = item.id,
                    routineId = routineId,
                    parentId = parentId,
                    title = item.title,
                    description = item.description,
                    startTime = item.startTime,
                    endTime = item.endTime,
                    sortOrder = order,
                    condition = item.condition,
                    nestingLevel = nestingLevel,
                ),
            )
            if (item.children.isNotEmpty()) {
                flattenItems(
                    items = item.children,
                    routineId = routineId,
                    parentId = item.id,
                    nestingLevel = nestingLevel + 1,
                    output = output,
                    sortCounter = sortCounter,
                )
            }
        }
    }

    private fun buildItemTree(items: List<RoutineItemEntity>): List<ImportRoutineItem> {
        val byParent = items.groupBy { it.parentId }

        fun buildChildren(parentId: String?): List<ImportRoutineItem> =
            byParent[parentId]
                ?.sortedBy { it.sortOrder }
                ?.map { entity ->
                    ImportRoutineItem(
                        id = entity.id,
                        title = entity.title,
                        description = entity.description,
                        startTime = entity.startTime,
                        endTime = entity.endTime,
                        condition = entity.condition,
                        children = buildChildren(entity.id),
                    )
                } ?: emptyList()

        return buildChildren(null)
    }

    private class SortCounter {
        private var value = 0
        fun next(): Int = value++
    }
}
