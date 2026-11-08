package com.celta.launcher.ui.designsystem.templates

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing

@Composable
fun AutomotiveCompactLandscapeTemplate(
    headerSlot: @Composable () -> Unit,
    sideDockSlot: @Composable () -> Unit,
    clusterSlot: @Composable () -> Unit,
    centerVisualSlot: @Composable () -> Unit,
    musicSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(AutomotiveSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
    ) {
        // Rail Lateral de Atalhos (Dock Esquerdo)
        Box(
            modifier = Modifier
                .width(62.dp)
                .fillMaxHeight()
        ) {
            sideDockSlot()
        }

        // Conteúdo Principal
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            headerSlot()

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    clusterSlot()
                }
                Box(modifier = Modifier.weight(1.2f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    centerVisualSlot()
                }
                Box(modifier = Modifier.weight(1.1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    musicSlot()
                }
            }
        }
    }
}
