package com.routine.daily.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.routine.daily.R
import com.routine.daily.data.model.RoutineItem
import com.routine.daily.data.model.Tag
import com.routine.daily.data.model.TagBehavior
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditorDialog(
    item: RoutineItem?,
    routineId: String,
    availableParentIds: List<Triple<String, String, Int>>,
    tags: List<Tag>,
    onSave: (
        id: String?,
        parentId: String?,
        title: String,
        description: String?,
        startTime: LocalTime?,
        endTime: LocalTime?,
        condition: String?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(item?.title ?: "") }
    var description by remember { mutableStateOf(item?.description ?: "") }
    var startTimeText by remember {
        mutableStateOf(item?.startTime?.format(TIME_FORMAT) ?: "")
    }
    var endTimeText by remember {
        mutableStateOf(item?.endTime?.format(TIME_FORMAT) ?: "")
    }
    var condition by remember { mutableStateOf(item?.condition ?: "") }
    var selectedParentId by remember { mutableStateOf(item?.parentId) }
    var parentExpanded by remember { mutableStateOf(false) }

    val startInvalid = startTimeText.isNotBlank() && parseTime(startTimeText) == null
    val endInvalid = endTimeText.isNotBlank() && parseTime(endTimeText) == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (item != null) stringResource(R.string.dialog_edit_item)
                else stringResource(R.string.dialog_new_item),
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.dialog_field_title)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.dialog_field_description)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = startTimeText,
                        onValueChange = { startTimeText = it },
                        label = { Text(stringResource(R.string.dialog_field_start)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        isError = startInvalid,
                    )
                    OutlinedTextField(
                        value = endTimeText,
                        onValueChange = { endTimeText = it },
                        label = { Text(stringResource(R.string.dialog_field_end)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        isError = endInvalid,
                    )
                }

                if (availableParentIds.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = parentExpanded,
                        onExpandedChange = { parentExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = availableParentIds
                                .firstOrNull { it.first == selectedParentId }?.second
                                ?: stringResource(R.string.dialog_parent_none),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.dialog_field_parent)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = parentExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = parentExpanded,
                            onDismissRequest = { parentExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.dialog_parent_none)) },
                                onClick = {
                                    selectedParentId = null
                                    parentExpanded = false
                                },
                            )
                            availableParentIds.forEach { (id, label, depth) ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${"  ".repeat(depth)}$label")
                                    },
                                    onClick = {
                                        selectedParentId = id
                                        parentExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = condition,
                    onValueChange = { condition = it },
                    label = { Text(stringResource(R.string.dialog_field_condition)) },
                    placeholder = { Text(stringResource(R.string.dialog_condition_placeholder)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    supportingText = {
                        if (tags.isNotEmpty()) {
                            Text(
                                text = stringResource(
                                    R.string.dialog_condition_help_format,
                                    tags.joinToString(", ") { it.id },
                                ),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        item?.id,
                        selectedParentId,
                        title.trim(),
                        description.trim().takeIf { it.isNotEmpty() },
                        parseTime(startTimeText),
                        parseTime(endTimeText),
                        condition.trim().takeIf { it.isNotEmpty() },
                    )
                },
                enabled = title.isNotBlank() && !startInvalid && !endInvalid,
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TagEditorDialog(
    tag: Tag?,
    onSave: (
        id: String?,
        name: String,
        behavior: TagBehavior,
        scheduledDays: List<DayOfWeek>,
        defaultValue: Boolean,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(tag?.name ?: "") }
    var behavior by remember { mutableStateOf(tag?.behavior ?: TagBehavior.MANUAL) }
    var defaultValue by remember { mutableStateOf(tag?.currentValue ?: false) }
    val scheduledDays = remember {
        mutableStateListOf<DayOfWeek>().apply {
            tag?.scheduledDays?.let { addAll(it) }
        }
    }
    var behaviorExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (tag != null) stringResource(R.string.dialog_edit_tag)
                else stringResource(R.string.dialog_new_tag),
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.dialog_field_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                ExposedDropdownMenuBox(
                    expanded = behaviorExpanded,
                    onExpandedChange = { behaviorExpanded = it },
                ) {
                    OutlinedTextField(
                        value = stringResource(behavior.labelRes()),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.dialog_field_behavior)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = behaviorExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = behaviorExpanded,
                        onDismissRequest = { behaviorExpanded = false },
                    ) {
                        TagBehavior.entries.forEach { b ->
                            DropdownMenuItem(
                                text = { Text(stringResource(b.labelRes())) },
                                onClick = {
                                    behavior = b
                                    behaviorExpanded = false
                                },
                            )
                        }
                    }
                }

                if (behavior == TagBehavior.SCHEDULED) {
                    Text(
                        text = stringResource(R.string.dialog_active_on),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DayOfWeek.entries.forEach { day ->
                            DayCheckbox(
                                day = day,
                                checked = day in scheduledDays,
                                onCheckedChange = { checked ->
                                    if (checked) scheduledDays.add(day)
                                    else scheduledDays.remove(day)
                                },
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = defaultValue,
                            onCheckedChange = { defaultValue = it },
                        )
                        Text(stringResource(R.string.dialog_default_value))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        tag?.id,
                        name.trim(),
                        behavior,
                        scheduledDays.toList(),
                        defaultValue,
                    )
                },
                enabled = name.isNotBlank() &&
                    (behavior != TagBehavior.SCHEDULED || scheduledDays.isNotEmpty()),
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorDialog(
    routineId: String?,
    routineName: String,
    routineDays: List<DayOfWeek>,
    onSave: (id: String?, name: String, days: List<DayOfWeek>) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(routineName) }
    val selectedDays = remember {
        mutableStateListOf<DayOfWeek>().apply { addAll(routineDays) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (routineId != null) stringResource(R.string.dialog_edit_routine)
                else stringResource(R.string.dialog_new_routine),
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.dialog_routine_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                Text(stringResource(R.string.dialog_routine_days))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        DayCheckbox(
                            day = day,
                            checked = day in selectedDays,
                            onCheckedChange = { checked ->
                                if (checked) selectedDays.add(day)
                                else selectedDays.remove(day)
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(routineId, name.trim(), selectedDays.toList()) },
                enabled = name.isNotBlank() && selectedDays.isNotEmpty(),
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(stringResource(R.string.dialog_delete_routine))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.editor_action_cancel))
            }
        },
    )
}

@Composable
private fun DayCheckbox(
    day: DayOfWeek,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
    }
}

private fun parseTime(text: String): LocalTime? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    return runCatching { LocalTime.parse(trimmed, TIME_FORMAT) }.getOrNull()
}

private fun TagBehavior.labelRes(): Int = when (this) {
    TagBehavior.MANUAL -> R.string.behavior_manual
    TagBehavior.ALTERNATE -> R.string.behavior_alternate
    TagBehavior.SCHEDULED -> R.string.behavior_scheduled
}
