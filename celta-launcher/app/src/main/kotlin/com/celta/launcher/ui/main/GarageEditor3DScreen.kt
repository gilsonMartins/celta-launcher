package com.celta.launcher.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.CarBodyPreset
import com.celta.launcher.model.VehicleTelemetry
import com.celta.launcher.ui.components.DynamicVehicle3DView
import com.celta.launcher.ui.designsystem.organisms.GarageCustomizationToolbar
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing

/**
 * Tela da Garagem 3D refatorada em Atomic Design.
 * Permite a customização em tempo real de pintura, aros, rebaixamento e partes móveis do Celta.
 * Adaptável para visualização widescreen, paisagem compacta ou retrato.
 */
@Composable
fun GarageEditor3DScreen(
    telemetry: VehicleTelemetry,
    config: Car3DConfiguration,
    onUpdateConfig: (Car3DConfiguration) -> Unit,
    onSelectPreset: (CarBodyPreset) -> Unit,
    onUpdateProfileNode: (Int, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. Organismo Viewport 3D
        DynamicVehicle3DView(
            telemetry = telemetry,
            config = config,
            onUpdateConfig = onUpdateConfig,
            isGaragePreview = true,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Organismo: Barra de Customização Atômica na base da tela
        GarageCustomizationToolbar(
            config = config,
            onUpdateConfig = onUpdateConfig,
            onSelectPreset = onSelectPreset,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(AutomotiveSpacing.spacingMedium)
        )
    }
}
