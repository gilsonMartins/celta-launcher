package com.celta.launcher.ui.designsystem.organisms

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.molecules.DockItem
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing

@Composable
fun LauncherDock(
    onOpenWaze: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenJarvis: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    vertical: Boolean = false
) {
    val items = listOf(
        Triple("Waze", Icons.Rounded.Navigation, Color(0xFF397D9C)) to onOpenWaze,
        Triple("Música", Icons.Rounded.MusicNote, Color(0xFF20282D)) to onOpenMusic,
        Triple("Rádio", Icons.Rounded.Radio, Color(0xFF20282D)) to onOpenRadio,
        Triple("Telefone", Icons.Rounded.Phone, Color(0xFF20282D)) to onOpenPhone,
        Triple("Apps", Icons.Rounded.Apps, Color(0xFF20282D)) to onOpenApps,
        Triple("Jarvis", Icons.Rounded.GraphicEq, Color(0xFF20282D)) to onOpenJarvis
    )

    if (vertical) {
        Column(
            modifier = modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            items.forEach { (meta, onClick) ->
                val (label, icon, color) = meta
                DockItem(
                    icon = icon,
                    label = label,
                    isSelected = false,
                    containerColor = color,
                    onClick = onClick,
                    compact = true,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else AutomotiveSpacing.sm)
        ) {
            items.forEach { (meta, onClick) ->
                val (label, icon, color) = meta
                DockItem(
                    icon = icon,
                    label = label,
                    isSelected = false,
                    containerColor = color,
                    onClick = onClick,
                    compact = compact,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}
