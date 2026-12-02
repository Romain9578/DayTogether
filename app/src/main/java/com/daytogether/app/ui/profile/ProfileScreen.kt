package com.daytogether.app.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.daytogether.app.R
import com.daytogether.app.ui.components.InformationCard
import com.daytogether.app.ui.components.ScreenContent

@Composable
fun ProfileScreen() {
    ScreenContent(stringResource(R.string.tab_profiles)) {
        InformationCard(
            R.drawable.ic_profiles,
            stringResource(R.string.no_profiles),
            stringResource(R.string.profiles_description)
        )
    }
}
