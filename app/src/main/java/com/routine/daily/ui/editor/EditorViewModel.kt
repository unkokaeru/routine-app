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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    val editingItem: RoutineItem? = null,
    val editingTag: Tag? = null,
    val showItemDialog: Boolean = false,
    val showTagDialog: Boolean = false,
    val showRoutineDialog: Boolean = false,
)

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val tagRepository: TagRepository,
) : ViewModel() {

    private val selectedRoutineId = MutableStateFlow<String?>(null)
    private val refreshTrigger = MutableStateFlow(0L)

    val uiState: StateFlow<EditorUiState> = combine(
        routineRepository.observeAllRoutines(),
        tagRepository.observeAll(),
        selectedRoutineId,
        refreshTrigger,
    ) { routines, tags, selectedId, _ ->
        val effectiveId = selectedId ?: routines.firstOrNull()?.id
        val items = if (effectiveId != null) {
            routineRepository.getItemsByRoutine(effectiveId)
        } else {
            emptyList()
        }

        EditorUiState(
            routines = routines,
            selectedRoutineId = effectiveId,
            items = items,
            tags = tags,
            isLoading = false,
        )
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
            refresh()
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            val routine = routineRepository.getRoutineById(routineId) ?: return@launch
            routineRepository.deleteRoutine(routine)
            selectedRoutineId.value = null
            refresh()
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
        nestingLevel: Int,
    ) {
        viewModelScope.launch {
            val sortOrder = if (id == null) {
                routineRepository.getNextSortOrder(routineId, parentId)
            } else {
                routineRepository.getItemById(id)?.sortOrder ?: 0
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
            refresh()
        }
    }

    fun deleteItem(item: RoutineItem) {
        viewModelScope.launch {
            routineRepository.deleteItem(item)
            refresh()
        }
    }

    fun moveItemUp(item: RoutineItem) {
        viewModelScope.launch {
            val routineId = item.routineId
            val items = routineRepository.getItemsByRoutine(routineId)
            val siblings = items.filter { it.parentId == item.parentId }
            val index = siblings.indexOfFirst { it.id == item.id }
            if (index > 0) {
                val prev = siblings[index - 1]
                routineRepository.saveItem(item.copy(sortOrder = prev.sortOrder))
                routineRepository.saveItem(prev.copy(sortOrder = item.sortOrder))
                refresh()
            }
        }
    }

    fun moveItemDown(item: RoutineItem) {
        viewModelScope.launch {
            val routineId = item.routineId
            val items = routineRepository.getItemsByRoutine(routineId)
            val siblings = items.filter { it.parentId == item.parentId }
            val index = siblings.indexOfFirst { it.id == item.id }
            if (index < siblings.size - 1) {
                val next = siblings[index + 1]
                routineRepository.saveItem(item.copy(sortOrder = next.sortOrder))
                routineRepository.saveItem(next.copy(sortOrder = item.sortOrder))
                refresh()
            }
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
            val tag = Tag(
                id = id ?: name.lowercase().replace(" ", "_"),
                name = name,
                behavior = behavior,
                scheduledDays = scheduledDays,
                currentValue = defaultValue,
                sortOrder = if (id == null) tagRepository.getAll().size else {
                    tagRepository.getById(id)?.sortOrder ?: 0
                },
            )
            tagRepository.save(tag)
            refresh()
        }
    }

    fun deleteTag(tag: Tag) {
        viewModelScope.launch {
            tagRepository.delete(tag)
            refresh()
        }
    }

    private fun refresh() {
        refreshTrigger.value = System.currentTimeMillis()
    }
}
