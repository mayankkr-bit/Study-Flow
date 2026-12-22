package com.mayank.studyflow.service

import androidx.compose.runtime.Immutable
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.TimerMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class ActiveTimerSnapshot(
    val mode: TimerMode = TimerMode.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val startedAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val sessionCompletedTrigger: Long = 0L,
    val lastCompletedMinutes: Int = 0,
    val lastCompletedMode: TimerMode = TimerMode.FOCUS,
    val taskId: String? = null,
    val subjectId: String? = null,
    val ambientSound: AmbientSound = AmbientSound.OFF,
    val ambientVolume: Float = 0.7f,
    val chimeSound: ChimeSound = ChimeSound.CLASSIC_BELL,
    val soundEnabled: Boolean = true
)

object TimerStateHolder {
    private val _timer = MutableStateFlow(ActiveTimerSnapshot())
    val timer: StateFlow<ActiveTimerSnapshot> = _timer.asStateFlow()

    fun update(transform: (ActiveTimerSnapshot) -> ActiveTimerSnapshot) {
        _timer.value = transform(_timer.value)
    }
}
