package com.daytogether.app.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daytogether.app.R
import com.daytogether.app.data.model.Checklist
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.EventReminder
import com.daytogether.app.presentation.event.EventUiState
import com.daytogether.app.presentation.event.EventViewModel
import com.daytogether.app.ui.components.FormColumn
import com.daytogether.app.ui.checklist.ChecklistProgress
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun EventDialogs(
    state: EventUiState,
    viewModel: EventViewModel,
    linkedChecklists: List<Checklist>,
    checklistsEnabled: Boolean,
    onChecklist: (Long) -> Unit,
    onProfiles: () -> Unit
) {
    val selected = state.events.firstOrNull { it.id == state.selectedId }
    val editor = state.editor
    when {
        state.reminderFailureId != null -> AlertDialog(
            onDismissRequest = viewModel::dismissReminderWarning,
            title = { Text(stringResource(R.string.reminder_schedule_failed_title)) },
            text = { Text(stringResource(R.string.reminder_schedule_failed_message)) },
            confirmButton = {
                Button(onClick = viewModel::retryReminder, enabled = !state.busy) {
                    Text(stringResource(R.string.reminder_schedule_retry))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissReminderWarning, enabled = !state.busy) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
        state.needsProfile -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(stringResource(R.string.no_profiles)) },
            text = { Text(stringResource(R.string.event_profile_required)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismiss()
                    onProfiles()
                }) {
                    Text(stringResource(R.string.tab_profiles))
                }
            },
            dismissButton = { CancelButton(!state.busy, viewModel::dismiss) }
        )
        editor != null -> EventEditorDialog(state, editor.input, viewModel)
        selected != null && state.confirmingDelete -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(stringResource(R.string.event_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.event_delete_message, selected.input.title))
                    if (state.actionFailed) EventActionError()
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeletion, enabled = !state.busy) {
                    Text(stringResource(R.string.profile_delete))
                }
            },
            dismissButton = { CancelButton(!state.busy, viewModel::dismiss) }
        )
        selected != null -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(selected.input.title) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EventMetadata(selected)
                    Text(stringResource(R.string.reminder_value, stringResource(selected.input.reminder.label)))
                    if (selected.input.description.isNotBlank()) Text(selected.input.description)
                    if (linkedChecklists.isNotEmpty()) {
                        Text(stringResource(R.string.event_checklists), style = MaterialTheme.typography.titleMedium)
                        linkedChecklists.forEach { checklist ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { onChecklist(checklist.id) },
                                    enabled = checklistsEnabled,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(checklist.title) }
                                ChecklistProgress(checklist)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.edit(selected) }) { Text(stringResource(R.string.profile_edit)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::requestDeletion) { Text(stringResource(R.string.profile_delete)) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventEditorDialog(state: EventUiState, input: EventInput, viewModel: EventViewModel) {
    var picker by rememberSaveable { mutableStateOf("") }
    val locale = LocalConfiguration.current.locales[0]
    val enabled = !state.busy
    val hasProfile = state.profiles.any { it.id == input.profileId }

    when (picker) {
        "date" -> {
            val dateState = rememberDatePickerState(
                initialSelectedDate = input.date,
                yearRange = minOf(1900, input.date.year)..maxOf(2100, input.date.year)
            )
            DatePickerDialog(
                onDismissRequest = { picker = "" },
                confirmButton = {
                    TextButton(
                        enabled = dateState.selectedDateMillis != null,
                        onClick = {
                            dateState.getSelectedDate()?.let { viewModel.changeInput(input.copy(date = it)) }
                            picker = ""
                        }
                    ) { Text(stringResource(R.string.event_choose)) }
                },
                dismissButton = { CancelButton(true) { picker = "" } }
            ) { DatePicker(dateState) }
        }
        "time" -> {
            val time = rememberTimePickerState(
                initialHour = input.time.hour,
                initialMinute = input.time.minute,
                is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
            )
            AlertDialog(
                onDismissRequest = { picker = "" },
                title = { Text(stringResource(R.string.event_time)) },
                text = { TimePicker(time, modifier = Modifier.verticalScroll(rememberScrollState())) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.changeInput(input.copy(time = LocalTime.of(time.hour, time.minute)))
                            picker = ""
                        }
                    ) { Text(stringResource(R.string.event_choose)) }
                },
                dismissButton = { CancelButton(true) { picker = "" } }
            )
        }
        else -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = {
                Text(stringResource(if (state.editor?.id == null) R.string.event_add else R.string.event_edit))
            },
            text = {
                FormColumn {
                    OutlinedTextField(
                        input.title, { viewModel.changeInput(input.copy(title = it)) },
                        modifier = Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                        label = { Text(stringResource(R.string.event_title)) }
                    )
                    OutlinedTextField(
                        input.description, { viewModel.changeInput(input.copy(description = it)) },
                        modifier = Modifier.fillMaxWidth(), enabled = enabled, minLines = 2,
                        label = { Text(stringResource(R.string.event_description)) }
                    )
                    val date = input.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
                    OutlinedButton(onClick = { picker = "date" }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.event_date_value, date))
                    }
                    val time = input.time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
                    OutlinedButton(onClick = { picker = "time" }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.event_time_value, time))
                    }
                    val profileName = state.profiles.firstOrNull { it.id == input.profileId }?.name
                        ?: stringResource(R.string.event_choose_profile)
                    EventMenu(
                        stringResource(R.string.event_profile_value, profileName),
                        enabled && state.profiles.isNotEmpty(),
                        state.profiles, { it.name }
                    ) { viewModel.changeInput(input.copy(profileId = it.id)) }
                    EventMenu(
                        stringResource(R.string.event_category_value, stringResource(input.category.label)),
                        enabled, EventCategory.entries, { stringResource(it.label) }
                    ) { viewModel.changeInput(input.copy(category = it)) }
                    EventMenu(
                        stringResource(R.string.reminder_value, stringResource(input.reminder.label)),
                        enabled, EventReminder.entries, { stringResource(it.label) }
                    ) { viewModel.changeInput(input.copy(reminder = it)) }
                    if (state.actionFailed) EventActionError()
                }
            },
            confirmButton = {
                Button(onClick = viewModel::save, enabled = enabled && input.isValid && hasProfile) {
                    Text(stringResource(R.string.profile_save))
                }
            },
            dismissButton = { CancelButton(enabled, viewModel::dismiss) }
        )
    }
}

@Composable
private fun <T> EventMenu(
    title: String,
    enabled: Boolean,
    items: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text(title)
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(text = { Text(label(item)) }, onClick = {
                    onSelect(item)
                    expanded = false
                })
            }
        }
    }
}

@Composable
private fun CancelButton(enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) { Text(stringResource(R.string.profile_cancel)) }
}

@Composable
private fun EventActionError() {
    Text(stringResource(R.string.profile_action_failed), color = MaterialTheme.colorScheme.error)
}
