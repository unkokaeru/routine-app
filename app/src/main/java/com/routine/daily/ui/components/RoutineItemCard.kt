package com.routine.daily.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.routine.daily.data.model.CompletionStatus
import com.routine.daily.data.model.RoutineItem
import com.routine.daily.ui.theme.Green200
import com.routine.daily.ui.theme.Green500
import com.routine.daily.ui.theme.Grey300
import com.routine.daily.ui.theme.Grey600
import com.routine.daily.ui.theme.Orange200
import com.routine.daily.ui.theme.Orange500
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun RoutineItemCard(
    item: RoutineItem,
    isCurrentItem: Boolean,
    onComplete: () -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val startPadding = (item.nestingLevel * 24).dp

    val backgroundColor by animateColorAsState(
        targetValue = when {
            item.completionStatus == CompletionStatus.COMPLETED ->
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            item.completionStatus == CompletionStatus.SKIPPED ->
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            isCurrentItem ->
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.surface
        },
        label = "itemBackground",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = 4.dp, top = 2.dp, bottom = 2.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isCurrentItem) 4.dp else 1.dp,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusIndicator(status = item.completionStatus, isCurrent = isCurrentItem)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (item.startTime != null) {
                    val timeText = buildString {
                        append(item.startTime.format(timeFormatter))
                        if (item.endTime != null) {
                            append(" – ")
                            append(item.endTime.format(timeFormatter))
                        }
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrentItem) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (item.completionStatus == CompletionStatus.COMPLETED) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        },
                        fontStyle = if (item.completionStatus == CompletionStatus.SKIPPED) {
                            FontStyle.Italic
                        } else {
                            FontStyle.Normal
                        },
                    ),
                    color = when (item.completionStatus) {
                        CompletionStatus.COMPLETED -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        CompletionStatus.SKIPPED -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                if (item.description != null) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (item.condition != null) {
                    Text(
                        text = "⚙ conditional",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f),
                    )
                }
            }

            when (item.completionStatus) {
                CompletionStatus.PENDING -> {
                    IconButton(onClick = onComplete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Mark done",
                            tint = Green500,
                        )
                    }
                    IconButton(onClick = onSkip, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Skip",
                            tint = Orange500,
                        )
                    }
                }
                else -> {
                    IconButton(onClick = onUndo, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Undo,
                            contentDescription = "Undo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusIndicator(
    status: CompletionStatus,
    isCurrent: Boolean,
) {
    val color by animateColorAsState(
        targetValue = when {
            status == CompletionStatus.COMPLETED -> Green500
            status == CompletionStatus.SKIPPED -> Orange500
            isCurrent -> MaterialTheme.colorScheme.primary
            else -> Grey300
        },
        label = "statusColor",
    )

    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun TimeIndicatorLine(
    currentTime: LocalTime,
    modifier: Modifier = Modifier,
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = currentTime.format(timeFormatter),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.width(40.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                .padding(vertical = 0.5.dp),
        )
    }
}
