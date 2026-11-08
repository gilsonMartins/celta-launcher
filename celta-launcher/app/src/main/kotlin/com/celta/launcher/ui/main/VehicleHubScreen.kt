package com.celta.launcher.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.CarBodyPreset
import com.celta.launcher.model.VehicleTelemetry
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIconSize
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

enum class VehicleViewMode(val title: String, val icon: ImageVector) {
    GARAGE_3D("Garagem 3D & Customização", Icons.Rounded.DirectionsCar),
    TELEMETRY("Ficha Técnica & Sensores", Icons.Rounded.QueryStats)
}

/**
 * Hub unificado do veículo Chevrolet Celta:
 * Permite alternar com toque ou D-pad entre a visualização e customização 3D em tempo real
 * e os dados aprofundados dos sensores da ECU Multec H.
 */
@Composable
fun VehicleHubScreen(
    telemetry: VehicleTelemetry,
    config: Car3DConfiguration,
    onUpdateConfig: (Car3DConfiguration) -> Unit,
    onSelectPreset: (CarBodyPreset) -> Unit,
    onUpdateProfileNode: (Int, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewMode by remember { mutableStateOf(VehicleViewMode.GARAGE_3D) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AutomotiveColors.Background)
    ) {
        // Seletor de visualização (Pílulas Atômicas no topo)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AutomotiveSpacing.md, vertical = AutomotiveSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
        ) {
            VehicleTabPill(
                title = "Garagem 3D",
                icon = Icons.Rounded.DirectionsCar,
                selected = viewMode == VehicleViewMode.GARAGE_3D,
                onClick = { viewMode = VehicleViewMode.GARAGE_3D },
                modifier = Modifier.weight(1f)
            )
            VehicleTabPill(
                title = "Sensores & Telemetria",
                icon = Icons.Rounded.QueryStats,
                selected = viewMode == VehicleViewMode.TELEMETRY,
                onClick = { viewMode = VehicleViewMode.TELEMETRY },
                modifier = Modifier.weight(1f)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (viewMode) {
                VehicleViewMode.GARAGE_3D -> {
                    GarageEditor3DScreen(
                        telemetry = telemetry,
                        config = config,
                        onUpdateConfig = onUpdateConfig,
                        onSelectPreset = onSelectPreset,
                        onUpdateProfileNode = onUpdateProfileNode,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                VehicleViewMode.TELEMETRY -> {
                    VehicleInfoScreen(
                        telemetry = telemetry,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleTabPill(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) AutomotiveColors.SurfaceVariant else AutomotiveColors.Surface
    val borderColor = if (selected) AutomotiveColors.Mint else AutomotiveColors.BorderSubtle
    val contentColor = if (selected) AutomotiveColors.Mint else AutomotiveColors.TextSecondary

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = AutomotiveSpacing.minTouchTarget)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = AutomotiveSpacing.sm, vertical = AutomotiveSpacing.xs),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            AutomotiveIcon(
                imageVector = icon,
                contentDescription = title,
                tint = contentColor,
                size = AutomotiveIconSize.COMPACT
            )
            Text(
                text = title,
                style = AutomotiveTypography.BodySmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                color = contentColor
            )
        }
    }
}
