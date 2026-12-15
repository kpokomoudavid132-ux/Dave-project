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

private val KpcLightColorScheme = lightColorScheme(
    primary = KpcNavyPrimary,
    onPrimary = Color.White,
    primaryContainer = KpcNavySoft,
    onPrimaryContainer = KpcNavyDeep,
    secondary = KpcGoldRich,
    onSecondary = Color.White,
    secondaryContainer = KpcGoldContainer,
    onSecondaryContainer = KpcGoldContainerDark,
    tertiary = KpcSuccess,
    onTertiary = Color.White,
    tertiaryContainer = KpcSuccessLight,
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = KpcDanger,
    onError = Color.White,
    errorContainer = KpcDangerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val KpcDarkColorScheme = darkColorScheme(
    primary = KpcGoldBright,
    onPrimary = KpcNavyDeep,
    primaryContainer = KpcNavyMedium,
    onPrimaryContainer = Color.White,
    secondary = KpcGoldAccent,
    onSecondary = KpcNavyDeep,
    secondaryContainer = KpcGoldContainerDark,
    onSecondaryContainer = KpcGoldContainer,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = KpcSuccessLight,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = KpcDangerLight
)

val KpcShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KpcConnectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KpcDarkColorScheme else KpcLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KpcTypography,
        shapes = KpcShapes,
        content = content
    )
}
