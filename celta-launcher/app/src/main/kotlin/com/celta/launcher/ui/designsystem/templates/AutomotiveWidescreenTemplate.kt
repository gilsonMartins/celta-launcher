package com.celta.launcher.ui.designsystem.templates

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing

@Composable
fun AutomotiveWidescreenTemplate(
    headerSlot: @Composable () -> Unit,
    clusterSlot: @Composable () -> Unit,
    centerVisualSlot: @Composable () -> Unit,
    rightPanelSlot: @Composable () -> Unit,
    dockSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AutomotiveSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
    ) {
        // Barra Superior
        headerSlot()

        // Área Central em 3 Colunas
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                clusterSlot()
            }
            Box(modifier = Modifier.weight(2f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                centerVisualSlot()
            }
            Box(modifier = Modifier.weight(0.95f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                rightPanelSlot()
            }
        }

        // Dock Inferior
        dockSlot()
    }
}
