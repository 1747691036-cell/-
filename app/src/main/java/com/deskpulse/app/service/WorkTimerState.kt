package com.deskpulse.app.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class WorkPhase {
    IDLE,           // 未上班
    WORKING,        // 专注办公（默认 60 分钟倒计时）
    STAND_REMINDER, // 满 1 小时，提醒起来站一会儿
    STANDING_BREAK  // 正在站立休息（默认 5 分钟）
}

data class DailySummary(
    val totalWorkMinutes: Int,
    val standUpsCompleted: Int,
    val waterCups: Int
)

data class WorkTimerUiState(
    val phase: WorkPhase = WorkPhase.IDLE,
    val remainingSeconds: Int = 60 * 60,
    val totalPhaseSeconds: Int = 60 * 60,
    val isPaused: Boolean = false,
    val sessionStartMillis: Long = 0L,
    val accumulatedWorkSeconds: Int = 0,
    val standUpsCompleted: Int = 0,
    val waterCups: Int = 0,
    val currentStretchTip: String = STRETCH_TIPS.first(),
    val lastSummary: DailySummary? = null
) {
    val progress: Float
        get() = if (totalPhaseSeconds <= 0) 0f
        else (1f - remainingSeconds.toFloat() / totalPhaseSeconds.toFloat()).coerceIn(0f, 1f)

    val formattedTime: String
        get() {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            return "%02d:%02d".format(mins, secs)
        }

    companion object {
        val STRETCH_TIPS = listOf(
            "站起身，双手十指相扣向上伸展 15 秒，打开胸腔深呼吸。",
            "离开屏幕远眺窗外 20 秒，左右缓慢转动颈部放松斜方肌。",
            "原地提踵（踮脚尖）15 次，促进下肢血液循环。",
            "双手背在身后轻拉肩胛骨，顺便去接一杯温水吧。"
        )
    }
}

object TimerStateHolder {
    private val _state = MutableStateFlow(WorkTimerUiState())
    val state: StateFlow<WorkTimerUiState> = _state.asStateFlow()

    fun update(block: (WorkTimerUiState) -> WorkTimerUiState) {
        _state.update(block)
    }

    fun incrementWater() {
        _state.update { it.copy(waterCups = it.waterCups + 1) }
    }

    fun dismissSummary() {
        _state.update { it.copy(lastSummary = null) }
    }
}
