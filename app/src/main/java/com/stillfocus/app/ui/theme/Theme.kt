package com.stillfocus.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ForestPrimary = Color(0xFF1E5641)
val SageAccent = Color(0xFF4D7759)
val MintContainer = Color(0xFFD4EBD0)
val WarmPaper = Color(0xFFF5F6F0)
val SageMist = Color(0xFFEDF2E8)
val PineInk = Color(0xFF16261E)
val MutedPine = Color(0xFF4E6256)
val AmberLeaf = Color(0xFFB47B38)
val SoftError = Color(0xFFBA3B3B)

val NightCanopy = Color(0xFF0C1713)
val NightSurface = Color(0xFF14251E)
val NightElevated = Color(0xFF1C3128)
val MoonlitMint = Color(0xFFAEE0AD)
val NightMintContainer = Color(0xFF234B3A)
val LanternGold = Color(0xFFE6B87A)

private val LightColors: ColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = Color(0xFF0F3325),
    secondary = SageAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFEBDC),
    onSecondaryContainer = Color(0xFF1E3727),
    tertiary = AmberLeaf,
    onTertiary = Color.White,
    background = WarmPaper,
    onBackground = PineInk,
    surface = Color.White,
    onSurface = PineInk,
    surfaceVariant = SageMist,
    onSurfaceVariant = MutedPine,
    outline = Color(0xFFC5D2C3),
    outlineVariant = Color(0xFFDCE5D9),
    error = SoftError
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = MoonlitMint,
    onPrimary = Color(0xFF0F3223),
    primaryContainer = NightMintContainer,
    onPrimaryContainer = Color(0xFFD6EED3),
    secondary = Color(0xFF8BC296),
    onSecondary = Color(0xFF102A1E),
    secondaryContainer = Color(0xFF213A2E),
    onSecondaryContainer = Color(0xFFCCE3CE),
    tertiary = LanternGold,
    onTertiary = Color(0xFF2F1D06),
    background = NightCanopy,
    onBackground = Color(0xFFE8F1E8),
    surface = NightSurface,
    onSurface = Color(0xFFE8F1E8),
    surfaceVariant = NightElevated,
    onSurfaceVariant = Color(0xFFA8BDB0),
    outline = Color(0xFF3A5246),
    outlineVariant = Color(0xFF283E33),
    error = Color(0xFFF28B82)
)

private val StillTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.4.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp
    )
)

@Composable
fun StillFocusTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = StillTypography,
        content = content
    )
}
