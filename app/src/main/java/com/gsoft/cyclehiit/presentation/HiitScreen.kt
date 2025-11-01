package com.gsoft.cyclehiit.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun HiitScreen(
    ui: HiitUiState,
    onStart: (cycles: Int, effort: Int, rest: Int, warm: Int) -> Unit,
    onStop: () -> Unit
) {
    var cyclesText by remember { mutableStateOf(ui.totalCycles.toString()) }
    var effortText by remember { mutableStateOf(ui.effortSeconds.toString()) }
    var restText by remember { mutableStateOf(ui.restSeconds.toString()) }
    var warmText by remember { mutableStateOf(ui.warmupSeconds.toString()) }

    fun String.onlyDigitsOr(default: Int) =
        toIntOrNull()?.coerceAtLeast(0) ?: default

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("HIIT Bike Timer", style = MaterialTheme.typography.headlineMedium)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = cyclesText,
                onValueChange = { cyclesText = it.filter { c -> c.isDigit() } },
                label = { Text("Cantidad de ciclos") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = warmText,
                onValueChange = { warmText = it.filter { c -> c.isDigit() } },
                label = { Text("Warm-up (s)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = effortText,
                onValueChange = { effortText = it.filter { c -> c.isDigit() } },
                label = { Text("Máx. esfuerzo (s)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = restText,
                onValueChange = { restText = it.filter { c -> c.isDigit() } },
                label = { Text("Descanso (s)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        // Estado actual
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when (ui.phase) {
                        Phase.Idle -> "Listo para empezar"
                        Phase.WarmUp -> "Warm-up"
                        Phase.Effort -> "¡Máximo esfuerzo!"
                        Phase.Rest -> "Descanso"
                        Phase.Finished -> "¡Completado!"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
                if (ui.isRunning || ui.phase == Phase.Finished) {
                    Text("Ciclo: ${ui.currentCycle} / ${ui.totalCycles}")
                    Text("Tiempo restante: ${ui.remainingSeconds}s")
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        progress = progressFor(ui)
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        val running = ui.isRunning
        Button(
            onClick = {
                if (running) {
                    onStop()
                } else {
                    onStart(
                        cyclesText.onlyDigitsOr(10).coerceAtLeast(1),
                        effortText.onlyDigitsOr(30).coerceAtLeast(1),
                        restText.onlyDigitsOr(60).coerceAtLeast(1),
                        warmText.onlyDigitsOr(60).coerceAtLeast(0)
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
                .padding(bottom = 50.dp)
        ) {
            Text(if (running) "Detener" else "Iniciar")
        }
    }
}

/** Barra de progreso por fase actual (0..1). */
private fun progressFor(ui: HiitUiState): Float {
    return when (ui.phase) {
        Phase.WarmUp -> if (ui.warmupSeconds == 0) 1f
        else 1f - (ui.remainingSeconds.toFloat() / ui.warmupSeconds.toFloat().coerceAtLeast(1f))

        Phase.Effort -> 1f - (ui.remainingSeconds.toFloat() / ui.effortSeconds.toFloat().coerceAtLeast(1f))
        Phase.Rest -> 1f - (ui.remainingSeconds.toFloat() / ui.restSeconds.toFloat().coerceAtLeast(1f))
        Phase.Idle, Phase.Finished -> 1f
    }.coerceIn(0f, 1f)
}


@Composable
private fun PreviewHost(ui: HiitUiState) {
    MaterialTheme {
        HiitScreen(
            ui = ui,
            onStart = { _, _, _, _ -> },
            onStop = {}
        )
    }
}

@Preview(name = "Idle", showBackground = true, showSystemUi = true)
@Composable
fun HiitScreenPreview_Idle() {
    PreviewHost(
        HiitUiState(
            totalCycles = 8,
            currentCycle = 0,
            remainingSeconds = 0,
            phase = Phase.Idle,
            isRunning = false,
            effortSeconds = 30,
            restSeconds = 60,
            warmupSeconds = 60
        )
    )
}

@Preview(name = "WarmUp corriendo", showBackground = true, showSystemUi = true)
@Composable
fun HiitScreenPreview_WarmUp() {
    PreviewHost(
        HiitUiState(
            totalCycles = 8,
            currentCycle = 0,
            remainingSeconds = 42,
            phase = Phase.WarmUp,
            isRunning = true,
            effortSeconds = 30,
            restSeconds = 60,
            warmupSeconds = 60
        )
    )
}

@Preview(name = "Esfuerzo", showBackground = true, showSystemUi = true)
@Composable
fun HiitScreenPreview_Effort() {
    PreviewHost(
        HiitUiState(
            totalCycles = 8,
            currentCycle = 3,
            remainingSeconds = 18,
            phase = Phase.Effort,
            isRunning = true,
            effortSeconds = 30,
            restSeconds = 60,
            warmupSeconds = 60
        )
    )
}

@Preview(name = "Descanso", showBackground = true, showSystemUi = true)
@Composable
fun HiitScreenPreview_Rest() {
    PreviewHost(
        HiitUiState(
            totalCycles = 8,
            currentCycle = 3,
            remainingSeconds = 47,
            phase = Phase.Rest,
            isRunning = true,
            effortSeconds = 30,
            restSeconds = 60,
            warmupSeconds = 60
        )
    )
}

@Preview(name = "Completado", showBackground = true, showSystemUi = true)
@Composable
fun HiitScreenPreview_Finished() {
    PreviewHost(
        HiitUiState(
            totalCycles = 8,
            currentCycle = 8,
            remainingSeconds = 0,
            phase = Phase.Finished,
            isRunning = false,
            effortSeconds = 30,
            restSeconds = 60,
            warmupSeconds = 60
        )
    )
}