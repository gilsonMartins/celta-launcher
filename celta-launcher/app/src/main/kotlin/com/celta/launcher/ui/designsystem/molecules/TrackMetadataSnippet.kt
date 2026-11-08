package com.celta.launcher.ui.designsystem.molecules

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

@Composable
fun TrackMetadataSnippet(
    title: String,
    artist: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = if (compact) AutomotiveTypography.TitleSmall else AutomotiveTypography.TitleMedium,
            color = AutomotiveColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.basicMarquee()
        )
        Text(
            text = artist,
            style = if (compact) AutomotiveTypography.BodyExtraSmall else AutomotiveTypography.BodySmall,
            color = AutomotiveColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
