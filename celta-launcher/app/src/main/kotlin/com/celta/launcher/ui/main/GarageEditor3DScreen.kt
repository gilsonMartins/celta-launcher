package com.celta.launcher.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.CarBodyPreset
import com.celta.launcher.model.VehicleTelemetry
import com.celta.launcher.ui.components.DynamicVehicle3DView

@Composable
fun GarageEditor3DScreen(
    telemetry: VehicleTelemetry,
    config: Car3DConfiguration,
    onUpdateConfig: (Car3DConfiguration) -> Unit,
    onSelectPreset: (CarBodyPreset) -> Unit,
    onUpdateProfileNode: (Int, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    DynamicVehicle3DView(
        telemetry = telemetry,
        config = config,
        onUpdateConfig = onUpdateConfig,
        isGaragePreview = true,
        modifier = modifier
    )
}
