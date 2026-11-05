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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.celta.launcher.model.DtcFault
import com.celta.launcher.model.DtcSeverity

@Composable
fun DtcScannerDialog(
    faults: List<DtcFault>,
    onClearFaults: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .width(620.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF141720))
                .border(1.dp, Color(0xFF2B3342), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "⚡", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SCANNER DE INJEÇÃO (DTC)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }

                    Text(
                        text = if (faults.isEmpty()) "0 FALHAS" else "${faults.size} CÓDIGO(S)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (faults.isEmpty()) Color(0xFF00E676) else Color(0xFFFF1744),
                        modifier = Modifier
                            .background(if (faults.isEmpty()) Color(0x2200E676) else Color(0x22FF1744), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (faults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF181C26)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "✅", fontSize = 32.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nenhuma falha ativa na injeção!",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E676)
                            )
                            Text(
                                text = "ECU operando dentro dos parâmetros de fábrica.",
                                fontSize = 11.sp,
                                color = Color(0xFF8E99A8)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.height(180.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(faults) { fault ->
                            DtcFaultItem(fault)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Fechar")
                    }
                    if (faults.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onClearFaults,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744))
                        ) {
                            Text("Apagar Falhas (Modo 04)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DtcFaultItem(fault: DtcFault) {
    val severityColor = when (fault.severity) {
        DtcSeverity.CRITICAL -> Color(0xFFFF1744)
        DtcSeverity.MODERATE -> Color(0xFFFF9100)
        DtcSeverity.LIGHT -> Color(0xFF00E5FF)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF191E2A))
            .border(1.dp, severityColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fault.code,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = severityColor
                )
                Text(
                    text = fault.severity.label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = severityColor
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = fault.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "• Sintoma: ${fault.description}",
                fontSize = 11.sp,
                color = Color(0xFFBAC5D4)
            )
            Text(
                text = "• Causa provável: ${fault.probableCause}",
                fontSize = 11.sp,
                color = Color(0xFFFFD600)
            )
        }
    }
}
