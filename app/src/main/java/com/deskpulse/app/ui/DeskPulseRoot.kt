package com.deskpulse.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deskpulse.app.data.AppContainer
import com.deskpulse.app.data.model.TodoCategory
import com.deskpulse.app.data.model.TodoPriority
import com.deskpulse.app.ui.aihot.AihotScreen
import com.deskpulse.app.ui.components.FloatingGlassBottomBar
import com.deskpulse.app.ui.components.MainTab
import com.deskpulse.app.ui.timer.TimerScreen
import com.deskpulse.app.ui.timer.TimerViewModel
import com.deskpulse.app.ui.todo.TodoScreen
import com.deskpulse.app.ui.todo.TodoViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@Composable
fun DeskPulseRoot(container: AppContainer) {
    // Default to center tab: Sedentary Reminder
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.TIMER) }
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val todoViewModel: TodoViewModel = viewModel(
        factory = TodoViewModel.Factory(container.todoDao)
    )
    val timerViewModel: TimerViewModel = viewModel(
        factory = TimerViewModel.Factory(
            container.appContext,
            container.todoDao,
            container.workSessionDao,
            container.timerPreferences
        )
    )
    val timerState by timerViewModel.timerState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        // Content container tracked by Haze for real-time frosted glass bottom bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        ) {
            // Keep AihotScreen composed at all times so WebView scroll & state persist across tab switches
            AihotScreen(
                isVisible = selectedTab == MainTab.AIHOT,
                onSaveToTodo = { title, url ->
                    todoViewModel.addTodo(
                        title = title,
                        note = "来自 AIhot 精选",
                        priority = TodoPriority.MEDIUM,
                        category = TodoCategory.READ_LATER,
                        sourceUrl = url
                    )
                    scope.launch {
                        snackbarHostState.showSnackbar("已存入待办清单「稍后深读」")
                    }
                },
                modifier = Modifier
                    .zIndex(if (selectedTab == MainTab.AIHOT) 1f else 0f)
                    .alpha(if (selectedTab == MainTab.AIHOT) 1f else 0f)
            )

            if (selectedTab == MainTab.TODO) {
                TodoScreen(
                    viewModel = todoViewModel,
                    modifier = Modifier.zIndex(2f)
                )
            }

            if (selectedTab == MainTab.TIMER) {
                TimerScreen(
                    viewModel = timerViewModel,
                    onJumpToAihot = { selectedTab = MainTab.AIHOT },
                    modifier = Modifier.zIndex(2f)
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        )

        FloatingGlassBottomBar(
            selectedTab = selectedTab,
            workPhase = timerState.phase,
            timerProgress = timerState.progress,
            hazeState = hazeState,
            onSelectTab = { selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
