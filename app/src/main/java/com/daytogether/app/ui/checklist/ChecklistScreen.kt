package com.daytogether.app.ui.checklist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daytogether.app.R
import com.daytogether.app.data.model.Checklist
import com.daytogether.app.data.model.ChecklistItem
import com.daytogether.app.data.model.Event
import com.daytogether.app.presentation.checklist.ChecklistDialog
import com.daytogether.app.presentation.checklist.ChecklistViewModel
import com.daytogether.app.ui.components.EntryActions
import com.daytogether.app.ui.components.InformationCard
import com.daytogether.app.ui.components.ScreenContent

@Composable
fun ChecklistScreen(events: List<Event>, viewModel: ChecklistViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selected = state.selected
    val enabled = !state.busy
    val eventsById = events.associateBy { it.id }
    val family = stringResource(R.string.checklist_family)
    BackHandler(enabled = selected != null && state.dialog == null) { viewModel.select(null) }

    ScreenContent(selected?.title ?: stringResource(R.string.tab_checklists)) {
        when {
            state.loading -> CircularProgressIndicator()
            state.loadFailed -> Text(stringResource(R.string.checklist_load_failed))
            selected == null -> {
                Button(onClick = { viewModel.showDialog(ChecklistDialog.EditList(null, "", null)) }, enabled = enabled) {
                    AddLabel(R.string.checklist_add)
                }
                if (state.lists.isEmpty()) {
                    InformationCard(
                        R.drawable.ic_checklists,
                        stringResource(R.string.checklist_empty),
                        stringResource(R.string.checklist_empty_description)
                    )
                }
                state.lists.forEach { checklist ->
                    val owner = state.profiles.firstOrNull { it.id == checklist.profileId }?.name ?: family
                    Card(
                        onClick = { viewModel.select(checklist.id) },
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(checklist.title, style = MaterialTheme.typography.titleMedium)
                            ChecklistProgress(checklist, owner)
                            ChecklistEventLabel(eventsById[checklist.eventId])
                        }
                    }
                }
            }
            else -> {
                TextButton(onClick = { viewModel.select(null) }, enabled = enabled) {
                    Text(stringResource(R.string.checklist_back))
                }
                val owner = state.profiles.firstOrNull { it.id == selected.profileId }?.name ?: family
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChecklistProgress(selected, owner)
                    ChecklistEventLabel(eventsById[selected.eventId])
                    Row {
                        TextButton(
                            onClick = {
                                viewModel.showDialog(ChecklistDialog.EditList(selected.id, selected.title, selected.profileId, selected.eventId))
                            },
                            enabled = enabled
                        ) { Text(stringResource(R.string.checklist_edit)) }
                        TextButton(
                            onClick = { viewModel.showDialog(ChecklistDialog.DeleteList(selected.id, selected.title)) },
                            enabled = enabled
                        ) { Text(stringResource(R.string.profile_delete)) }
                    }
                }
                Button(
                    onClick = { viewModel.showDialog(ChecklistDialog.EditItem(selected.id, null, "")) },
                    enabled = enabled
                ) { AddLabel(R.string.checklist_item_add) }
                if (selected.items.isEmpty()) Text(stringResource(R.string.checklist_no_items))
                if (state.actionFailed && state.dialog == null) {
                    Text(stringResource(R.string.profile_action_failed), color = MaterialTheme.colorScheme.error)
                }
                selected.items.forEach { item ->
                    ChecklistItemCard(
                        item = item,
                        enabled = enabled,
                        onToggle = { viewModel.toggleItem(item) },
                        onEdit = { viewModel.showDialog(ChecklistDialog.EditItem(selected.id, item.id, item.text)) },
                        onDelete = { viewModel.deleteItem(item) }
                    )
                }
            }
        }
    }

    state.dialog?.let { ChecklistEditorDialog(it, state, events, viewModel) }
}

@Composable
private fun ChecklistEventLabel(event: Event?) {
    if (event != null) {
        Text(
            stringResource(R.string.checklist_event_value, event.input.title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun ChecklistProgress(checklist: Checklist, owner: String? = null) {
    val completed = checklist.completedCount
    val remaining = checklist.remainingCount
    val locale = LocalConfiguration.current.locales[0]
    val percent = java.text.NumberFormat.getPercentInstance(locale).format(checklist.progress.toDouble())
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (owner != null) Text(owner, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(percent, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    LinearProgressIndicator(
        progress = { checklist.progress },
        modifier = Modifier.fillMaxWidth().height(8.dp),
        trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
    Text(
        stringResource(
            R.string.checklist_progress,
            pluralStringResource(R.plurals.checklist_completed, completed, completed),
            pluralStringResource(R.plurals.checklist_remaining, remaining, remaining)
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ChecklistItemCard(
    item: ChecklistItem,
    enabled: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .toggleable(value = item.completed, enabled = enabled, role = Role.Checkbox) { onToggle() },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = item.completed, onCheckedChange = null, enabled = enabled)
                Text(
                    item.text,
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                )
            }
            EntryActions(item.text, onEdit, onDelete, enabled)
        }
    }
}

@Composable
private fun AddLabel(label: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(label))
    }
}
