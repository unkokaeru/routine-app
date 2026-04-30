package com.routine.daily.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.routine.daily.data.db.dao.DailySummary
import com.routine.daily.data.repository.CompletionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class StatsUiState(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val dailySummaries: List<DailySummary> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val completionRepository: CompletionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        loadStats()
    }

    fun loadStats() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val thirtyDaysAgo = today.minusDays(29)

            val summaries = completionRepository.getDailySummaries(thirtyDaysAgo, today)
            val currentStreak = completionRepository.calculateCurrentStreak()

            val fullDates = completionRepository.getFullCompletionDates().sorted()
            val bestStreak = maxOf(currentStreak, longestConsecutiveRun(fullDates))

            _uiState.value = StatsUiState(
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                dailySummaries = summaries,
                isLoading = false,
            )
        }
    }
}

/** Returns the length of the longest run of consecutive dates within [sortedDates]. */
internal fun longestConsecutiveRun(sortedDates: List<LocalDate>): Int {
    if (sortedDates.isEmpty()) return 0
    var best = 1
    var current = 1
    for (i in 1 until sortedDates.size) {
        if (sortedDates[i] == sortedDates[i - 1].plusDays(1)) {
            current++
            best = maxOf(best, current)
        } else {
            current = 1
        }
    }
    return best
}
