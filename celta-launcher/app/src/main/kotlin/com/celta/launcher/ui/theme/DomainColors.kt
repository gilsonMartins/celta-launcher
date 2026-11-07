package com.celta.launcher.ui.theme

import androidx.compose.ui.graphics.Color
import com.celta.launcher.model.FuelQualityStatus

/** Mapeamento Presentation: domínio puro -> cor de exibição (Regra 01, Art. I.1). */
val FuelQualityStatus.color: Color
    get() = when (this) {
        FuelQualityStatus.EXCELLENT -> Color(0xFF00E676)
        FuelQualityStatus.ACCEPTABLE -> Color(0xFFFFD600)
        FuelQualityStatus.SUSPICIOUS -> Color(0xFFFF9100)
        FuelQualityStatus.ADULTERATED -> Color(0xFFFF1744)
    }
