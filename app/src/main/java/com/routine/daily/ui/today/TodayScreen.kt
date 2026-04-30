package com.routine.daily.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routine.daily.R
import com.routine.daily.data.model.CompletionStatus
import com.routine.daily.ui.components.ProgressHeader
import com.routine.daily.ui.components.RoutineItemCard
import com.routine.daily.ui.components.TagToggleRow
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TodayScreen(
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        state.isLoading -> LoadingView()
        !state.hasData -> EmptyState(
            title = stringResource(R.string.today_no_routine_title),
            description = stringResource(R.string.today_no_routine_desc),
        )
        else -> TodayContent(state = state, viewModel = viewModel)
    }
}

@Composable
private fun LoadingView() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyState(title: String, description: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TodayContent(
    state: TodayUiState,
    viewModel: TodayViewModel,
) {
    val completed = state.items.count { it.completionStatus == CompletionStatus.COMPLETED }
    val skipped = state.items.count { it.completionStatus == CompletionStatus.SKIPPED }
    val total = state.items.size

    val firstPendingIndex = state.items.indexOfFirst {
        it.completionStatus == CompletionStatus.PENDING
    }

    val listState = rememberLazyListState()

    LaunchedEffect(firstPendingIndex) {
        if (firstPendingIndex >= 0) {
            // +2 accounts for the leading header items (date row + progress row + tags row + divider)
            listState.animateScrollToItem(firstPendingIndex + 2)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp),
            ) {
                val dayName = state.date.dayOfWeek
                    .getDisplayName(TextStyle.FULL, Locale.getDefault())
                val dateStr = state.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy"))

                Text(text = dayName, style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                state.routine?.let {
                    Text(
                        text = it.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        item {
            ProgressHeader(
                completed = completed,
                skipped = skipped,
                total = total,
            )
        }

        item {
            TagToggleRow(
                tags = state.tags,
                resolvedValues = state.tagValues,
                onToggleManualTag = viewModel::toggleTag,
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }

        itemsIndexed(
            items = state.items,
            key = { _, item -> item.id },
        ) { index, item ->
            val isCurrent = index == firstPendingIndex
            RoutineItemCard(
                item = item,
                isCurrentItem = isCurrent,
                onComplete = { viewModel.markCompleted(item.id) },
                onSkip = { viewModel.markSkipped(item.id) },
                onUndo = { viewModel.markPending(item.id) },
                modifier = Modifier.animateItem(),
            )
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}
