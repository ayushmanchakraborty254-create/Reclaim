package app.reclaim.focus.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object ReClaimColors {
    val Bg = Color(0xFF060806)
    val BgAmbientTop = Color(0xFF121C11)
    val Surface = Color(0xFF121512)
    val SurfaceElevated = Color(0xFF1A1E1A)
    val SurfacePill = Color(0xFF0E110E)
    val Border = Color(0xFF262B26)
    val BorderDashed = Color(0xFF303630)
    val BorderInput = Color(0xFF596359)

    val Text = Color(0xFFF5F7F5)
    val TextMuted = Color(0xFFA6B0A6)

    val CtaBg = Color(0xFFFFFFFF)
    val CtaText = Color(0xFF0B0E0B)

    val Accent = Color(0xFF8CE06C)
    val AccentMuted = Color(0xFF23361D)
    val OnAccent = Color(0xFF0B1608)

    val ProBg = Color(0xFFF2C94C)
    val ProText = Color(0xFF171306)
    val PromoSurface = Color(0xFF2E250B)
    val PromoText = Color(0xFFF7E7B4)

    val UsageProductive = Color(0xFF8CE06C)
    val UsageDistracting = Color(0xFFF2994A)
    val UsageTrack = Color(0xFF2A2F2A)

    val Danger = Color(0xFFFF6B6B)
}

object ReClaimRadius {
    val Sm = 10.dp
    val Md = 16.dp
    val Lg = 24.dp
    val Pill = 999.dp
}

private val ReClaimColorScheme = darkColorScheme(
    primary = ReClaimColors.Accent,
    onPrimary = ReClaimColors.OnAccent,
    background = ReClaimColors.Bg,
    onBackground = ReClaimColors.Text,
    surface = ReClaimColors.Surface,
    onSurface = ReClaimColors.Text,
    surfaceVariant = ReClaimColors.SurfaceElevated,
    onSurfaceVariant = ReClaimColors.TextMuted,
    outline = ReClaimColors.Border,
    error = ReClaimColors.Danger
)

@Composable
fun ReClaimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReClaimColorScheme,
        content = content
    )
}
