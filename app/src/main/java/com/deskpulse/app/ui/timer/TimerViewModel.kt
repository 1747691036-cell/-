package com.deskpulse.app.ui.timer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.deskpulse.app.data.db.TodoDao
import com.deskpulse.app.data.model.TodoItem
import com.deskpulse.app.data.prefs.TimerPreferences
import com.deskpulse.app.data.prefs.TimerSettings
import com.deskpulse.app.service.TimerStateHolder
import com.deskpulse.app.service.WorkTimerService
import com.deskpulse.app.service.WorkTimerUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TimerViewModel(
    private val appContext: Context,
    private val todoDao: TodoDao,
    private val workSessionDao: com.deskpulse.app.data.db.WorkSessionDao,
    private val preferences: TimerPreferences
) : ViewModel() {

    val recentSessions = workSessionDao.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateWorkMinutes(minutes: Int) {
        viewModelScope.launch { preferences.updateWorkMinutes(minutes) }
    }

    fun updateBreakMinutes(minutes: Int) {
        viewModelScope.launch { preferences.updateBreakMinutes(minutes) }
    }

    val timerState: StateFlow<WorkTimerUiState> = TimerStateHolder.state

    val settings: StateFlow<TimerSettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerSettings())

    val pinnedFocusTodo: StateFlow<TodoItem?> = todoDao.observePinnedFocus()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun startWork() {
        val cfg = settings.value
        WorkTimerService.sendCommand(
            appContext,
            WorkTimerService.ACTION_START_WORK,
            workMinutes = cfg.workIntervalMinutes,
            breakMinutes = cfg.standBreakMinutes
        )
    }

    fun togglePause() {
        WorkTimerService.sendCommand(appContext, WorkTimerService.ACTION_TOGGLE_PAUSE)
    }

    fun startStandBreak() {
        WorkTimerService.sendCommand(appContext, WorkTimerService.ACTION_START_STAND_BREAK)
    }

    fun snoozeTenMinutes() {
        WorkTimerService.sendCommand(appContext, WorkTimerService.ACTION_SNOOZE)
    }

    fun skipBreak() {
        WorkTimerService.sendCommand(appContext, WorkTimerService.ACTION_SKIP_BREAK)
    }

    fun endWork() {
        WorkTimerService.sendCommand(appContext, WorkTimerService.ACTION_END_WORK)
    }

    fun addWaterCup() {
        TimerStateHolder.incrementWater()
    }

    fun completePinnedTodo(item: TodoItem) {
        viewModelScope.launch {
            todoDao.update(item.copy(isCompleted = true, isPinnedFocus = false))
        }
    }

    fun dismissSummary() {
        TimerStateHolder.dismissSummary()
    }

    class Factory(
        private val appContext: Context,
        private val todoDao: TodoDao,
        private val workSessionDao: com.deskpulse.app.data.db.WorkSessionDao,
        private val preferences: TimerPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TimerViewModel(appContext, todoDao, workSessionDao, preferences) as T
    }
}
