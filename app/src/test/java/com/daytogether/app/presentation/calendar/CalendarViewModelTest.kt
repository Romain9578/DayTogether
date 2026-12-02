package com.daytogether.app.presentation.calendar

import androidx.lifecycle.SavedStateHandle
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarViewModelTest {
    @Test
    fun changesMonthAcrossYearBoundaryInBothDirections() {
        val viewModel = calendarWithSelection("2026-12-20")

        viewModel.changeMonth(1)
        assertCalendar(viewModel, "2027-01-20")

        viewModel.changeMonth(-1)
        assertCalendar(viewModel, "2026-12-20")
    }

    @Test
    fun adjustsSelectionToLastDayOfShorterMonth() {
        val viewModel = calendarWithSelection("2027-01-31")

        viewModel.changeMonth(1)

        assertCalendar(viewModel, "2027-02-28")
    }

    @Test
    fun selectsLeapDayWhenNavigatingBackToFebruary() {
        val viewModel = calendarWithSelection("2028-03-31")

        viewModel.changeMonth(-1)

        assertCalendar(viewModel, "2028-02-29")
    }

    @Test
    fun ignoresSelectionOutsideDisplayedMonth() {
        val viewModel = calendarWithSelection("2026-12-20")

        viewModel.selectDay(LocalDate.parse("2027-01-20"))
        assertCalendar(viewModel, "2026-12-20")

        viewModel.selectDay(LocalDate.parse("2026-12-25"))
        assertCalendar(viewModel, "2026-12-25")
    }

    @Test
    fun reconcilesPreviouslySavedMonthAndSelection() {
        val savedState = SavedStateHandle(
            mapOf("month" to "2027-02", "selectedDay" to "2027-01-31")
        )
        val viewModel = CalendarViewModel(savedState)

        assertCalendar(viewModel, "2027-02-28")

        viewModel.changeMonth(1)
        assertCalendar(CalendarViewModel(savedState), "2027-03-28")
    }

    @Test
    fun returnsToTodayAndRestoresIt() {
        val savedState = SavedStateHandle(mapOf("selectedDay" to LocalDate.now().minusMonths(2).toString()))
        val viewModel = CalendarViewModel(savedState)

        viewModel.goToToday()

        assertCalendar(viewModel, LocalDate.now().toString())
        assertCalendar(CalendarViewModel(savedState), LocalDate.now().toString())
    }

    private fun calendarWithSelection(date: String): CalendarViewModel =
        CalendarViewModel(SavedStateHandle(mapOf("selectedDay" to date)))

    private fun assertCalendar(viewModel: CalendarViewModel, expectedDate: String) {
        val expected = LocalDate.parse(expectedDate)
        assertEquals(expected, viewModel.uiState.value.selectedDay)
        assertEquals(YearMonth.from(expected), viewModel.uiState.value.month)
    }
}
