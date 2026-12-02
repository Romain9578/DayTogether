package com.daytogether.app.presentation.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daytogether.app.data.model.Checklist
import com.daytogether.app.data.repository.ChecklistRepository
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(val now: LocalDateTime, val remainingTasks: Int? = null)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val clock = flow {
        while (true) {
            val now = LocalDateTime.now()
            emit(now.truncatedTo(ChronoUnit.MINUTES))
            delay(60_000L - (now.second * 1000L + now.nano / 1_000_000))
        }
    }

    private val remainingTasks = ChecklistRepository(application).checklists
        .map<List<Checklist>, Int?> { lists -> lists.sumOf { it.remainingCount } }
        .onStart { emit(null) }
        .catch { emit(null) }

    val uiState: StateFlow<HomeUiState> = clock.combine(remainingTasks, ::HomeUiState).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        HomeUiState(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES))
    )
}
