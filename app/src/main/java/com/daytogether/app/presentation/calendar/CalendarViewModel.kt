package com.daytogether.app.presentation.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CalendarUiState(val selectedDay: LocalDate) {
    val month: YearMonth
        get() = YearMonth.from(selectedDay)
}

class CalendarViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val mutableUiState = MutableStateFlow(CalendarUiState(restoreSelectedDay()))
    val uiState: StateFlow<CalendarUiState> = mutableUiState.asStateFlow()

    fun changeMonth(offset: Long) {
        updateSelectedDay(uiState.value.selectedDay.plusMonths(offset))
    }

    fun goToToday() = updateSelectedDay(LocalDate.now())

    fun selectDay(day: LocalDate) {
        if (YearMonth.from(day) == uiState.value.month) {
            updateSelectedDay(day)
        }
    }

    private fun restoreSelectedDay(): LocalDate {
        val selectedDay = savedStateHandle.get<String>("selectedDay")?.let(LocalDate::parse)
            ?: LocalDate.now()
        // Older versions saved the displayed month separately, even when it differed.
        val savedMonth = savedStateHandle.get<String>("month")?.let(YearMonth::parse)
            ?: return selectedDay
        return savedMonth.atDay(minOf(selectedDay.dayOfMonth, savedMonth.lengthOfMonth()))
    }

    private fun updateSelectedDay(day: LocalDate) {
        savedStateHandle["selectedDay"] = day.toString()
        savedStateHandle.remove<String>("month")
        mutableUiState.value = CalendarUiState(day)
    }
}
