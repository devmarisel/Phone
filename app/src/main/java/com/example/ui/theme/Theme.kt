package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ColorBorderSubtleDark = androidx.compose.ui.graphics.Color(0xFF1F2D47)

private val DreamXIColorScheme = darkColorScheme(
    primary = TurfEmerald,
    onPrimary = StadiumVoid,
    primaryContainer = TurfEmeraldDark,
    onPrimaryContainer = CrispWhite,
    secondary = ChampionGold,
    onSecondary = StadiumVoid,
    secondaryContainer = CardElevated,
    onSecondaryContainer = ChampionGoldSoft,
    tertiary = BroadcastCyan,
    onTertiary = StadiumVoid,
    background = StadiumVoid,
    onBackground = CrispWhite,
    surface = PitchSlate,
    onSurface = CrispWhite,
    surfaceVariant = DugoutSurface,
    onSurfaceVariant = MutedSteel,
    surfaceContainerHigh = CardElevated,
    surfaceContainer = DugoutSurface,
    surfaceContainerLow = PitchSlate,
    outline = BorderSubtle,
    outlineVariant = ColorBorderSubtleDark,
    error = DangerRed,
    onError = CrispWhite,
)

val DreamXIShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DreamXITheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = DreamXIColorScheme,
        typography = DreamXITypography,
        shapes = DreamXIShapes,
        content = content,
    )
}
