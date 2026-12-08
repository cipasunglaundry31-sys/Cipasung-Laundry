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

private val PosLightColorScheme = lightColorScheme(
    primary = BrandMagenta,
    onPrimary = Color.White,
    primaryContainer = BrandMagentaSoft,
    onPrimaryContainer = BrandMagentaDark,
    secondary = PosInfo,
    onSecondary = Color.White,
    secondaryContainer = PosInfoSoft,
    onSecondaryContainer = PosInfo,
    tertiary = PosSuccess,
    onTertiary = Color.White,
    tertiaryContainer = PosSuccessSoft,
    onTertiaryContainer = PosSuccess,
    background = PosBackground,
    onBackground = PosTextPrimary,
    surface = PosSurface,
    onSurface = PosTextPrimary,
    surfaceVariant = PosSurfaceVariant,
    onSurfaceVariant = PosTextSecondary,
    outline = PosBorder,
    outlineVariant = PosDivider,
    error = PosError,
    onError = Color.White,
    errorContainer = PosErrorSoft,
    onErrorContainer = PosError
)

private val PosDarkColorScheme = darkColorScheme(
    primary = BrandMagenta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A1026),
    onPrimaryContainer = BrandMagentaSoft,
    secondary = Color(0xFF60A5FA),
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFF87171),
    onError = DarkBackground
)

val PosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KasirLaundryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PosDarkColorScheme else PosLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PosShapes,
        content = content
    )
}
