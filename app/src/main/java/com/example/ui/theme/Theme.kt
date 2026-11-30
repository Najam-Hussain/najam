package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NajamDarkColorScheme = darkColorScheme(
    primary = ChalkWhite,
    onPrimary = ObsidianBlack,
    primaryContainer = ElevatedZinc,
    onPrimaryContainer = ChalkWhite,
    secondary = MistGrey,
    onSecondary = ObsidianBlack,
    secondaryContainer = GraphiteCard,
    onSecondaryContainer = MistGrey,
    tertiary = SaleCrimson,
    onTertiary = ChalkWhite,
    background = ObsidianBlack,
    onBackground = ChalkWhite,
    surface = CarbonSurface,
    onSurface = ChalkWhite,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = AshGrey,
    outline = SubtleBorderDark,
    outlineVariant = ElevatedZinc,
    error = SaleCrimson,
    onError = ChalkWhite
)

private val NajamLightColorScheme = lightColorScheme(
    primary = ObsidianBlack,
    onPrimary = ChalkWhite,
    primaryContainer = SoftPaper,
    onPrimaryContainer = ObsidianBlack,
    secondary = CharcoalText,
    onSecondary = ChalkWhite,
    secondaryContainer = LightCard,
    onSecondaryContainer = CharcoalText,
    tertiary = SaleCrimson,
    onTertiary = ChalkWhite,
    background = SoftPaper,
    onBackground = ObsidianBlack,
    surface = LightCard,
    onSurface = ObsidianBlack,
    surfaceVariant = SoftPaper,
    onSurfaceVariant = AshGrey,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = SaleCrimson,
    onError = ChalkWhite
)

val NajamShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun NajamTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NajamDarkColorScheme else NajamLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = NajamTypography,
        shapes = NajamShapes,
        content = content
    )
}
