package com.routine.daily.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.routine.daily.data.model.CompletionStatus
import com.routine.daily.data.model.ConditionEvaluator
import com.routine.daily.data.model.Routine
import com.routine.daily.data.model.RoutineItem
import com.routine.daily.data.model.Tag
import com.routine.daily.data.repository.CompletionRepository
import com.routine.daily.data.repository.RoutineRepository
import com.routine.daily.data.repository.TagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val routine: Routine? = null,
    val items: List<RoutineItem> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val tagValues: Map<String, Boolean> = emptyMap(),
    val currentTime: LocalTime = LocalTime.now(),
    val isLoading: Boolean = true,
    val hasData: Boolean = true,
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val tagRepository: TagRepository,
    private val completionRepository: CompletionRepository,
) : ViewModel() {

    private val today = LocalDate.now()
    private val refreshTrigger = MutableStateFlow(0L)

    val uiState: StateFlow<TodayUiState> = combine(
        tagRepository.observeAll(),
        refreshTrigger,
    ) { tags, _ ->
        val routine = routineRepository.getRoutineForDay(today.dayOfWeek)
        if (routine == null) {
            TodayUiState(
                date = today,
                isLoading = false,
                hasData = false,
            )
        } else {
            val tagValues = tags.associate { it.id to it.resolveValueForDate(today) }
            val allItems = routineRepository.getItemsByRoutine(routine.id)
            val visibleItems = allItems.filter { item ->
                ConditionEvaluator.evaluate(item.condition, tagValues)
            }

            completionRepository.initializeForDate(today, visibleItems.map { it.id })
            val completions = completionRepository.getCompletions(today)

            val enrichedItems = visibleItems.map { item ->
                item.copy(completionStatus = completions[item.id] ?: CompletionStatus.PENDING)
            }

            TodayUiState(
                date = today,
                routine = routine,
                items = enrichedItems,
                tags = tags,
                tagValues = tagValues,
                currentTime = LocalTime.now(),
                isLoading = false,
                hasData = true,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    fun markCompleted(itemId: String) {
        viewModelScope.launch {
            completionRepository.markCompleted(itemId, today)
            refresh()
        }
    }

    fun markSkipped(itemId: String) {
        viewModelScope.launch {
            completionRepository.markSkipped(itemId, today)
            refresh()
        }
    }

    fun markPending(itemId: String) {
        viewModelScope.launch {
            completionRepository.markPending(itemId, today)
            refresh()
        }
    }

    fun toggleTag(tagId: String) {
        viewModelScope.launch {
            tagRepository.toggleManualTag(tagId)
            refresh()
        }
    }

    private fun refresh() {
        refreshTrigger.value = System.currentTimeMillis()
    }
}
