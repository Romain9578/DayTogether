package com.daytogether.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class HolidaySettingsRepository private constructor(context: Context) {
    private val preferences = context.getSharedPreferences("calendar_settings", Context.MODE_PRIVATE)
    private val visible = MutableStateFlow(preferences.getBoolean("show_holidays", true))
    val showHolidays = visible.asStateFlow()

    fun setShowHolidays(show: Boolean) {
        preferences.edit().putBoolean("show_holidays", show).apply()
        visible.value = show
    }

    companion object {
        private var instance: HolidaySettingsRepository? = null

        @Synchronized
        fun from(context: Context): HolidaySettingsRepository =
            instance ?: HolidaySettingsRepository(context.applicationContext).also { instance = it }
    }
}
