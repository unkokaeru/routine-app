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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routine.daily.R
import com.routine.daily.data.model.Routine
import com.routine.daily.data.model.RoutineItem
import com.routine.daily.data.model.Tag
import java.time.format.DateTimeFormatter

private val ITEM_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private sealed interface EditorDialog {
    data class Item(val item: RoutineItem?) : EditorDialog
    data class TagDialog(val tag: Tag?) : EditorDialog
    data class RoutineDialog(val routineId: String?) : EditorDialog
    data class ConfirmDeleteItem(val item: RoutineItem) : EditorDialog
    data class ConfirmDeleteTag(val tag: Tag) : EditorDialog
    data class ConfirmDeleteRoutine(val routine: Routine) : EditorDialog
}

@Composable
fun EditorScreen(
    viewModel: EditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<EditorDialog?>(null) }
    val openDialog: (EditorDialog) -> Unit = { dialog = it }

    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.routines.isNotEmpty()) {
                RoutineTabs(
                    routines = state.routines,
                    selectedId = state.selectedRoutineId,
                    onSelect = viewModel::selectRoutine,
                    onEditRoutine = { id -> dialog = EditorDialog.RoutineDialog(id) },
                    onCreateRoutine = { dialog = EditorDialog.RoutineDialog(null) },
                )
            } else {
                TextButton(
                    onClick = { dialog = EditorDialog.RoutineDialog(null) },
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(stringResource(R.string.editor_create_first_routine))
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
                    text = stringResource(R.string.editor_tags),
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(onClick = { dialog = EditorDialog.TagDialog(null) }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.editor_add_tag))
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
                            onEdit = { dialog = EditorDialog.TagDialog(tag) },
                            onDelete = { dialog = EditorDialog.ConfirmDeleteTag(tag) },
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

            Text(
                text = stringResource(R.string.editor_items),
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
                        onEdit = { dialog = EditorDialog.Item(item) },
                        onDelete = { dialog = EditorDialog.ConfirmDeleteItem(item) },
                        onMoveUp = { viewModel.moveItemUp(item) },
                        onMoveDown = { viewModel.moveItemDown(item) },
                    )
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }

        if (state.selectedRoutineId != null) {
            ExtendedFloatingActionButton(
                onClick = { dialog = EditorDialog.Item(null) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.editor_add_item)) },
            )
        }
    }

    DialogHost(
        dialog = dialog,
        state = state,
        onDismiss = { dialog = null },
        openDialog = openDialog,
        viewModel = viewModel,
    )
}

@Composable
private fun DialogHost(
    dialog: EditorDialog?,
    state: EditorUiState,
    onDismiss: () -> Unit,
    openDialog: (EditorDialog) -> Unit,
    viewModel: EditorViewModel,
) {
    when (dialog) {
        is EditorDialog.Item -> {
            val routineId = state.selectedRoutineId ?: return
            ItemEditorDialog(
                item = dialog.item,
                routineId = routineId,
                availableParentIds = state.items
                    .filter { it.id != dialog.item?.id }
                    .map { Triple(it.id, it.title, it.nestingLevel) },
                tags = state.tags,
                onSave = { id, parentId, title, description, startTime, endTime, condition ->
                    viewModel.saveItem(
                        id = id,
                        routineId = routineId,
                        parentId = parentId,
                        title = title,
                        description = description,
                        startTime = startTime,
                        endTime = endTime,
                        condition = condition,
                    )
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        is EditorDialog.TagDialog -> {
            TagEditorDialog(
                tag = dialog.tag,
                onSave = { id, name, behavior, scheduledDays, defaultValue ->
                    viewModel.saveTag(id, name, behavior, scheduledDays, defaultValue)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        is EditorDialog.RoutineDialog -> {
            val existing = state.routines.firstOrNull { it.id == dialog.routineId }
            RoutineEditorDialog(
                routineId = dialog.routineId,
                routineName = existing?.name ?: "",
                routineDays = existing?.applicableDays ?: emptyList(),
                onSave = { id, name, days ->
                    viewModel.saveRoutine(id, name, days)
                    onDismiss()
                },
                onDelete = existing?.let { routine ->
                    { openDialog(EditorDialog.ConfirmDeleteRoutine(routine)) }
                },
                onDismiss = onDismiss,
            )
        }
        is EditorDialog.ConfirmDeleteItem -> {
            ConfirmDialog(
                title = stringResource(R.string.editor_confirm_delete_title),
                message = stringResource(R.string.editor_confirm_delete_item, dialog.item.title),
                confirmLabel = stringResource(R.string.editor_action_delete),
                onConfirm = {
                    viewModel.deleteItem(dialog.item)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        is EditorDialog.ConfirmDeleteTag -> {
            ConfirmDialog(
                title = stringResource(R.string.editor_confirm_delete_title),
                message = stringResource(R.string.editor_confirm_delete_tag, dialog.tag.name),
                confirmLabel = stringResource(R.string.editor_action_delete),
                onConfirm = {
                    viewModel.deleteTag(dialog.tag)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        is EditorDialog.ConfirmDeleteRoutine -> {
            ConfirmDialog(
                title = stringResource(R.string.editor_confirm_delete_title),
                message = stringResource(R.string.editor_confirm_delete_routine, dialog.routine.name),
                confirmLabel = stringResource(R.string.editor_action_delete),
                onConfirm = {
                    viewModel.deleteRoutine(dialog.routine.id)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        null -> Unit
    }
}

@Composable
private fun RoutineTabs(
    routines: List<Routine>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onEditRoutine: (String) -> Unit,
    onCreateRoutine: () -> Unit,
) {
    val selectedIndex = routines.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)

    ScrollableTabRow(
        selectedTabIndex = selectedIndex,
        modifier = Modifier.fillMaxWidth(),
    ) {
        routines.forEach { routine ->
            Tab(
                selected = routine.id == selectedId,
                onClick = { onSelect(routine.id) },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(routine.name)
                        IconButton(
                            onClick = { onEditRoutine(routine.id) },
                            modifier = Modifier.size(20.dp),
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.editor_edit),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                },
            )
        }

        Tab(
            selected = false,
            onClick = onCreateRoutine,
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.editor_new_routine_tab))
                }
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
                Text(text = tag.name, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = buildString {
                        append(tag.behavior.name)
                        if (tag.scheduledDays.isNotEmpty()) {
                            append(" · ")
                            append(tag.scheduledDays.joinToString(", ") { it.name.take(3) })
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = stringResource(R.string.editor_edit),
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.editor_delete),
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
    val startPadding = (item.nestingLevel * 24 + 16).dp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = 16.dp, top = 2.dp, bottom = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                            append(item.startTime.format(ITEM_TIME_FORMAT))
                            item.endTime?.let { append(" – ${it.format(ITEM_TIME_FORMAT)}") }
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
                Icon(
                    Icons.Default.ArrowUpward,
                    contentDescription = stringResource(R.string.editor_move_up),
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.ArrowDownward,
                    contentDescription = stringResource(R.string.editor_move_down),
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = stringResource(R.string.editor_edit),
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.editor_delete),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
