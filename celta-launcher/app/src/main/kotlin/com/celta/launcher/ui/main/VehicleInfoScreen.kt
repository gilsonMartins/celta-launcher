package com.celta.launcher.ui.main

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.celta.launcher.model.VehicleTelemetry
import java.util.Locale

@Composable
fun VehicleInfoScreen(telemetry: VehicleTelemetry) {
    fun value(number: Float?, unit: String): String =
        number?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.1f %s", it, unit) } ?: "Indisponível"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Informações do veículo", style = MaterialTheme.typography.headlineSmall)
        Text(if (telemetry.status == "demo") "Dados simulados" else if (!telemetry.hasAnyReading) "Aguardando leitura" else if (telemetry.hasFreshReading()) "Leitura atual" else "Leitura antiga")
        Text("Rotação: ${value(telemetry.rpm, "rpm")}")
        Text("Velocidade: ${value(telemetry.speed, "km/h")}")
        Text("Temperatura do motor: ${value(telemetry.coolant, "°C")}")
        Text("Tensão: ${value(telemetry.volt, "V")}")
        Text("Acelerador: ${value(telemetry.tps, "%")}")
        Text("Temperatura do ar: ${value(telemetry.iat, "°C")}")
        Text("Correção curta: ${value(telemetry.stft, "%")}")
        Text("Correção longa: ${value(telemetry.ltft, "%")}")
    }
}
