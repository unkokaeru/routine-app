package com.routine.daily.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.unit.dp
import com.routine.daily.data.model.RoutineItem
import com.routine.daily.data.model.Tag
import com.routine.daily.data.model.TagBehavior
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditorDialog(
    item: RoutineItem?,
    routineId: String,
    availableParentIds: List<Pair<String, String>>,
    tags: List<Tag>,
    onSave: (
        id: String?,
        parentId: String?,
        title: String,
        description: String?,
        startTime: LocalTime?,
        endTime: LocalTime?,
        condition: String?,
        nestingLevel: Int,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    var title by remember { mutableStateOf(item?.title ?: "") }
    var description by remember { mutableStateOf(item?.description ?: "") }
    var startTimeText by remember {
        mutableStateOf(item?.startTime?.format(timeFormatter) ?: "")
    }
    var endTimeText by remember {
        mutableStateOf(item?.endTime?.format(timeFormatter) ?: "")
    }
    var condition by remember { mutableStateOf(item?.condition ?: "") }
    var selectedParentId by remember { mutableStateOf(item?.parentId) }
    var parentExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item != null) "Edit Item" else "New Item") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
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
                        label = { Text("Start (HH:mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = endTimeText,
                        onValueChange = { endTimeText = it },
                        label = { Text("End (HH:mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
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
                                ?: "None (top level)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Parent") },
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
                                text = { Text("None (top level)") },
                                onClick = {
                                    selectedParentId = null
                                    parentExpanded = false
                                },
                            )
                            availableParentIds.forEach { (id, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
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
                    label = { Text("Condition (optional)") },
                    placeholder = { Text("e.g. shampoo_day or !cooking_day") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    supportingText = {
                        if (tags.isNotEmpty()) {
                            Text("Tags: ${tags.joinToString(", ") { it.id }}")
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val startTime = startTimeText.takeIf { it.isNotBlank() }?.let {
                        runCatching { LocalTime.parse(it, timeFormatter) }.getOrNull()
                    }
                    val endTime = endTimeText.takeIf { it.isNotBlank() }?.let {
                        runCatching { LocalTime.parse(it, timeFormatter) }.getOrNull()
                    }
                    val nestingLevel = if (selectedParentId != null) {
                        (item?.nestingLevel ?: 0).coerceAtLeast(1)
                    } else {
                        0
                    }
                    onSave(
                        item?.id,
                        selectedParentId,
                        title.trim(),
                        description.trim().takeIf { it.isNotEmpty() },
                        startTime,
                        endTime,
                        condition.trim().takeIf { it.isNotEmpty() },
                        nestingLevel,
                    )
                },
                enabled = title.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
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
        title = { Text(if (tag != null) "Edit Tag" else "New Tag") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                ExposedDropdownMenuBox(
                    expanded = behaviorExpanded,
                    onExpandedChange = { behaviorExpanded = it },
                ) {
                    OutlinedTextField(
                        value = behavior.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Behavior") },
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
                                text = {
                                    Text(
                                        when (b) {
                                            TagBehavior.MANUAL -> "Manual – toggle yourself"
                                            TagBehavior.ALTERNATE -> "Alternate – flips each day"
                                            TagBehavior.SCHEDULED -> "Scheduled – specific days"
                                        },
                                    )
                                },
                                onClick = {
                                    behavior = b
                                    behaviorExpanded = false
                                },
                            )
                        }
                    }
                }

                if (behavior == TagBehavior.SCHEDULED) {
                    Text("Active on:", modifier = Modifier.padding(top = 4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DayOfWeek.entries.forEach { day ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = day in scheduledDays,
                                    onCheckedChange = { checked ->
                                        if (checked) scheduledDays.add(day)
                                        else scheduledDays.remove(day)
                                    },
                                )
                                Text(
                                    text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                )
                            }
                        }
                    }
                }

                if (behavior != TagBehavior.SCHEDULED) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = defaultValue,
                            onCheckedChange = { defaultValue = it },
                        )
                        Text("Default value: ON")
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
                enabled = name.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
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
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(routineName) }
    val selectedDays = remember {
        mutableStateListOf<DayOfWeek>().apply { addAll(routineDays) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (routineId != null) "Edit Routine" else "New Routine") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Routine name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                Text("Applicable days:")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DayOfWeek.entries.forEach { day ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = day in selectedDays,
                                onCheckedChange = { checked ->
                                    if (checked) selectedDays.add(day)
                                    else selectedDays.remove(day)
                                },
                            )
                            Text(
                                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(routineId, name.trim(), selectedDays.toList()) },
                enabled = name.isNotBlank() && selectedDays.isNotEmpty(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
