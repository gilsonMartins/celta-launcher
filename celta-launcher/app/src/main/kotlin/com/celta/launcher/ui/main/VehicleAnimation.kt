package com.celta.launcher.ui.main

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.airbnb.lottie.compose.*
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
internal fun VehicleAnimation(moving: Boolean, modifier: Modifier = Modifier) {
    // The legacy Lottie also has the old car baked into its background.
    if (!moving) {
        Spacer(modifier)
        return
    }

    var hour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LaunchedEffect(Unit) {
        while (true) {
            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            delay(60_000L)
        }
    }
    val period = when (hour) {
        in 6..11 -> "manha"
        in 12..17 -> "tarde"
        else -> "noite"
    }
    val composition by rememberLottieComposition(
        spec = LottieCompositionSpec.Asset("vehicle_lottie/$period.json"),
        imageAssetsFolder = "vehicle_lottie/"
    )
    val progress by animateLottieCompositionAsState(
        composition, iterations = LottieConstants.IterateForever
    )
    LottieAnimation(composition, progress = { progress },
        modifier = modifier, contentScale = ContentScale.Crop)
}
