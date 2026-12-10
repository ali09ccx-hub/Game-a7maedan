package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KushDarkColorScheme = darkColorScheme(
    primary = KushGold,
    onPrimary = KushObsidian,
    primaryContainer = KushAmber,
    onPrimaryContainer = KushObsidian,
    secondary = KushNileCyan,
    onSecondary = KushObsidian,
    secondaryContainer = KushNileBlue,
    onSecondaryContainer = KushLightText,
    tertiary = KushCrimson,
    onTertiary = KushLightText,
    background = KushObsidian,
    onBackground = KushLightText,
    surface = KushDeepPlum,
    onSurface = KushLightText,
    surfaceVariant = KushCardSurface,
    onSurfaceVariant = KushMutedText,
    outline = KushCardBorder,
    error = KushCrimson,
    onError = KushLightText
)

val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun KushLegendTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KushDarkColorScheme,
        typography = KushTypography,
        shapes = PixelShapes,
        content = content
    )
}
