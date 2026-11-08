package com.celta.launcher.ui.dialogs

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.celta.launcher.data.MaintenanceItem
import com.celta.launcher.data.ParkedLocation
import com.celta.launcher.ui.designsystem.atoms.AutomotiveButton
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.templates.AutomotiveModalDialogTemplate
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diálogo modal de Manutenção Preventiva e Localização de Estacionamento.
 * Refatorado com o template atômico veicular AutomotiveModalDialogTemplate.
 */
@Composable
fun MaintenanceDialog(
    odometerKm: Int,
    items: List<MaintenanceItem>,
    parkedLocation: ParkedLocation?,
    onResetItem: (String) -> Unit,
    onDismiss: () -> Unit,
    onAdjustOdometer: (Int) -> Unit = {}
) {
    val context = LocalContext.current

    AutomotiveModalDialogTemplate(
        title = "Manutenção & Automações",
        subtitle = "Plano preventivo Chevrolet Celta 1.0 VHC-E",
        icon = Icons.Default.Build,
        iconTint = AutomotiveColors.CyanAccent,
        badgeText = "${odometerKm} km",
        badgeColor = AutomotiveColors.CyanAccent,
        onDismiss = onDismiss
    ) {
        // 1. Controle de Odômetro Manual (alvos de toque amplos)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AJUSTE DE QUILOMETRAGEM",
                style = AutomotiveTypography.LabelSmall,
                color = AutomotiveColors.TextSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                        .background(AutomotiveColors.CyanAccent.copy(alpha = 0.15f))
                        .clickable { onAdjustOdometer(-100) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(text = "−100 km", style = AutomotiveTypography.LabelSmall, color = AutomotiveColors.CyanAccent)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                        .background(AutomotiveColors.CyanAccent.copy(alpha = 0.15f))
                        .clickable { onAdjustOdometer(100) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(text = "+100 km", style = AutomotiveTypography.LabelSmall, color = AutomotiveColors.CyanAccent)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                        .background(AutomotiveColors.CyanAccent.copy(alpha = 0.15f))
                        .clickable { onAdjustOdometer(1000) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(text = "+1.000 km", style = AutomotiveTypography.LabelSmall, color = AutomotiveColors.CyanAccent)
                }
            }
        }

        Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))

        // 2. Card "Onde Estacionei?"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                .background(AutomotiveColors.SurfaceVariant)
                .border(1.dp, AutomotiveColors.CyanAccent.copy(alpha = 0.3f), RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                .padding(AutomotiveSpacing.spacingMedium)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutomotiveIcon(
                        imageVector = Icons.Default.PinDrop,
                        contentDescription = "Localização",
                        tint = AutomotiveColors.CyanAccent,
                        size = 28.dp
                    )
                    Spacer(modifier = Modifier.width(AutomotiveSpacing.spacingSmall))
                    Column {
                        Text(
                            text = "Onde Estacionei o Celta?",
                            style = AutomotiveTypography.BodyMedium,
                            color = AutomotiveColors.TextPrimary
                        )
                        val timeStr = parkedLocation?.let {
                            SimpleDateFormat("dd/MM 'às' HH:mm", Locale.getDefault()).format(Date(it.timestamp))
                        } ?: "Salvo ao desligar o motor"
                        Text(
                            text = "Última parada: $timeStr",
                            style = AutomotiveTypography.BodySmall,
                            color = AutomotiveColors.TextSecondary
                        )
                    }
                }

                AutomotiveButton(
                    text = "Abrir no Maps",
                    icon = Icons.Default.Map,
                    onClick = { openMaps(context, parkedLocation) },
                    modifier = Modifier.height(44.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))

        Text(
            text = "ITENS DE REVISÃO PREVENTIVA",
            style = AutomotiveTypography.LabelSmall,
            color = AutomotiveColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingSmall))

        // 3. Lista de Itens de Manutenção
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.spacingSmall)
        ) {
            items.forEach { item ->
                MaintenanceRow(item, onReset = { onResetItem(item.id) })
            }
        }
    }
}

@Composable
private fun MaintenanceRow(item: MaintenanceItem, onReset: () -> Unit) {
    val barColor = when {
        item.isOverdue -> AutomotiveColors.Error
        item.isDueSoon -> AutomotiveColors.Warning
        else -> AutomotiveColors.Success
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
            .background(AutomotiveColors.BackgroundSecondary)
            .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(AutomotiveSpacing.radiusMedium))
            .padding(AutomotiveSpacing.spacingMedium)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = item.iconEmoji, style = AutomotiveTypography.TitleMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.name,
                        style = AutomotiveTypography.BodyMedium,
                        color = AutomotiveColors.TextPrimary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (item.isOverdue) "VENCIDO!" else "Faltam ${item.remainingKm} km",
                        style = AutomotiveTypography.LabelSmall,
                        color = barColor
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                            .background(AutomotiveColors.CyanAccent.copy(alpha = 0.15f))
                            .clickable { onReset() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Reset",
                            style = AutomotiveTypography.LabelSmall,
                            color = AutomotiveColors.CyanAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(AutomotiveColors.SurfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(item.progress.coerceIn(0f, 1f))
                        .height(6.dp)
                        .background(barColor)
                )
            }
        }
    }
}

private fun openMaps(context: Context, location: ParkedLocation?) {
    val lat = location?.latitude ?: -3.1190
    val lng = location?.longitude ?: -60.0217
    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(Celta+Estacionado)")
    val intent = Intent(Intent.ACTION_VIEW, uri)
    intent.setPackage("com.google.android.apps.maps")
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }
}
