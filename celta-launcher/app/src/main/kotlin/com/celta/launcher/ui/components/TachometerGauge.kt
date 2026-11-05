package com.celta.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TachometerGauge(
    rpm: Float,
    throttlePercent: Float = 0f,
    maxRpm: Float = 7000f,
    modifier: Modifier = Modifier
) {
    val animatedRpm by animateFloatAsState(
        targetValue = rpm.coerceIn(0f, maxRpm),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "rpmAnimation"
    )

    val isRedline = animatedRpm >= 5600f
    val progress = (animatedRpm / maxRpm).coerceIn(0f, 1f)

    // Coluna Esquerda Compacta: RPM menor e mais limpo (142.dp de arco) + barra de TPS integrada
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF11151E))
            .border(1.dp, Color(0xFF1F2737), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "ROTAÇÃO MOTOR",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF8E99A8),
            letterSpacing = 0.8.sp
        )

        Box(
            modifier = Modifier.size(138.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 12.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val radius = diameter / 2f
                val arcSize = Size(diameter, diameter)
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)

                val startAngle = 135f
                val sweepTotal = 270f

                // 1. Trilho escuro
                drawArc(
                    color = Color(0xFF1B2230),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // 2. Redline (5600 a 7000 RPM)
                val redlineStartFraction = 5600f / maxRpm
                val redlineSweep = sweepTotal * (1f - redlineStartFraction)
                drawArc(
                    color = Color(0x55FF3D00),
                    startAngle = startAngle + (sweepTotal * redlineStartFraction),
                    sweepAngle = redlineSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth * 0.9f, cap = StrokeCap.Round)
                )

                // 3. Arco ativo
                val activeColor = if (isRedline) Color(0xFFFF3D00) else Color(0xFF00E5FF)
                val brush = Brush.sweepGradient(
                    0.0f to Color(0xFF00B0FF),
                    0.65f to Color(0xFF00E5FF),
                    0.82f to Color(0xFFFF9100),
                    1.0f to Color(0xFFFF1744)
                )

                drawArc(
                    brush = brush,
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // 4. Ponteiro luminoso
                val needleAngleRad = Math.toRadians((startAngle + (sweepTotal * progress)).toDouble())
                val center = Offset(size.width / 2f, size.height / 2f)
                val needleEnd = Offset(
                    x = (center.x + (radius - 2.dp.toPx()) * cos(needleAngleRad)).toFloat(),
                    y = (center.y + (radius - 2.dp.toPx()) * sin(needleAngleRad)).toFloat()
                )

                drawCircle(
                    color = activeColor,
                    radius = 6.dp.toPx(),
                    center = needleEnd
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = (animatedRpm.toInt() / 10 * 10).toString(),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = if (isRedline) Color(0xFFFF3D00) else Color.White
                )
                Text(
                    text = "RPM",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00E5FF)
                )
            }
        }

        // Barra inferior limpa de Acelerador (TPS)
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Acelerador", fontSize = 9.5.sp, color = Color(0xFF8E99A8))
                Text(
                    "${throttlePercent.toInt()}%",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1E2636))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((throttlePercent / 100f).coerceIn(0f, 1f))
                        .height(5.dp)
                        .background(Color(0xFF00E5FF))
                )
            }
        }
    }
}
