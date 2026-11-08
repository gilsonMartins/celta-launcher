package com.celta.launcher.ui.designsystem.atoms

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors

@Composable
fun CircularGaugeArc(
    progress: Float,
    modifier: Modifier = Modifier,
    startAngle: Float = 150f,
    sweepAngle: Float = 240f,
    trackColor: Color = AutomotiveColors.SurfaceVariant,
    progressColor: Color = AutomotiveColors.Mint,
    strokeWidth: Dp = 10.dp
) {
    val clampedProgress = progress.coerceIn(0f, 1f)

    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val arcStroke = Stroke(width = strokePx, cap = StrokeCap.Round)

        // Arco de fundo (Track)
        drawArc(
            color = trackColor,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            style = arcStroke
        )

        // Arco de progresso ativo
        if (clampedProgress > 0f) {
            drawArc(
                color = progressColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle * clampedProgress,
                useCenter = false,
                style = arcStroke
            )
        }
    }
}
