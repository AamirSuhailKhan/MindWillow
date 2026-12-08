package com.stillfocus.app.ui.premium

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PremiumLightScheme: ColorScheme = lightColorScheme(
    primary = PremiumColors.Evergreen,
    onPrimary = Color.White,
    primaryContainer = PremiumColors.Matcha,
    onPrimaryContainer = PremiumColors.EvergreenDeep,
    secondary = PremiumColors.Sage,
    onSecondary = Color.White,
    secondaryContainer = PremiumColors.MatchaSoft,
    onSecondaryContainer = PremiumColors.EvergreenDeep,
    tertiary = PremiumColors.Honey,
    onTertiary = PremiumColors.EvergreenDeep,
    tertiaryContainer = PremiumColors.HoneySoft,
    onTertiaryContainer = PremiumColors.EvergreenDeep,
    background = PremiumColors.Cream,
    onBackground = PremiumColors.EvergreenDeep,
    surface = PremiumColors.Ivory,
    onSurface = PremiumColors.EvergreenDeep,
    surfaceVariant = PremiumColors.Linen,
    onSurfaceVariant = PremiumColors.Muted,
    outline = PremiumColors.Stone,
    error = Color(0xFFBA1A1A)
)

private val PremiumDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFB3DAB0),
    onPrimary = PremiumColors.Night,
    primaryContainer = Color(0xFF234736),
    onPrimaryContainer = PremiumColors.Mist,
    secondary = PremiumColors.MutedMist,
    onSecondary = PremiumColors.Night,
    secondaryContainer = PremiumColors.NightElevated,
    onSecondaryContainer = PremiumColors.Mist,
    tertiary = Color(0xFFE8C483),
    onTertiary = PremiumColors.Night,
    tertiaryContainer = Color(0xFF3A2D1C),
    onTertiaryContainer = PremiumColors.Mist,
    background = PremiumColors.Night,
    onBackground = PremiumColors.Mist,
    surface = PremiumColors.NightSurface,
    onSurface = PremiumColors.Mist,
    surfaceVariant = PremiumColors.NightElevated,
    onSurfaceVariant = PremiumColors.MutedMist,
    outline = PremiumColors.NightBorder,
    error = Color(0xFFFFB4AB)
)

@Composable
fun MindWillowPremiumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    typography: Typography = MaterialTheme.typography,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) PremiumDarkScheme else PremiumLightScheme,
        typography = typography,
        content = content
    )
}
