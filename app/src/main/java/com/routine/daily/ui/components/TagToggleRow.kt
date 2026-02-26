package com.routine.daily.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.routine.daily.data.model.Tag
import com.routine.daily.data.model.TagBehavior

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagToggleRow(
    tags: List<Tag>,
    resolvedValues: Map<String, Boolean>,
    onToggleManualTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tags.isEmpty()) return

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tags.forEach { tag ->
            val isActive = resolvedValues[tag.id] ?: false
            val icon = when (tag.behavior) {
                TagBehavior.MANUAL -> Icons.Default.ToggleOn
                TagBehavior.ALTERNATE -> Icons.Default.Autorenew
                TagBehavior.SCHEDULED -> Icons.Default.CalendarMonth
            }

            FilterChip(
                selected = isActive,
                onClick = {
                    if (tag.behavior == TagBehavior.MANUAL) {
                        onToggleManualTag(tag.id)
                    }
                },
                label = {
                    Text(
                        text = tag.name,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = tag.behavior.name,
                        modifier = Modifier.size(16.dp),
                    )
                },
                enabled = tag.behavior == TagBehavior.MANUAL,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}
