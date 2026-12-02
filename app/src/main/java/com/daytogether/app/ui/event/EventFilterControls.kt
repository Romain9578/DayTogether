package com.daytogether.app.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.daytogether.app.R
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.presentation.event.EventUiState

@Composable
fun EventFilterControls(
    state: EventUiState,
    onProfileToggle: (Long) -> Unit,
    onAllProfiles: () -> Unit,
    onCategory: (EventCategory?) -> Unit,
    onReset: () -> Unit
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val filters = state.filters
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filters.isActive,
                onClick = { open = true },
                enabled = !state.loading && !state.loadFailed,
                label = { Text(stringResource(R.string.event_filters)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_settings), contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            if (filters.isActive) {
                TextButton(onClick = onReset) { Text(stringResource(R.string.event_filter_reset)) }
            }
        }
        if (filters.isActive) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (filters.profileIds.isNotEmpty()) {
                        val count = filters.profileIds.size
                        Text(pluralStringResource(R.plurals.event_filter_profiles_active, count, count))
                    }
                    filters.category?.let {
                        Text(stringResource(R.string.event_category_value, stringResource(it.label)))
                    }
                }
            }
        }
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.event_filters)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.tab_profiles), style = MaterialTheme.typography.titleSmall)
                    FilterOption(
                        stringResource(R.string.event_filter_all_profiles),
                        filters.profileIds.isEmpty(),
                        onAllProfiles
                    )
                    state.profiles.forEach { profile ->
                        val selected = profile.id in filters.profileIds
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(selected, role = Role.Checkbox) { onProfileToggle(profile.id) },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = selected, onCheckedChange = null)
                            Text(profile.name)
                        }
                    }
                    Text(
                        stringResource(R.string.event_filter_category),
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Column(Modifier.selectableGroup()) {
                        FilterOption(
                            stringResource(R.string.event_filter_all_categories),
                            filters.category == null
                        ) { onCategory(null) }
                        EventCategory.entries.forEach { category ->
                            FilterOption(stringResource(category.label), filters.category == category) {
                                onCategory(category)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                if (filters.isActive) {
                    TextButton(onClick = onReset) { Text(stringResource(R.string.event_filter_reset)) }
                }
            }
        )
    }
}

@Composable
private fun FilterOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label)
    }
}
