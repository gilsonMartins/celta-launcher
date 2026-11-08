package com.celta.launcher.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.celta.launcher.model.DtcFault
import com.celta.launcher.model.DtcSeverity
import com.celta.launcher.ui.designsystem.atoms.AutomotiveButton
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.templates.AutomotiveModalDialogTemplate
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

/**
 * Diálogo modal de leitura e limpeza de falhas OBD2 (DTC).
 * Refatorado com o template atômico veicular AutomotiveModalDialogTemplate.
 */
@Composable
fun DtcScannerDialog(
    faults: List<DtcFault>,
    onClearFaults: () -> Unit,
    onDismiss: () -> Unit
) {
    AutomotiveModalDialogTemplate(
        title = "Scanner de Injeção (DTC)",
        subtitle = "Protocolo OBD2 Modo 03 / 07 - ECU Delphi Multec",
        icon = Icons.Default.Warning,
        iconTint = if (faults.isEmpty()) AutomotiveColors.Success else AutomotiveColors.Error,
        badgeText = if (faults.isEmpty()) "0 FALHAS" else "${faults.size} CÓDIGO(S)",
        badgeColor = if (faults.isEmpty()) AutomotiveColors.Success else AutomotiveColors.Error,
        onDismiss = onDismiss,
        actions = {
            if (faults.isNotEmpty()) {
                AutomotiveButton(
                    text = "Apagar Falhas (Modo 04)",
                    icon = Icons.Default.Delete,
                    isWarning = true,
                    onClick = onClearFaults
                )
            }
        }
    ) {
        if (faults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AutomotiveSpacing.spacingLarge)
                    .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                    .background(AutomotiveColors.SurfaceVariant)
                    .padding(AutomotiveSpacing.spacingLarge),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AutomotiveIcon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Sem falhas",
                        tint = AutomotiveColors.Success,
                        size = 40.dp
                    )
                    Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingSmall))
                    Text(
                        text = "Nenhuma falha ativa na injeção!",
                        style = AutomotiveTypography.TitleMedium,
                        color = AutomotiveColors.Success
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ECU VHC-E operando perfeitamente dentro dos limites nominais.",
                        style = AutomotiveTypography.BodySmall,
                        color = AutomotiveColors.TextSecondary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.spacingSmall)
            ) {
                faults.forEach { fault ->
                    DtcFaultItem(fault)
                }
            }
        }
    }
}

@Composable
private fun DtcFaultItem(fault: DtcFault) {
    val severityColor = when (fault.severity) {
        DtcSeverity.CRITICAL -> AutomotiveColors.Error
        DtcSeverity.MODERATE -> AutomotiveColors.Warning
        DtcSeverity.LIGHT -> AutomotiveColors.CyanAccent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
            .background(AutomotiveColors.BackgroundSecondary)
            .border(1.dp, severityColor.copy(alpha = 0.4f), RoundedCornerShape(AutomotiveSpacing.radiusMedium))
            .padding(AutomotiveSpacing.spacingMedium)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fault.code,
                    style = AutomotiveTypography.TitleMedium,
                    fontFamily = FontFamily.Monospace,
                    color = severityColor
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                        .background(severityColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = fault.severity.label,
                        style = AutomotiveTypography.LabelSmall,
                        color = severityColor
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = fault.title,
                style = AutomotiveTypography.BodyMedium,
                color = AutomotiveColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• Sintoma: ${fault.description}",
                style = AutomotiveTypography.BodySmall,
                color = AutomotiveColors.TextSecondary
            )
            Text(
                text = "• Causa provável: ${fault.probableCause}",
                style = AutomotiveTypography.BodySmall,
                color = AutomotiveColors.Warning
            )
        }
    }
}
