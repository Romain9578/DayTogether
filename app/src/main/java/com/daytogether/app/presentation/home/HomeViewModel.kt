package com.daytogether.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(val now: LocalDateTime)

class HomeViewModel : ViewModel() {
    val uiState: StateFlow<HomeUiState> = flow {
        while (true) {
            val now = LocalDateTime.now()
            emit(HomeUiState(now.truncatedTo(ChronoUnit.MINUTES)))
            delay(60_000L - (now.second * 1000L + now.nano / 1_000_000))
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        HomeUiState(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES))
    )
}
