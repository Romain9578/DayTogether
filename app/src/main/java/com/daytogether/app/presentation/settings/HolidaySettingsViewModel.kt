package com.daytogether.app.presentation.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.daytogether.app.data.repository.HolidaySettingsRepository
import kotlinx.coroutines.flow.StateFlow

class HolidaySettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HolidaySettingsRepository.from(application)
    val showHolidays: StateFlow<Boolean> = repository.showHolidays

    fun setShowHolidays(show: Boolean) = repository.setShowHolidays(show)
}
