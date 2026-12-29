package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PrSocialSemanticColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val subtleSurface: Color
)

private val DarkSemanticColors = PrSocialSemanticColors(
    success = Emerald500,
    successContainer = Emerald900,
    warning = Amber500,
    warningContainer = Amber900,
    info = Sky500,
    infoContainer = Sky900,
    cardBorder = Graphite650,
    subtleSurface = Graphite850
)

private val LightSemanticColors = PrSocialSemanticColors(
    success = Emerald700,
    successContainer = Emerald50,
    warning = Amber700,
    warningContainer = Amber50,
    info = Sky700,
    infoContainer = Sky50,
    cardBorder = LightOutline,
    subtleSurface = LightSurfaceContainer
)

val LocalPrSocialColors = staticCompositionLocalOf { DarkSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = Crimson500,
    onPrimary = Color.White,
    primaryContainer = Crimson900,
    onPrimaryContainer = Crimson200,
    secondary = Violet500,
    onSecondary = Color.White,
    secondaryContainer = Violet900,
    onSecondaryContainer = Violet300,
    tertiary = Sky500,
    onTertiary = Graphite950,
    tertiaryContainer = Sky900,
    onTertiaryContainer = Sky50,
    background = Graphite950,
    onBackground = Graphite100,
    surface = Graphite900,
    onSurface = Graphite100,
    surfaceVariant = Graphite800,
    onSurfaceVariant = Graphite300,
    surfaceContainerLowest = Graphite950,
    surfaceContainerLow = Graphite900,
    surfaceContainer = Graphite850,
    surfaceContainerHigh = Graphite800,
    surfaceContainerHighest = Graphite750,
    outline = Graphite650,
    outlineVariant = Graphite750,
    error = Crimson400,
    onError = Color.White,
    errorContainer = Crimson900,
    onErrorContainer = Crimson200
)

private val LightColorScheme = lightColorScheme(
    primary = Crimson600,
    onPrimary = Color.White,
    primaryContainer = Crimson50,
    onPrimaryContainer = Crimson600,
    secondary = Violet700,
    onSecondary = Color.White,
    secondaryContainer = Violet50,
    onSecondaryContainer = Violet700,
    tertiary = Sky700,
    onTertiary = Color.White,
    tertiaryContainer = Sky50,
    onTertiaryContainer = Sky700,
    background = Graphite50,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFD9DFEC),
    outline = LightOutline,
    outlineVariant = Color(0xFFE3E7F0),
    error = Crimson600,
    onError = Color.White,
    errorContainer = Crimson50,
    onErrorContainer = Crimson600
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

enum class AppThemeMode(val label: String) {
    DARK("Dark Graphite"),
    LIGHT("Light Graphite"),
    SYSTEM("Follow System")
}

@Composable
fun PrSocialTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val semanticColors = if (useDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalPrSocialColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object PrSocialThemeTokens {
    val semantic: PrSocialSemanticColors
        @Composable get() = LocalPrSocialColors.current
}
