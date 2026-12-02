package com.daytogether.app.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daytogether.app.R
import com.daytogether.app.data.model.Profile
import com.daytogether.app.presentation.profile.ProfileDraft
import com.daytogether.app.presentation.profile.ProfileViewModel
import com.daytogether.app.ui.components.InformationCard
import com.daytogether.app.ui.components.ScreenContent

private data class ProfileColor(val argb: Int, @param:StringRes val label: Int)

private val profileColors = listOf(
    ProfileColor(0xFFA8C9F0.toInt(), R.string.profile_color_blue),
    ProfileColor(0xFFCABAF1.toInt(), R.string.profile_color_lavender),
    ProfileColor(0xFFF4BDD2.toInt(), R.string.profile_color_pink),
    ProfileColor(0xFFFFC4AE.toInt(), R.string.profile_color_peach),
    ProfileColor(0xFFF6DC91.toInt(), R.string.profile_color_yellow),
    ProfileColor(0xFFB4DBAB.toInt(), R.string.profile_color_green),
    ProfileColor(0xFFA0DDD1.toInt(), R.string.profile_color_mint),
    ProfileColor(0xFFB8CCDA.toInt(), R.string.profile_color_slate)
)

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ScreenContent(stringResource(R.string.tab_profiles)) {
        Button(
            onClick = { viewModel.openEditor(null, profileColors.first().argb) },
            enabled = !state.loading && !state.loadFailed && !state.busy
        ) {
            Text(stringResource(R.string.profile_add))
        }
        when {
            state.loading -> CircularProgressIndicator()
            state.loadFailed -> InformationCard(
                R.drawable.ic_profiles,
                stringResource(R.string.profile_load_failed),
                stringResource(R.string.profile_try_again_later)
            )
            state.profiles.isEmpty() -> InformationCard(
                R.drawable.ic_profiles,
                stringResource(R.string.no_profiles),
                stringResource(R.string.profiles_description)
            )
            else -> state.profiles.forEach { profile ->
                ProfileCard(
                    profile,
                    onEdit = { viewModel.openEditor(profile, profile.color) },
                    onDelete = { viewModel.requestDeletion(profile) }
                )
            }
        }
    }

    state.draft?.let { draft ->
        ProfileEditor(
            draft = draft,
            busy = state.busy,
            actionFailed = state.actionFailed,
            onNameChange = viewModel::changeName,
            onColorChange = viewModel::changeColor,
            onSave = viewModel::save,
            onDismiss = viewModel::dismissDialog
        )
    }

    state.pendingDeletion?.let { profile ->
        if (state.deletionBlocked) {
            AlertDialog(
                onDismissRequest = viewModel::dismissDialog,
                title = { Text(stringResource(R.string.profile_delete_blocked_title)) },
                text = { Text(stringResource(R.string.profile_delete_blocked, profile.name)) },
                confirmButton = {
                    TextButton(onClick = viewModel::dismissDialog, enabled = !state.busy) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            )
            return@let
        }

        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text(stringResource(R.string.profile_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.profile_delete_message, profile.name))
                    if (state.actionFailed) ActionError()
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeletion, enabled = !state.busy) {
                    Text(stringResource(R.string.profile_delete), color = if (state.busy) Color.Unspecified else MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDialog, enabled = !state.busy) {
                    Text(stringResource(R.string.profile_cancel))
                }
            }
        )
    }
}

@Composable
private fun ProfileCard(profile: Profile, onEdit: () -> Unit, onDelete: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val initials = profile.name.split(Regex("\\s+"))
        .take(2)
        .joinToString("") { word ->
            word.substring(0, word.offsetByCodePoints(0, 1)).uppercase(locale)
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(52.dp).clearAndSetSemantics {},
                    shape = CircleShape,
                    color = Color(profile.color),
                    contentColor = Color(0xFF17243A)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(initials, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Text(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.profile_edit)) }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.profile_delete)) }
            }
        }
    }
}

@Composable
private fun ProfileEditor(
    draft: ProfileDraft,
    busy: Boolean,
    actionFailed: Boolean,
    onNameChange: (String) -> Unit,
    onColorChange: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (draft.id == null) R.string.profile_add else R.string.profile_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.profile_name)) },
                    supportingText = {
                        Text(stringResource(R.string.profile_name_limit, Profile.MAX_NAME_LENGTH))
                    },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )
                Text(stringResource(R.string.profile_color), style = MaterialTheme.typography.titleSmall)
                Column(
                    Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    profileColors.chunked(4).forEach { colors ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            colors.forEach { option ->
                                val selected = option.argb == draft.color
                                val label = stringResource(option.label)
                                Box(
                                    modifier = Modifier.size(48.dp)
                                        .selectable(selected, enabled = !busy, role = Role.RadioButton) {
                                            onColorChange(option.argb)
                                        }
                                        .semantics { contentDescription = label },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        modifier = Modifier.size(34.dp),
                                        shape = CircleShape,
                                        color = Color(option.argb),
                                        border = BorderStroke(
                                            if (selected) 3.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                        )
                                    ) {}
                                }
                            }
                        }
                    }
                }
                if (actionFailed) ActionError()
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = draft.isValid && !busy) {
                Text(stringResource(R.string.profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(stringResource(R.string.profile_cancel))
            }
        }
    )
}

@Composable
private fun ActionError() {
    Text(stringResource(R.string.profile_action_failed), color = MaterialTheme.colorScheme.error)
}
