package com.daytogether.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.daytogether.app.R
import com.daytogether.app.presentation.event.EventViewModel
import com.daytogether.app.presentation.checklist.ChecklistViewModel
import com.daytogether.app.ui.event.EventDialogs
import com.daytogether.app.ui.event.EventFilterControls
import com.daytogether.app.ui.calendar.CalendarScreen
import com.daytogether.app.ui.checklist.ChecklistScreen
import com.daytogether.app.ui.home.HomeScreen
import com.daytogether.app.ui.profile.ProfileScreen
import com.daytogether.app.ui.settings.SettingsScreen

import java.time.LocalDate
import kotlinx.coroutines.flow.StateFlow

private enum class Tab(
    val route: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int
) {
    Home("home", R.string.tab_home, R.drawable.ic_home),
    Calendar("calendar", R.string.tab_calendar, R.drawable.ic_calendar),
    Profiles("profiles", R.string.tab_profiles, R.drawable.ic_profiles),
    Checklists("checklists", R.string.tab_checklists, R.drawable.ic_checklists),
    Settings("settings", R.string.tab_settings, R.drawable.ic_settings)
}

@Composable
fun DayTogetherApp(reminderEvent: StateFlow<Long?>, onReminderOpened: (Long) -> Unit) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val eventViewModel: EventViewModel = viewModel()
    val events by eventViewModel.uiState.collectAsStateWithLifecycle()
    val checklistViewModel: ChecklistViewModel = viewModel()
    val checklists by checklistViewModel.uiState.collectAsStateWithLifecycle()
    val reminderId by reminderEvent.collectAsStateWithLifecycle()
    LaunchedEffect(reminderId, events.busy) {
        if (events.busy) return@LaunchedEffect
        reminderId?.let { id ->
            eventViewModel.openReminderEvent(id)
            onReminderOpened(id)
        }
    }
    val filters: @Composable () -> Unit = {
        EventFilterControls(
            state = events,
            onProfileToggle = eventViewModel::toggleFilterProfile,
            onAllProfiles = eventViewModel::showAllProfiles,
            onCategory = eventViewModel::filterByCategory,
            onReset = eventViewModel::resetFilters
        )
    }

    fun openTab(tab: Tab) {
        if (entry?.destination?.route != tab.route) {
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useRail = maxWidth > maxHeight && maxWidth >= 560.dp
        val route = entry?.destination?.route
        Scaffold(
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        Tab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = route == tab.route,
                                onClick = { openTab(tab) },
                                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                                label = { Text(stringResource(tab.label), maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (route == Tab.Home.route && !events.loading && !events.loadFailed) {
                    ExtendedFloatingActionButton(
                        onClick = { eventViewModel.create(LocalDate.now()) },
                        icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                        text = { Text(stringResource(R.string.event_add)) }
                    )
                }
            }
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            Tab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = route == tab.route,
                                    onClick = { openTab(tab) },
                                    icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                                    label = { Text(stringResource(tab.label), maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
                NavHost(navController, startDestination = Tab.Home.route, modifier = Modifier.weight(1f)) {
                    composable(Tab.Home.route) { HomeScreen(events, eventViewModel::showDetails, filters) }
                    composable(Tab.Calendar.route) { CalendarScreen(events, eventViewModel::create, eventViewModel::showDetails, filters) }
                    composable(Tab.Profiles.route) { ProfileScreen() }
                    composable(Tab.Checklists.route) { ChecklistScreen(events.events, checklistViewModel) }
                    composable(Tab.Settings.route) { SettingsScreen() }
                }
            }
        }
    }
    EventDialogs(
        state = events,
        viewModel = eventViewModel,
        linkedChecklists = events.selectedId?.let { id -> checklists.lists.filter { it.eventId == id } }.orEmpty(),
        checklistsEnabled = !checklists.busy,
        onChecklist = { id ->
            checklistViewModel.select(id)
            eventViewModel.dismiss()
            openTab(Tab.Checklists)
        },
        onProfiles = { openTab(Tab.Profiles) }
    )
}
