package com.daytogether.app.ui.checklist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.daytogether.app.R
import com.daytogether.app.data.model.Event
import com.daytogether.app.ui.components.FormColumn
import com.daytogether.app.presentation.checklist.ChecklistDialog
import com.daytogether.app.presentation.checklist.ChecklistUiState
import com.daytogether.app.presentation.checklist.ChecklistViewModel
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ChecklistEditorDialog(
    dialog: ChecklistDialog,
    state: ChecklistUiState,
    events: List<Event>,
    viewModel: ChecklistViewModel
) {
    val enabled = !state.busy
    val title = when (dialog) {
        is ChecklistDialog.EditList -> if (dialog.id == null) R.string.checklist_add else R.string.checklist_edit
        is ChecklistDialog.EditItem -> if (dialog.id == null) R.string.checklist_item_add else R.string.checklist_item_edit
        is ChecklistDialog.DeleteList -> R.string.checklist_delete_title
    }
    val valid = when (dialog) {
        is ChecklistDialog.EditList -> dialog.title.isNotBlank() &&
            (dialog.profileId == null || state.profiles.any { it.id == dialog.profileId }) &&
            (dialog.eventId == null || events.any { it.id == dialog.eventId })
        is ChecklistDialog.EditItem -> dialog.text.isNotBlank()
        is ChecklistDialog.DeleteList -> true
    }

    AlertDialog(
        onDismissRequest = { viewModel.showDialog(null) },
        title = { Text(stringResource(title)) },
        text = {
            FormColumn {
                when (dialog) {
                    is ChecklistDialog.EditList -> {
                        OutlinedTextField(
                            value = dialog.title,
                            onValueChange = { viewModel.showDialog(dialog.copy(title = it)) },
                            label = { Text(stringResource(R.string.checklist_title)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = enabled
                        )
                        var open by remember { mutableStateOf(false) }
                        val family = stringResource(R.string.checklist_family)
                        val owner = state.profiles.firstOrNull { it.id == dialog.profileId }?.name
                        Box {
                            OutlinedButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.event_profile_value, owner ?: family))
                            }
                            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                                DropdownMenuItem(text = { Text(family) }, onClick = {
                                    viewModel.showDialog(dialog.copy(profileId = null))
                                    open = false
                                })
                                state.profiles.forEach { profile ->
                                    DropdownMenuItem(text = { Text(profile.name) }, onClick = {
                                        viewModel.showDialog(dialog.copy(profileId = profile.id))
                                        open = false
                                    })
                                }
                            }
                        }
                        ChecklistEventPicker(events, dialog.eventId, enabled) { id ->
                            viewModel.showDialog(dialog.copy(eventId = id))
                        }
                    }
                    is ChecklistDialog.EditItem -> OutlinedTextField(
                        value = dialog.text,
                        onValueChange = { viewModel.showDialog(dialog.copy(text = it)) },
                        label = { Text(stringResource(R.string.checklist_item_text)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled
                    )
                    is ChecklistDialog.DeleteList -> Text(stringResource(R.string.checklist_delete_message, dialog.title))
                }
                if (state.actionFailed) {
                    Text(stringResource(R.string.profile_action_failed), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (dialog is ChecklistDialog.DeleteList) {
                TextButton(onClick = viewModel::confirmDialog, enabled = enabled) {
                    Text(stringResource(R.string.profile_delete), color = MaterialTheme.colorScheme.error)
                }
            } else {
                Button(onClick = viewModel::confirmDialog, enabled = enabled && valid) {
                    Text(stringResource(R.string.profile_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.showDialog(null) }, enabled = enabled) {
                Text(stringResource(R.string.profile_cancel))
            }
        }
    )
}

@Composable
private fun ChecklistEventPicker(
    events: List<Event>,
    selectedId: Long?,
    enabled: Boolean,
    onSelect: (Long?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val none = stringResource(R.string.checklist_event_none)
    val selected = events.firstOrNull { it.id == selectedId }
    val label = when {
        selectedId == null -> none
        selected == null -> stringResource(R.string.checklist_event_unavailable)
        else -> selected.input.title
    }
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(locale)

    Box {
        OutlinedButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.checklist_event_value, label))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(none) }, onClick = {
                onSelect(null)
                open = false
            })
            events.forEach { event ->
                val date = event.input.date.atTime(event.input.time).format(dateFormatter)
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.checklist_event_option, event.input.title, date, event.profile.name)) },
                    onClick = {
                        onSelect(event.id)
                        open = false
                    }
                )
            }
        }
    }
}
