package com.daytogether.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(
    events: EventUiState,
    onCreate: (LocalDate) -> Unit,
    onEvent: (Event) -> Unit,
    filterControls: @Composable () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val upcoming = events.filteredEvents.filter {
        !it.input.date.atTime(it.input.time).isBefore(state.now)
    }
    val locale = LocalConfiguration.current.locales[0]
    val date = state.now.toLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))

    ScreenContent(stringResource(R.string.app_name)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.today), style = MaterialTheme.typography.labelLarge)
                Text(date, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
        }
        Button(onClick = { onCreate(state.now.toLocalDate()) }, enabled = !events.loading && !events.loadFailed) {
            Text(stringResource(R.string.event_add))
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
