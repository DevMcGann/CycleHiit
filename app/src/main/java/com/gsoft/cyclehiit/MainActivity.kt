package com.gsoft.cyclehiit

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gsoft.cyclehiit.presentation.HiitEvent
import com.gsoft.cyclehiit.presentation.HiitScreen
import com.gsoft.cyclehiit.presentation.HiitViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                KeepScreenOnWhileRunning()
                val vm: HiitViewModel = viewModel()
                val uiState by vm.state.collectAsState()

                // Reproductor de tonos (beeps)
                val beeper = remember { Beeper() }
                val scope = rememberCoroutineScope()

                // Escuchar eventos de sonido del VM
                LaunchedEffect(Unit) {
                    vm.events.collect { evt ->
                        when (evt) {
                            HiitEvent.ThreeShortBeeps -> scope.launch { beeper.playThreeShort() }
                            HiitEvent.OneLongBeep -> scope.launch { beeper.playOneLong() }
                            else -> {}
                        }
                    }
                }

                DisposableEffect(Unit) {
                    onDispose { beeper.release() }
                }

                HiitScreen(
                    ui = uiState,
                    onStart = { cycles, effort, rest, warm ->
                        vm.startSession(
                            totalCycles = cycles,
                            effortSeconds = effort,
                            restSeconds = rest,
                            warmupSeconds = warm
                        )
                    },
                    onStop = { vm.stopSession() }
                )
            }
        }
    }
}

/** Mantiene la pantalla encendida sólo mientras la sesión esté corriendo. */
@Composable
private fun KeepScreenOnWhileRunning() {
    val ctx = LocalActivity.current
    val vm: HiitViewModel = viewModel()
    val running by vm.state.collectAsState()
    DisposableEffect(running.isRunning) {
        if (running.isRunning) {
            ctx?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            ctx?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            ctx?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

/** Reproductor simple con ToneGenerator (beeps). */
class Beeper {
    private val tg = ToneGenerator(AudioManager.STREAM_ALARM, 100)

    suspend fun playThreeShort() {
        repeat(3) {
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
            delay(200)
        }
    }

    suspend fun playOneLong() {
        tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600)
        delay(650)
    }

    fun release() {
        tg.release()
    }
}