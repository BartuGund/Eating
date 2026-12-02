package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = TerracottaOnPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = TerracottaOnContainer,
    secondary = OliveSecondary,
    onSecondary = OliveOnSecondary,
    secondaryContainer = OliveContainer,
    onSecondaryContainer = OliveOnContainer,
    tertiary = SaffronTertiary,
    onTertiary = SaffronOnTertiary,
    tertiaryContainer = SaffronContainer,
    onTertiaryContainer = SaffronOnContainer,
    background = CreamBackground,
    onBackground = EspressoText,
    surface = WarmSurface,
    onSurface = EspressoText,
    surfaceVariant = AlmondSurfaceVariant,
    onSurfaceVariant = MutedCocoaText,
    outline = WarmOutline,
    error = ErrorCrimson
)

private val DarkColors = darkColorScheme(
    primary = DarkTerracottaPrimary,
    onPrimary = DarkTerracottaOnPrimary,
    primaryContainer = DarkTerracottaContainer,
    onPrimaryContainer = DarkTerracottaOnContainer,
    secondary = DarkOliveSecondary,
    onSecondary = DarkOliveOnSecondary,
    secondaryContainer = DarkOliveContainer,
    onSecondaryContainer = DarkOliveOnContainer,
    tertiary = DarkSaffronTertiary,
    onTertiary = DarkSaffronOnTertiary,
    tertiaryContainer = DarkSaffronContainer,
    onTertiaryContainer = DarkSaffronOnContainer,
    background = CastIronBackground,
    onBackground = CreamOnDark,
    surface = CastIronSurface,
    onSurface = CreamOnDark,
    surfaceVariant = CastIronSurfaceVariant,
    onSurfaceVariant = MutedSandOnDark,
    outline = DarkOutline
)

private val MutfakShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MutfakTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MutfakTypography,
        shapes = MutfakShapes,
        content = content
    )
}
