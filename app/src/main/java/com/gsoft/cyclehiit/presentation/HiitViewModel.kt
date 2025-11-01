package com.gsoft.cyclehiit.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable.isActive
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

enum class Phase { Idle, WarmUp, Effort, Rest, Finished }

data class HiitUiState(
    val totalCycles: Int = 10,
    val currentCycle: Int = 0,
    val remainingSeconds: Int = 0,
    val phase: Phase = Phase.Idle,
    val isRunning: Boolean = false,
    val effortSeconds: Int = 30,
    val restSeconds: Int = 60,
    val warmupSeconds: Int = 60
)

sealed interface HiitEvent {
    data object ThreeShortBeeps : HiitEvent
    data object OneLongBeep : HiitEvent
}

class HiitViewModel : ViewModel() {

    private val _state = MutableStateFlow(HiitUiState())
    val state: StateFlow<HiitUiState> = _state.asStateFlow()

    private val _events = Channel<HiitEvent>(capacity = Channel.BUFFERED)
    val events: Flow<HiitEvent> = _events.receiveAsFlow()

    private var sessionJob: Job? = null

    fun startSession(
        totalCycles: Int,
        effortSeconds: Int,
        restSeconds: Int,
        warmupSeconds: Int
    ) {
        // Evitar estados inválidos
        val tCycles = max(1, totalCycles)
        val tEffort = max(1, effortSeconds)
        val tRest = max(1, restSeconds)
        val tWarm = max(0, warmupSeconds)

        sessionJob?.cancel()
        _state.update {
            it.copy(
                totalCycles = tCycles,
                effortSeconds = tEffort,
                restSeconds = tRest,
                warmupSeconds = tWarm,
                currentCycle = 0,
                phase = if (tWarm > 0) Phase.WarmUp else Phase.Effort,
                remainingSeconds = if (tWarm > 0) tWarm else tEffort,
                isRunning = true
            )
        }

        sessionJob = viewModelScope.launch {
            // WARM-UP
            if (_state.value.phase == Phase.WarmUp) {
                runCountdown(
                    seconds = _state.value.warmupSeconds,
                    onTick = { sec -> _state.update { it.copy(remainingSeconds = sec) } },
                    onDone = {
                        // 3 beeps cortos antes de esfuerzo
                        _events.trySend(HiitEvent.ThreeShortBeeps)
                        // Pasar a primer esfuerzo
                        _state.update {
                            it.copy(
                                phase = Phase.Effort,
                                currentCycle = 1,
                                remainingSeconds = it.effortSeconds
                            )
                        }
                    }
                )
            }

            // CICLOS ESFUERZO/DESCANSO
            while (isActive && _state.value.isRunning && _state.value.phase != Phase.Finished) {

                // ESFUERZO
                if (_state.value.phase == Phase.Effort) {
                    runCountdown(
                        seconds = _state.value.effortSeconds,
                        onTick = { sec -> _state.update { it.copy(remainingSeconds = sec) } },
                        onDone = {
                            // 1 beep largo → descanso
                            _events.trySend(HiitEvent.OneLongBeep)
                            _state.update {
                                it.copy(phase = Phase.Rest, remainingSeconds = it.restSeconds)
                            }
                        }
                    )
                } else if (_state.value.phase == Phase.Rest) {
                    // DESCANSO
                    runCountdown(
                        seconds = _state.value.restSeconds,
                        onTick = { sec -> _state.update { it.copy(remainingSeconds = sec) } },
                        onDone = {
                            // 3 beeps cortos → siguiente esfuerzo o finalizar
                            _events.trySend(HiitEvent.ThreeShortBeeps)
                            _state.update { s ->
                                val nextCycle = s.currentCycle + 1
                                if (nextCycle > s.totalCycles) {
                                    s.copy(
                                        phase = Phase.Finished,
                                        isRunning = false,
                                        remainingSeconds = 0
                                    )
                                } else {
                                    s.copy(
                                        phase = Phase.Effort,
                                        currentCycle = nextCycle,
                                        remainingSeconds = s.effortSeconds
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    fun stopSession() {
        sessionJob?.cancel()
        _state.update {
            it.copy(
                isRunning = false,
                phase = Phase.Idle,
                remainingSeconds = 0,
                currentCycle = 0
            )
        }
    }

    private suspend fun runCountdown(
        seconds: Int,
        onTick: (Int) -> Unit,
        onDone: () -> Unit
    ) {
        var remaining = seconds
        onTick(remaining)
        while (remaining > 0 && state.value.isRunning && isActive) {
            delay(1000L)
            remaining -= 1
            onTick(remaining)
        }
        if (state.value.isRunning && isActive) onDone()
    }
}
