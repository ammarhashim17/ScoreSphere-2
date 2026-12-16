package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val AppColorScheme = lightColorScheme(
    primary = ScoreSphereEmerald,
    onPrimary = Color.White,
    primaryContainer = ScoreSphereEmeraldMint,
    onPrimaryContainer = ScoreSphereEmeraldDark,
    secondary = ScoreSphereEmeraldLight,
    onSecondary = Color.White,
    secondaryContainer = ScoreSphereEmeraldMint,
    onSecondaryContainer = ScoreSphereEmeraldMintText,
    tertiary = FlareAmber,
    onTertiary = Color.White,
    background = SportCanvasBg,
    onBackground = TextDark,
    surface = SportCardBg,
    onSurface = TextDark,
    surfaceVariant = SportSurfaceElevated,
    onSurfaceVariant = TextMedium,
    outline = SportCardBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = AppColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color(0xFF0D4E38).toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ScoreSphereTypography,
        content = content
    )
}
