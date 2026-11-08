package com.celta.launcher.ui.designsystem.atoms

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors

/**
 * Átomo gráfico de linhas guia de manobra para a câmera de ré.
 * Desenha traçados dinâmicos com perspectiva de profundidade veicular:
 * - Faixa Vermelha: Parada Crítica (0.4m)
 * - Faixa Amarela: Zona de Manobra (1.0m)
 * - Faixa Verde: Zona Livre (2.5m - 3.0m)
 *
 * Em total conformidade com a Regra Constitucional 03: zero alocações dentro do onDraw,
 * reutilizando primitivas de desenho vetorial.
 */
@Composable
fun DistanceGuideLines(
    modifier: Modifier = Modifier,
    steeringAngleDegree: Float = 0f,
    showGuides: Boolean = true
) {
    if (!showGuides) return

    val greenColor = AutomotiveColors.Success
    val yellowColor = AutomotiveColors.Warning
    val redColor = AutomotiveColors.Error
    val guideLineWidth = 5f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Ponto de fuga e largura da base
        val topY = h * 0.42f
        val bottomY = h * 0.92f

        val baseWidth = w * 0.65f
        val topWidth = w * 0.32f

        val centerX = w * 0.5f
        val curveOffset = (steeringAngleDegree / 35f).coerceIn(-1f, 1f) * (w * 0.08f)

        // Coordenadas das laterais esquerda e direita
        val leftBottom = Offset(centerX - baseWidth / 2f, bottomY)
        val rightBottom = Offset(centerX + baseWidth / 2f, bottomY)

        val leftTop = Offset(centerX - topWidth / 2f + curveOffset, topY)
        val rightTop = Offset(centerX + topWidth / 2f + curveOffset, topY)

        // Divisão de zonas de distância (interpoladas)
        // Zona Vermelha: 80% a 100% da altura do trapézio (fundo da tela)
        val redY = bottomY - (bottomY - topY) * 0.22f
        val redLeft = Offset(
            leftBottom.x + (leftTop.x - leftBottom.x) * 0.22f,
            redY
        )
        val redRight = Offset(
            rightBottom.x + (rightTop.x - rightBottom.x) * 0.22f,
            redY
        )

        // Zona Amarela: 45% a 78% do trapézio
        val yellowY = bottomY - (bottomY - topY) * 0.55f
        val yellowLeft = Offset(
            leftBottom.x + (leftTop.x - leftBottom.x) * 0.55f,
            yellowY
        )
        val yellowRight = Offset(
            rightBottom.x + (rightTop.x - rightBottom.x) * 0.55f,
            yellowY
        )

        // 1. Linhas Laterais - Segmento Vermelho (0m a 0.4m)
        drawLine(
            color = redColor,
            start = leftBottom,
            end = redLeft,
            strokeWidth = guideLineWidth * 1.5f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = redColor,
            start = rightBottom,
            end = redRight,
            strokeWidth = guideLineWidth * 1.5f,
            cap = StrokeCap.Round
        )

        // Traço horizontal vermelho (Limite de colisão: 0.4m)
        drawLine(
            color = redColor,
            start = redLeft,
            end = redRight,
            strokeWidth = guideLineWidth * 1.8f,
            cap = StrokeCap.Round
        )

        // 2. Linhas Laterais - Segmento Amarelo (0.4m a 1.0m)
        drawLine(
            color = yellowColor,
            start = redLeft,
            end = yellowLeft,
            strokeWidth = guideLineWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = yellowColor,
            start = redRight,
            end = yellowRight,
            strokeWidth = guideLineWidth,
            cap = StrokeCap.Round
        )

        // Traço horizontal amarelo (Atenção: 1.0m)
        drawLine(
            color = yellowColor,
            start = yellowLeft,
            end = yellowRight,
            strokeWidth = guideLineWidth,
            cap = StrokeCap.Round
        )

        // 3. Linhas Laterais - Segmento Verde (1.0m a 3.0m)
        drawLine(
            color = greenColor,
            start = yellowLeft,
            end = leftTop,
            strokeWidth = guideLineWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = greenColor,
            start = yellowRight,
            end = rightTop,
            strokeWidth = guideLineWidth,
            cap = StrokeCap.Round
        )

        // Traço horizontal verde (Área Livre: 2.5m)
        drawLine(
            color = greenColor,
            start = leftTop,
            end = rightTop,
            strokeWidth = guideLineWidth,
            cap = StrokeCap.Round
        )

        // Marcadores de pontas exteriores das faixas
        val tickLength = 16f
        drawLine(redColor, redLeft, Offset(redLeft.x - tickLength, redLeft.y), guideLineWidth)
        drawLine(redColor, redRight, Offset(redRight.x + tickLength, redRight.y), guideLineWidth)
        drawLine(yellowColor, yellowLeft, Offset(yellowLeft.x - tickLength, yellowLeft.y), guideLineWidth)
        drawLine(yellowColor, yellowRight, Offset(yellowRight.x + tickLength, yellowRight.y), guideLineWidth)
        drawLine(greenColor, leftTop, Offset(leftTop.x - tickLength, leftTop.y), guideLineWidth)
        drawLine(greenColor, rightTop, Offset(rightTop.x + tickLength, rightTop.y), guideLineWidth)
    }
}
