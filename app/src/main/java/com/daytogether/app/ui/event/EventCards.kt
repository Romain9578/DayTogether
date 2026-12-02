package com.daytogether.app.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daytogether.app.R
import com.daytogether.app.data.model.Event
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.data.model.EventReminder
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal val EventCategory.label: Int
    get() = when (this) {
        EventCategory.Work -> R.string.event_work
        EventCategory.Studies -> R.string.event_studies
        EventCategory.Health -> R.string.event_health
        EventCategory.Family -> R.string.event_family
        EventCategory.Leisure -> R.string.event_leisure
        EventCategory.Other -> R.string.event_other
    }

internal val EventReminder.label: Int
    get() = when (this) {
        EventReminder.None -> R.string.reminder_none
        EventReminder.AtTime -> R.string.reminder_at_time
        EventReminder.FiveMinutes -> R.string.reminder_five
        EventReminder.FifteenMinutes -> R.string.reminder_fifteen
        EventReminder.ThirtyMinutes -> R.string.reminder_thirty
        EventReminder.OneHour -> R.string.reminder_one_hour
        EventReminder.OneDay -> R.string.reminder_one_day
    }

@Composable
fun EventCard(event: Event, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = Color(event.profile.color),
                contentColor = Color(0xFF17243A)
            ) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(event.input.title, style = MaterialTheme.typography.titleMedium)
                EventMetadata(event)
            }
        }
    }
}

@Composable
internal fun EventMetadata(event: Event) {
    val locale = LocalConfiguration.current.locales[0]
    val date = event.input.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    val time = event.input.time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    Text(
        stringResource(R.string.event_date_time, date, time),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            stringResource(event.input.category.label),
            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(modifier = Modifier.size(12.dp), color = Color(event.profile.color), shape = CircleShape) {}
        Text(event.profile.name, style = MaterialTheme.typography.bodyMedium)
    }
}
