package com.routine.daily.data.model

import com.routine.daily.data.db.entity.ItemCompletionEntity
import com.routine.daily.data.db.entity.RoutineEntity
import com.routine.daily.data.db.entity.RoutineItemEntity
import com.routine.daily.data.db.entity.TagEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

object Mappers {

    private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun TagEntity.toDomain(): Tag = Tag(
        id = id,
        name = name,
        behavior = TagBehavior.valueOf(behavior),
        scheduledDays = scheduledDays
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.map { DayOfWeek.valueOf(it.trim()) }
            ?: emptyList(),
        currentValue = currentValue,
        lastUpdatedDate = lastUpdatedDate?.let { LocalDate.parse(it) },
        sortOrder = sortOrder,
    )

    fun Tag.toEntity(): TagEntity = TagEntity(
        id = id,
        name = name,
        behavior = behavior.name,
        scheduledDays = scheduledDays.takeIf { it.isNotEmpty() }?.joinToString(",") { it.name },
        currentValue = currentValue,
        lastUpdatedDate = lastUpdatedDate?.toString(),
        sortOrder = sortOrder,
    )

    fun RoutineEntity.toDomain(): Routine = Routine(
        id = id,
        name = name,
        applicableDays = applicableDays
            .split(",")
            .filter { it.isNotBlank() }
            .map { DayOfWeek.valueOf(it.trim()) },
        sortOrder = sortOrder,
    )

    fun Routine.toEntity(): RoutineEntity = RoutineEntity(
        id = id,
        name = name,
        applicableDays = applicableDays.joinToString(",") { it.name },
        sortOrder = sortOrder,
    )

    fun RoutineItemEntity.toDomain(
        completionStatus: CompletionStatus = CompletionStatus.PENDING,
    ): RoutineItem = RoutineItem(
        id = id,
        routineId = routineId,
        parentId = parentId,
        title = title,
        description = description,
        startTime = startTime?.let { LocalTime.parse(it, TIME_FORMAT) },
        endTime = endTime?.let { LocalTime.parse(it, TIME_FORMAT) },
        sortOrder = sortOrder,
        condition = condition,
        nestingLevel = nestingLevel,
        completionStatus = completionStatus,
    )

    fun RoutineItem.toEntity(): RoutineItemEntity = RoutineItemEntity(
        id = id,
        routineId = routineId,
        parentId = parentId,
        title = title,
        description = description,
        startTime = startTime?.format(TIME_FORMAT),
        endTime = endTime?.format(TIME_FORMAT),
        sortOrder = sortOrder,
        condition = condition,
        nestingLevel = nestingLevel,
    )

    fun ItemCompletionEntity.toStatus(): CompletionStatus =
        CompletionStatus.valueOf(status)
}
