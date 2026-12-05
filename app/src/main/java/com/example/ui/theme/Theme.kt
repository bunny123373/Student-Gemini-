package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BaluLightColorScheme = lightColorScheme(
    primary = GeminiBlueLight,
    onPrimary = Color.White,
    primaryContainer = GeminiBlueContainerLight,
    onPrimaryContainer = Color(0xFF041E49),
    secondary = LightTextSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceSubtle,
    onSecondaryContainer = LightTextPrimary,
    tertiary = GeminiIndigoAccent,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceSubtle,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightSurfaceElevated,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceSubtle,
    surfaceContainerHighest = LightBorder,
    outline = LightBorderStrong,
    outlineVariant = LightBorder,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedContainer,
    onErrorContainer = ErrorRed
)

private val BaluDarkColorScheme = darkColorScheme(
    primary = GeminiBlueDark,
    onPrimary = Color(0xFF062E6F),
    primaryContainer = GeminiBlueContainerDark,
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = DarkTextSecondary,
    onSecondary = Color(0xFF131314),
    secondaryContainer = DarkSurfaceSubtle,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = Color(0xFFC5B4FF),
    onTertiary = Color(0xFF1E1B4B),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceSubtle,
    surfaceContainerHighest = DarkBorderStrong,
    outline = DarkBorderStrong,
    outlineVariant = DarkBorder,
    error = DarkErrorRed,
    onError = Color(0xFF4B1917),
    errorContainer = DarkErrorContainer,
    onErrorContainer = Color(0xFFFAD2CF)
)

val BaluShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BaluToolsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BaluDarkColorScheme else BaluLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BaluTypography,
        shapes = BaluShapes,
        content = content
    )
}
