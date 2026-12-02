package com.daytogether.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.daytogether.app.R

@Composable
fun EntryActions(label: String, onEdit: () -> Unit, onDelete: () -> Unit, enabled: Boolean = true) {
    Row {
        IconButton(onClick = onEdit, enabled = enabled) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.action_edit_item, label))
        }
        IconButton(onClick = onDelete, enabled = enabled) {
            Icon(
                painterResource(R.drawable.ic_delete),
                stringResource(R.string.action_delete_item, label),
                tint = if (enabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }
    }
}
