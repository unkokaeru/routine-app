package com.routine.daily.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Label
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routine.daily.data.model.RoutineItem
import com.routine.daily.data.model.Tag
import java.time.format.DateTimeFormatter

@Composable
fun EditorScreen(
    viewModel: EditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<RoutineItem?>(null) }
    var showTagDialog by remember { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<Tag?>(null) }
    var showRoutineDialog by remember { mutableStateOf(false) }
    var editingRoutineId by remember { mutableStateOf<String?>(null) }

    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.routines.isNotEmpty()) {
                val selectedIndex = state.routines
                    .indexOfFirst { it.id == state.selectedRoutineId }
                    .coerceAtLeast(0)

                ScrollableTabRow(
                    selectedTabIndex = selectedIndex,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    state.routines.forEachIndexed { _, routine ->
                        Tab(
                            selected = routine.id == state.selectedRoutineId,
                            onClick = { viewModel.selectRoutine(routine.id) },
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(routine.name)
                                    IconButton(
                                        onClick = {
                                            editingRoutineId = routine.id
                                            showRoutineDialog = true
                                        },
                                        modifier = Modifier.size(20.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit routine",
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            },
                        )
                    }

                    Tab(
                        selected = false,
                        onClick = {
                            editingRoutineId = null
                            showRoutineDialog = true
                        },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("New")
                            }
                        },
                    )
                }
            } else {
                TextButton(
                    onClick = {
                        editingRoutineId = null
                        showRoutineDialog = true
                    },
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Create your first routine")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Tags",
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(onClick = {
                    editingTag = null
                    showTagDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Add Tag")
                }
            }

            if (state.tags.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    items(state.tags, key = { it.id }) { tag ->
                        TagRow(
                            tag = tag,
                            onEdit = {
                                editingTag = tag
                                showTagDialog = true
                            },
                            onDelete = { viewModel.deleteTag(tag) },
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

            Text(
                text = "Items",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                items(state.items, key = { it.id }) { item ->
                    EditorItemRow(
                        item = item,
                        onEdit = {
                            editingItem = item
                            showItemDialog = true
                        },
                        onDelete = { viewModel.deleteItem(item) },
                        onMoveUp = { viewModel.moveItemUp(item) },
                        onMoveDown = { viewModel.moveItemDown(item) },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingItem = null
                showItemDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Add Item") },
        )
    }

    if (showItemDialog && state.selectedRoutineId != null) {
        val parentOptions = state.items
            .filter { it.parentId == null }
            .map { it.id to it.title }

        ItemEditorDialog(
            item = editingItem,
            routineId = state.selectedRoutineId!!,
            availableParentIds = parentOptions,
            tags = state.tags,
            onSave = { id, parentId, title, description, startTime, endTime, condition, nestingLevel ->
                viewModel.saveItem(
                    id = id,
                    routineId = state.selectedRoutineId!!,
                    parentId = parentId,
                    title = title,
                    description = description,
                    startTime = startTime,
                    endTime = endTime,
                    condition = condition,
                    nestingLevel = nestingLevel,
                )
                showItemDialog = false
                editingItem = null
            },
            onDismiss = {
                showItemDialog = false
                editingItem = null
            },
        )
    }

    if (showTagDialog) {
        TagEditorDialog(
            tag = editingTag,
            onSave = { id, name, behavior, scheduledDays, defaultValue ->
                viewModel.saveTag(id, name, behavior, scheduledDays, defaultValue)
                showTagDialog = false
                editingTag = null
            },
            onDismiss = {
                showTagDialog = false
                editingTag = null
            },
        )
    }

    if (showRoutineDialog) {
        val existingRoutine = state.routines.firstOrNull { it.id == editingRoutineId }
        RoutineEditorDialog(
            routineId = editingRoutineId,
            routineName = existingRoutine?.name ?: "",
            routineDays = existingRoutine?.applicableDays ?: emptyList(),
            onSave = { id, name, days ->
                viewModel.saveRoutine(id, name, days)
                showRoutineDialog = false
                editingRoutineId = null
            },
            onDismiss = {
                showRoutineDialog = false
                editingRoutineId = null
            },
        )
    }
}

@Composable
private fun TagRow(
    tag: Tag,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Label,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            ) {
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${tag.behavior.name}${if (tag.scheduledDays.isNotEmpty()) " · ${tag.scheduledDays.joinToString(", ") { it.name.take(3) }}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun EditorItemRow(
    item: RoutineItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val startPadding = (item.nestingLevel * 24 + 16).dp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = 16.dp, top = 2.dp, bottom = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (item.startTime != null) {
                    Text(
                        text = buildString {
                            append(item.startTime.format(timeFormatter))
                            item.endTime?.let { append(" – ${it.format(timeFormatter)}") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.condition != null) {
                    Text(
                        text = "if: ${item.condition}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            IconButton(onClick = onMoveUp, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
