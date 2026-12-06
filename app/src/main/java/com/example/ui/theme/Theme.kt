package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemePreference

private val EndoDarkColorScheme = darkColorScheme(
    primary = LavenderPrimary,
    onPrimary = Color(0xFF1A0F2E),
    primaryContainer = LavenderSoftContainerDark,
    onPrimaryContainer = Color(0xFFEBDFFF),
    secondary = CoralSecondary,
    onSecondary = Color(0xFF2E0D0D),
    secondaryContainer = CoralSoftContainerDark,
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = SageTertiary,
    onTertiary = Color(0xFF0A2926),
    tertiaryContainer = SageSoftContainerDark,
    onTertiaryContainer = Color(0xFFCCFAF5),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF2D273B),
    error = CoralSecondary,
    onError = Color(0xFF2E0D0D)
)

private val EndoLightColorScheme = lightColorScheme(
    primary = LavenderDeep,
    onPrimary = Color.White,
    primaryContainer = LavenderSoftContainerLight,
    onPrimaryContainer = Color(0xFF2B135E),
    secondary = CoralDeep,
    onSecondary = Color.White,
    secondaryContainer = CoralSoftContainerLight,
    onSecondaryContainer = Color(0xFF4F1311),
    tertiary = SageDeep,
    onTertiary = Color.White,
    tertiaryContainer = SageSoftContainerLight,
    onTertiaryContainer = Color(0xFF0D3834),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceElevated,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE7DDF0),
    error = CoralDeep,
    onError = Color.White
)

val EndoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun EndoCareTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) EndoDarkColorScheme else EndoLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EndoTypography,
        shapes = EndoShapes,
        content = content
    )
}
