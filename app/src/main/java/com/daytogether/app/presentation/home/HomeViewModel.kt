package com.daytogether.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(val today: LocalDate)

class HomeViewModel : ViewModel() {
    val uiState: StateFlow<HomeUiState> = flow {
        while (true) {
            emit(HomeUiState(LocalDate.now()))
            delay(60_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), HomeUiState(LocalDate.now()))
}
