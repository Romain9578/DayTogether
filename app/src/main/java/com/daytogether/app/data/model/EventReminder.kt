package com.daytogether.app.data.model

enum class EventReminder(val minutesBefore: Int) {
    None(-1), AtTime(0), FiveMinutes(5), FifteenMinutes(15), ThirtyMinutes(30),
    OneHour(60), OneDay(1440);

    companion object {
        fun fromMinutes(minutes: Int): EventReminder =
            entries.firstOrNull { it.minutesBefore == minutes } ?: None
    }
}
