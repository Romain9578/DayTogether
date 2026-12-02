package com.daytogether.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daytogether.app.R
import com.daytogether.app.data.model.Event
import com.daytogether.app.presentation.event.EventUiState
import com.daytogether.app.ui.event.EventCard
import com.daytogether.app.presentation.home.HomeViewModel
import com.daytogether.app.ui.components.InformationCard
import com.daytogether.app.ui.components.ScreenContent
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(
    events: EventUiState,
    onEvent: (Event) -> Unit,
    filterControls: @Composable () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val upcoming = events.filteredEvents.filter {
        !it.input.date.atTime(it.input.time).isBefore(state.now)
    }
    val today = state.now.toLocalDate()
    val todaysEvents = events.events.count { it.input.date == today }
    val locale = LocalConfiguration.current.locales[0]
    val weekday = today.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, locale)
    val date = today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))

    ScreenContent(stringResource(R.string.app_name), bottomSpace = 72.dp) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_calendar), contentDescription = null)
                Text(stringResource(R.string.today), style = MaterialTheme.typography.labelLarge)
                Text(weekday.replaceFirstChar { it.titlecase(locale) }, style = MaterialTheme.typography.headlineLarge)
                Text(date, style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!events.loading && !events.loadFailed) {
                        SummaryBadge(pluralStringResource(R.plurals.home_events_today, todaysEvents, todaysEvents))
                    }
                    state.remainingTasks?.let { count ->
                        SummaryBadge(pluralStringResource(R.plurals.checklist_remaining, count, count))
                    }
                }
            }
        }
        filterControls()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.upcoming_events),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
            when {
                events.loading -> Text(stringResource(R.string.event_loading))
                events.loadFailed -> Text(stringResource(R.string.event_load_failed))
                upcoming.isEmpty() -> InformationCard(
                    R.drawable.ic_calendar,
                    stringResource(R.string.no_events),
                    stringResource(
                        if (events.filters.isActive) R.string.event_no_filtered_upcoming
                        else R.string.no_upcoming_events
                    )
                )
                else -> upcoming.forEach { event -> EventCard(event) { onEvent(event) } }
            }
        }
    }
}

@Composable
private fun SummaryBadge(label: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Text(label, Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelLarge)
    }
}
