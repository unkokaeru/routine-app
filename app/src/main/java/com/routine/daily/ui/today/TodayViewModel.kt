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
import com.routine.daily.util.currentDateFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val routine: Routine? = null,
    val items: List<RoutineItem> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val tagValues: Map<String, Boolean> = emptyMap(),
    val isLoading: Boolean = true,
    val hasData: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val tagRepository: TagRepository,
    private val completionRepository: CompletionRepository,
) : ViewModel() {

    val uiState: StateFlow<TodayUiState> = currentDateFlow()
        .flatMapLatest { date -> stateForDate(date) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TodayUiState(),
        )

    private fun stateForDate(date: LocalDate) =
        routineRepository.observeAllRoutines()
            .map { routines -> routines.firstOrNull { date.dayOfWeek in it.applicableDays } }
            .flatMapLatest { routine ->
                if (routine == null) {
                    flowOf(TodayUiState(date = date, isLoading = false, hasData = false))
                } else {
                    combine(
                        routineRepository.observeItemsByRoutine(routine.id),
                        tagRepository.observeAll(),
                        completionRepository.observeCompletions(date),
                    ) { items, tags, completions ->
                        val tagValues = tags.associate { it.id to it.resolveValueForDate(date) }
                        val visibleItems = items.filter { item ->
                            ConditionEvaluator.evaluate(item.condition, tagValues)
                        }
                        val enriched = visibleItems.map {
                            it.copy(completionStatus = completions[it.id] ?: CompletionStatus.PENDING)
                        }
                        TodayUiState(
                            date = date,
                            routine = routine,
                            items = enriched,
                            tags = tags,
                            tagValues = tagValues,
                            isLoading = false,
                            hasData = true,
                        )
                    }.onEach { state ->
                        // Ensure pending rows exist for visible items so SQL summaries are accurate.
                        completionRepository.initializeForDate(date, state.items.map { it.id })
                    }
                }
            }

    fun markCompleted(itemId: String) {
        viewModelScope.launch {
            completionRepository.markCompleted(itemId, uiState.value.date)
        }
    }

    fun markSkipped(itemId: String) {
        viewModelScope.launch {
            completionRepository.markSkipped(itemId, uiState.value.date)
        }
    }

    fun markPending(itemId: String) {
        viewModelScope.launch {
            completionRepository.markPending(itemId, uiState.value.date)
        }
    }

    fun toggleTag(tagId: String) {
        viewModelScope.launch {
            tagRepository.toggleManualTag(tagId)
        }
    }
}
