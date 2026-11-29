package com.celta.launcher.model

/** Domínio puro: a cor de exibição é mapeada na camada de apresentação (ui.theme.color). */
enum class FuelQualityStatus(val label: String, val description: String) {
    EXCELLENT("QUALIDADE BOA", "Mistura ideal (LTFT < 6%)"),
    ACCEPTABLE("QUALIDADE MÉDIA", "Correção moderada (LTFT 6-12%)"),
    SUSPICIOUS("SUSPEITA", "Alto teor de álcool/solvente (LTFT 12-18%)"),
    ADULTERATED("GASOLINA ADULTERADA", "Mistura muito pobre (LTFT > 18%)")
}

data class VehicleTelemetry(
    val status: String = "disconnected",
    val rpm: Float? = null,
    val speed: Float? = null,
    val coolant: Float? = null,
    val tps: Float? = null,
    val timing: Float? = null,
    val iat: Float? = null,
    val volt: Float? = null,
    // Sensores de Combustível e Injeção
    val stft: Float? = null, // Short Term Fuel Trim (% - Ajuste Curto Prazo)
    val ltft: Float? = null, // Long Term Fuel Trim (% - Ajuste Longo Prazo)
    val afr: Float? = null,  // Relação Ar/Combustível (13.2 = Gasolina, 9.0 = Etanol)
    val ts: Long = 0L,
    val gear: String? = null // Marcha engatada reportada pelo hardware ("R" = ré, "N", "D", "1".."5")
) {
    fun readingAgeMs(nowMs: Long = System.currentTimeMillis()): Long =
        if (ts <= 0L) Long.MAX_VALUE else (nowMs - ts).coerceAtLeast(0L)

    fun hasFreshReading(nowMs: Long = System.currentTimeMillis(), maxAgeMs: Long = 2_000L): Boolean =
        ts > 0L && readingAgeMs(nowMs) <= maxAgeMs

    val hasAnyReading: Boolean
        get() = rpm != null || speed != null || coolant != null || tps != null || timing != null ||
            iat != null || volt != null || stft != null || ltft != null || afr != null || gear != null

    // Ré engatada: aciona a câmera de ré em tela cheia
    val isReverse: Boolean get() = gear?.trim()?.uppercase() in setOf("R", "REVERSE", "RE", "-1")

    val displayRpm: Int get() = rpm?.toInt() ?: 0
    val displaySpeed: Int get() = speed?.toInt() ?: 0
    val displayCoolant: Int get() = coolant?.toInt() ?: 0
    val displayThrottle: Float get() = tps ?: 0f
    val displayVoltage: Float get() = volt ?: 0f
    val displayLtft: Float get() = ltft ?: 0f
    val displayAfr: Float get() = afr ?: 13.2f

    // Classificação da Qualidade do Combustível
    val fuelQuality: FuelQualityStatus get() {
        val corr = kotlin.math.abs(displayLtft)
        return when {
            corr < 6.0f -> FuelQualityStatus.EXCELLENT
            corr < 12.0f -> FuelQualityStatus.ACCEPTABLE
            corr < 18.0f -> FuelQualityStatus.SUSPICIOUS
            else -> FuelQualityStatus.ADULTERATED
        }
    }

    // Porcentagem aproximada de saúde da gasolina (100% = pura, caindo com adulteração)
    val fuelHealthPercent: Int get() {
        val corr = kotlin.math.abs(displayLtft)
        return (100 - (corr * 3.5f).toInt()).coerceIn(10, 100)
    }

    // Indicadores e Alertas de Saúde do Motor
    val isEngineRunning: Boolean get() = (rpm ?: 0f) > 400f
    val isOverheatingWarning: Boolean get() = (coolant ?: 0f) in 95f..97.9f // Alerta precoce (95°C)
    val isOverheatingCritical: Boolean get() = (coolant ?: 0f) >= 98f      // Fervura iminente (98°C+)
    val isOverheating: Boolean get() = isOverheatingWarning || isOverheatingCritical
    val isRevLimitAlert: Boolean get() = (rpm ?: 0f) >= 5800f
    val isBatteryLow: Boolean get() = (volt ?: 12f) < 11.9f

    // Consumo estimado aproximado (km/L) baseado em velocidade e rotação para motor 1.0 Flex
    val estimatedConsumptionKmPerL: Float get() {
        val s = speed ?: 0f
        val r = rpm ?: 0f
        val throttle = tps ?: return 0f
        if (s < 5f || r < 500f) return 0f
        val baseLitersPerHour = 0.8f + (r / 6000f) * 6.5f * (throttle / 100f)
        return (s / baseLitersPerHour).coerceIn(4f, 22f)
    }
}
