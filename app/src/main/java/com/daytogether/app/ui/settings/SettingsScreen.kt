package com.daytogether.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.res.stringResource
import com.daytogether.app.R
import com.daytogether.app.presentation.settings.HolidaySettingsViewModel
import com.daytogether.app.ui.components.InformationCard
import com.daytogether.app.ui.components.ScreenContent

@Composable
fun SettingsScreen(holidaySettings: HolidaySettingsViewModel = viewModel()) {
    val showHolidays by holidaySettings.showHolidays.collectAsStateWithLifecycle()
    ScreenContent(stringResource(R.string.tab_settings)) {
        Text(stringResource(R.string.tab_calendar), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth()
                    .toggleable(showHolidays, role = Role.Switch, onValueChange = holidaySettings::setShowHolidays)
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.holiday_show), modifier = Modifier.weight(1f))
                Switch(checked = showHolidays, onCheckedChange = null)
            }
        }
        NotificationsSettings()
        Text(stringResource(R.string.settings_about), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        InformationCard(
            R.drawable.ic_home,
            stringResource(R.string.app_name),
            stringResource(R.string.about_description)
        )
    }
}
