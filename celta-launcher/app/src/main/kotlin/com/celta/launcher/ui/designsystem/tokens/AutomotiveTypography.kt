package com.celta.launcher.ui.designsystem.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
object AutomotiveTypography {
    // Widescreen / Padrão
    val SpeedometerStandard = TextStyle(
        fontSize = 86.sp,
        fontWeight = FontWeight.Black,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )
    val SpeedometerCompact = TextStyle(
        fontSize = 44.sp,
        fontWeight = FontWeight.Black,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )

    val TachometerStandard = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )
    val TachometerCompact = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )

    val MetricValue = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )
    val MetricValueCompact = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )

    val MetricUnit = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextSecondary
    )
    val MetricUnitCompact = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextSecondary
    )

    val TitleMedium = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )
    val TitleSmall = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )

    val BodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )
    val BodySmall = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextSecondary
    )
    val BodyExtraSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextSecondary
    )

    val LabelLarge = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )
    val LabelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextSecondary
    )

    val DockLabel = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FontFamily.SansSerif,
        color = AutomotiveColors.TextPrimary
    )
}
