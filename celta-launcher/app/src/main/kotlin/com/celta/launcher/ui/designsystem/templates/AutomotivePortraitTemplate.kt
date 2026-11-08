package com.celta.launcher.ui.designsystem.templates

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing

@Composable
fun AutomotivePortraitTemplate(
    headerSlot: @Composable () -> Unit,
    safetyAlertSlot: (@Composable () -> Unit)? = null,
    clusterSlot: @Composable () -> Unit,
    centerVisualSlot: @Composable () -> Unit,
    musicSlot: @Composable () -> Unit,
    dockSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AutomotiveSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
    ) {
        // Cabeçalho de Status
        headerSlot()

        // Alerta de Condução Segura
        safetyAlertSlot?.invoke()

        // Cluster (Velocímetro Compacto)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.05f),
            contentAlignment = Alignment.Center
        ) {
            clusterSlot()
        }

        // Visual Central do Veículo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.95f),
            contentAlignment = Alignment.Center
        ) {
            centerVisualSlot()
        }

        // Cartão de Música
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.0f),
            contentAlignment = Alignment.Center
        ) {
            musicSlot()
        }

        // Dock Inferior
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
        ) {
            dockSlot()
        }
    }
}
