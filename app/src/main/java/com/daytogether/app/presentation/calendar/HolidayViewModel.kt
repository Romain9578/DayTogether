package com.daytogether.app.presentation.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daytogether.app.data.repository.HolidayData
import com.daytogether.app.data.repository.HolidayRepository
import com.daytogether.app.data.repository.HolidaySettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class HolidayUiState(val year: Int? = null, val data: HolidayData = HolidayData())

private data class HolidayRequest(val year: Int? = null, val attempt: Int = 0)

@OptIn(ExperimentalCoroutinesApi::class)
class HolidayViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HolidayRepository.from(application)
    private val settings = HolidaySettingsRepository.from(application)
    private val request = MutableStateFlow(HolidayRequest())

    val uiState: StateFlow<HolidayUiState> = request.combine(settings.showHolidays) { query, show ->
        query.takeIf { show }
    }.flatMapLatest { query ->
        val year = query?.year
        if (year == null) flowOf(HolidayUiState())
        else repository.observeYear(year).map { HolidayUiState(year, it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, 0), HolidayUiState())

    fun showYear(year: Int) {
        request.update { if (it.year == year) it else HolidayRequest(year) }
    }

    fun retry() {
        request.update { it.copy(attempt = it.attempt + 1) }
    }
}
