package app.reclaim.focus.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import app.reclaim.focus.R
import app.reclaim.focus.data.FocusTheme

/**
 * Photorealistic 9:16 mobile wallpapers for Active Focus sessions
 * with subtle dark vignette scrim so timer numerals stay razor-sharp.
 * All artwork generated fresh for ReClaim — zero copyrighted assets.
 */
@Composable
fun FocusThemeBackground(
    theme: FocusTheme,
    modifier: Modifier = Modifier
) {
    val drawableRes = when (theme) {
        FocusTheme.AURORA -> R.drawable.theme_aurora
        FocusTheme.MIDNIGHT_FOREST -> R.drawable.theme_midnight_forest
        FocusTheme.DEEP_OCEAN -> R.drawable.theme_deep_ocean
        FocusTheme.RAINY_WINDOW -> R.drawable.theme_rainy_window
        FocusTheme.COSMIC_NEBULA -> R.drawable.theme_cosmic_nebula
        FocusTheme.WARM_EMBER -> R.drawable.theme_warm_ember
        FocusTheme.OLED_MINIMAL -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050705))
    ) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = "${theme.label} theme background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle atmospheric vignette for high-contrast timer readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.22f),
                            0.5f to Color.Black.copy(alpha = 0.14f),
                            1f to Color.Black.copy(alpha = 0.42f)
                        )
                    )
            )
        } else {
            // Pure OLED Minimal theme
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF10190F), Color(0xFF050705))
                        )
                    )
            )
        }
    }
}
