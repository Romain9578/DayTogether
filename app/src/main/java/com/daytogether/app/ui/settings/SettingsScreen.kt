package com.daytogether.app.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.daytogether.app.R
import com.daytogether.app.ui.components.InformationCard
import com.daytogether.app.ui.components.ScreenContent

@Composable
fun SettingsScreen() {
    ScreenContent(stringResource(R.string.tab_settings)) {
        InformationCard(
            R.drawable.ic_home,
            stringResource(R.string.app_name),
            stringResource(R.string.about_description)
        )
        NotificationsSettings()
    }
}
