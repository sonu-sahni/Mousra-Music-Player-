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
import com.example.domain.model.ThemeMode

private val AuraDarkColorScheme = darkColorScheme(
    primary = AuraCoral,
    onPrimary = Color(0xFF1F0904),
    primaryContainer = AuraCoralContainer,
    onPrimaryContainer = AuraCoralLightText,
    secondary = AuraTeal,
    onSecondary = Color(0xFF04201C),
    secondaryContainer = AuraTealContainer,
    onSecondaryContainer = AuraTealLightText,
    tertiary = AuraAmber,
    onTertiary = Color(0xFF241900),
    tertiaryContainer = AuraAmberContainer,
    onTertiaryContainer = AuraAmberLightText,
    background = ObsidianBackground,
    onBackground = InkPrimaryDark,
    surface = ObsidianSurface,
    onSurface = InkPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = InkSecondaryDark,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle
)

private val AuraLightColorScheme = lightColorScheme(
    primary = AuraCoralDeep,
    onPrimary = Color.White,
    primaryContainer = AuraCoralTint,
    onPrimaryContainer = Color(0xFF421105),
    secondary = AuraTealDeep,
    onSecondary = Color.White,
    secondaryContainer = AuraTealTint,
    onSecondaryContainer = Color(0xFF042B24),
    tertiary = AuraAmberDeep,
    onTertiary = Color.White,
    tertiaryContainer = AuraAmberTint,
    onTertiaryContainer = Color(0xFF362200),
    background = AlabasterBackground,
    onBackground = InkPrimaryLight,
    surface = AlabasterSurface,
    onSurface = InkPrimaryLight,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = InkSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = AlabasterSurfaceLow,
    surfaceContainer = AlabasterSurface,
    surfaceContainerHigh = AlabasterSurfaceHigh,
    surfaceContainerHighest = AlabasterOutlineSubtle,
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutlineSubtle
)

val AuraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AuraBeatTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (darkTheme) AuraDarkColorScheme else AuraLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuraBeatTypography,
        shapes = AuraShapes,
        content = content
    )
}
