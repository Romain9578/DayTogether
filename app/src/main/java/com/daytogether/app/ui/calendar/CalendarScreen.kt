package com.daytogether.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daytogether.app.R
import com.daytogether.app.data.model.Event
import com.daytogether.app.presentation.event.EventUiState
import com.daytogether.app.ui.event.EventCard
import com.daytogether.app.presentation.calendar.CalendarViewModel
import com.daytogether.app.ui.components.InformationCard
import com.daytogether.app.ui.components.ScreenContent
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun CalendarScreen(
    events: EventUiState,
    onCreate: (LocalDate) -> Unit,
    onEvent: (Event) -> Unit,
    filterControls: @Composable () -> Unit,
    viewModel: CalendarViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val monthEvents = events.filteredEvents.filter { YearMonth.from(it.input.date) == state.month }
        .groupBy { it.input.date }
    val dayEvents = monthEvents[state.selectedDay].orEmpty()
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)

    ScreenContent(stringResource(R.string.tab_calendar)) {
        filterControls()
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.changeMonth(-1) }) {
                        Icon(painterResource(R.drawable.ic_previous), stringResource(R.string.previous_month))
                    }
                    Text(
                        state.month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    IconButton(onClick = { viewModel.changeMonth(1) }) {
                        Icon(painterResource(R.drawable.ic_next), stringResource(R.string.next_month))
                    }
                }
                MonthGrid(state.month, state.selectedDay, monthEvents, locale, dateFormatter, viewModel::selectDay)
            }
        }
        Button(onClick = { onCreate(state.selectedDay) }, enabled = !events.loading && !events.loadFailed) {
            Text(stringResource(R.string.event_add))
        }
        when {
            events.loading -> Text(stringResource(R.string.event_loading))
            events.loadFailed -> Text(stringResource(R.string.event_load_failed))
            dayEvents.isEmpty() -> InformationCard(
                R.drawable.ic_calendar,
                state.selectedDay.format(dateFormatter),
                stringResource(
                    if (events.filters.isActive) R.string.event_no_filtered_day
                    else R.string.no_day_events
                )
            )
            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    state.selectedDay.format(dateFormatter),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }
                )
                dayEvents.forEach { event -> EventCard(event) { onEvent(event) } }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selectedDay: LocalDate,
    monthEvents: Map<LocalDate, List<Event>>,
    locale: Locale,
    dateFormatter: DateTimeFormatter,
    onSelectDay: (LocalDate) -> Unit
) {
    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
    val offset = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val weekCount = (offset + month.lengthOfMonth() + 6) / 7
    val today = LocalDate.now()

    Row {
        repeat(7) { index ->
            val weekday = firstDayOfWeek.plus(index.toLong())
            Text(
                weekday.getDisplayName(TextStyle.SHORT, locale),
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
    Column(Modifier.selectableGroup()) {
        repeat(weekCount) { week ->
            Row {
                repeat(7) { weekday ->
                    val day = week * 7 + weekday - offset + 1
                    val cell = Modifier.weight(1f).heightIn(min = 48.dp)
                    if (day in 1..month.lengthOfMonth()) {
                        val date = month.atDay(day)
                        val selected = date == selectedDay
                        val events = monthEvents[date].orEmpty()
                        val dateLabel = date.format(dateFormatter)
                        val label = if (events.isEmpty()) dateLabel else {
                            androidx.compose.ui.res.pluralStringResource(R.plurals.event_day_label, events.size, dateLabel, events.size)
                        }
                        Surface(
                            modifier = cell.clip(CircleShape)
                                .selectable(selected, role = Role.Button, onClick = { onSelectDay(date) })
                                .semantics { contentDescription = label },
                            shape = CircleShape,
                            color = when {
                                selected -> MaterialTheme.colorScheme.primary
                                date == today -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                        ) {
                            Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(
                                    day.toString(),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (date == today || selected) FontWeight.Bold else FontWeight.Normal
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    events.map { it.profile.color }.distinct().take(3).forEach { color ->
                                        Box(
                                            Modifier.size(7.dp)
                                                .background(Color(color), CircleShape)
                                                .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(cell)
                    }
                }
            }
        }
    }
}
