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

private val HeartCareLightScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealPrimaryLight,
    onPrimaryContainer = TealPrimaryDark,
    secondary = SkySecondary,
    onSecondary = Color.White,
    secondaryContainer = SkyContainer,
    onSecondaryContainer = InkPrimary,
    tertiary = MintTertiary,
    onTertiary = Color.White,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = TealPrimaryDark,
    background = BackgroundIce,
    onBackground = InkPrimary,
    surface = SurfacePure,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceCardAlt,
    onSurfaceVariant = InkSecondary,
    outline = SurfaceOutline,
    outlineVariant = SurfaceOutlineSubtle,
    error = RiskHigh,
    onError = Color.White,
    errorContainer = RiskHighContainer,
    onErrorContainer = Color(0xFF6B141A)
)

private val HeartCareDarkScheme = darkColorScheme(
    primary = TealDarkPrimary,
    onPrimary = Color(0xFF052E37),
    primaryContainer = Color(0xFF0E4958),
    onPrimaryContainer = TealPrimaryLight,
    secondary = SkyDarkSecondary,
    onSecondary = Color(0xFF062C44),
    secondaryContainer = Color(0xFF124361),
    onSecondaryContainer = SkyContainer,
    tertiary = Color(0xFF56D1BD),
    onTertiary = Color(0xFF05312B),
    tertiaryContainer = Color(0xFF0B4E44),
    onTertiaryContainer = MintContainer,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceAlt,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F3542),
    error = Color(0xFFFF8990),
    onError = Color(0xFF5F0A12),
    errorContainer = Color(0xFF641A21),
    onErrorContainer = RiskHighContainer
)

val HeartCareShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HeartCareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HeartCareDarkScheme else HeartCareLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = HeartCareTypography,
        shapes = HeartCareShapes,
        content = content
    )
}
