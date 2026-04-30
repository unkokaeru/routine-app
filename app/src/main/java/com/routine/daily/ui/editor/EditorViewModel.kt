package com.routine.daily.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.routine.daily.data.model.Routine
import com.routine.daily.data.model.RoutineItem
import com.routine.daily.data.model.Tag
import com.routine.daily.data.model.TagBehavior
import com.routine.daily.data.repository.RoutineRepository
import com.routine.daily.data.repository.TagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject

data class EditorUiState(
    val routines: List<Routine> = emptyList(),
    val selectedRoutineId: String? = null,
    val items: List<RoutineItem> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val tagRepository: TagRepository,
) : ViewModel() {

    private val selectedRoutineId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<EditorUiState> = combine(
        routineRepository.observeAllRoutines(),
        tagRepository.observeAll(),
        selectedRoutineId,
    ) { routines, tags, selectedId ->
        Triple(routines, tags, selectedId)
    }.flatMapLatest { (routines, tags, selectedId) ->
        val effectiveId = selectedId ?: routines.firstOrNull()?.id
        if (effectiveId == null) {
            flowOf(EditorUiState(routines = routines, tags = tags, isLoading = false))
        } else {
            routineRepository.observeItemsByRoutine(effectiveId).map { items ->
                EditorUiState(
                    routines = routines,
                    selectedRoutineId = effectiveId,
                    items = items,
                    tags = tags,
                    isLoading = false,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EditorUiState(),
    )

    fun selectRoutine(routineId: String) {
        selectedRoutineId.value = routineId
    }

    fun saveRoutine(id: String?, name: String, days: List<DayOfWeek>) {
        viewModelScope.launch {
            val routine = Routine(
                id = id ?: UUID.randomUUID().toString(),
                name = name,
                applicableDays = days,
                sortOrder = if (id == null) {
                    routineRepository.getAllRoutines().size
                } else {
                    routineRepository.getRoutineById(id)?.sortOrder ?: 0
                },
            )
            routineRepository.saveRoutine(routine)
            if (id == null) selectedRoutineId.value = routine.id
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            val routine = routineRepository.getRoutineById(routineId) ?: return@launch
            routineRepository.deleteRoutine(routine)
            if (selectedRoutineId.value == routineId) selectedRoutineId.value = null
        }
    }

    fun saveItem(
        id: String?,
        routineId: String,
        parentId: String?,
        title: String,
        description: String?,
        startTime: LocalTime?,
        endTime: LocalTime?,
        condition: String?,
    ) {
        viewModelScope.launch {
            val sortOrder = if (id == null) {
                routineRepository.getNextSortOrder(routineId, parentId)
            } else {
                routineRepository.getItemById(id)?.sortOrder ?: 0
            }
            val nestingLevel = if (parentId == null) {
                0
            } else {
                (routineRepository.getItemById(parentId)?.nestingLevel ?: 0) + 1
            }
            val item = RoutineItem(
                id = id ?: UUID.randomUUID().toString(),
                routineId = routineId,
                parentId = parentId,
                title = title,
                description = description,
                startTime = startTime,
                endTime = endTime,
                sortOrder = sortOrder,
                condition = condition,
                nestingLevel = nestingLevel,
            )
            routineRepository.saveItem(item)
        }
    }

    fun deleteItem(item: RoutineItem) {
        viewModelScope.launch {
            routineRepository.deleteItem(item)
        }
    }

    fun moveItemUp(item: RoutineItem) = swapWithSibling(item, offset = -1)
    fun moveItemDown(item: RoutineItem) = swapWithSibling(item, offset = +1)

    private fun swapWithSibling(item: RoutineItem, offset: Int) {
        viewModelScope.launch {
            val siblings = routineRepository.getItemsByRoutine(item.routineId)
                .filter { it.parentId == item.parentId }
            val index = siblings.indexOfFirst { it.id == item.id }
            val targetIndex = index + offset
            if (index < 0 || targetIndex !in siblings.indices) return@launch
            val other = siblings[targetIndex]
            routineRepository.saveItem(item.copy(sortOrder = other.sortOrder))
            routineRepository.saveItem(other.copy(sortOrder = item.sortOrder))
        }
    }

    fun saveTag(
        id: String?,
        name: String,
        behavior: TagBehavior,
        scheduledDays: List<DayOfWeek>,
        defaultValue: Boolean,
    ) {
        viewModelScope.launch {
            val effectiveId = id ?: name.trim()
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifEmpty { UUID.randomUUID().toString().take(8) }
            val tag = Tag(
                id = effectiveId,
                name = name,
                behavior = behavior,
                scheduledDays = scheduledDays,
                currentValue = defaultValue,
                sortOrder = if (id == null) tagRepository.getAll().size else {
                    tagRepository.getById(id)?.sortOrder ?: 0
                },
            )
            tagRepository.save(tag)
        }
    }

    fun deleteTag(tag: Tag) {
        viewModelScope.launch {
            tagRepository.delete(tag)
        }
    }
}
