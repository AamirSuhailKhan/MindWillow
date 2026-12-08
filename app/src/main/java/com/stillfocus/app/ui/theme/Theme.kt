package com.stillfocus.app.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.stillfocus.app.R
import com.stillfocus.core.ModeCategory

// FocusUp Signature — Botanical Living Sanctuary Palette (Stitch Alabaster Mist + Sage + Clay + Canopy Dark)
val Evergreen = Color(0xFF234C3A)
val Matcha = Color(0xFFC9EBCE)
val MatchaSoft = Color(0xFFE7F2E4)
val WarmCream = Color(0xFFFAFAF4)
val WarmLinen = Color(0xFFF0F0E8)
val PureIvory = Color(0xFFFFFFFF)
val SoftHoney = Color(0xFFE8CB91)
val HoneySoft = Color(0xFFFBE9CA)
val HoneyInk = Color(0xFF422C0E)
val LavenderMist = Color(0xFFD9CDEB)
val LavenderInk = Color(0xFF2E2647)
val PowderSky = Color(0xFFCEDFEA)
val SkyInk = Color(0xFF193844)
val PeachSoft = Color(0xFFF7DFD2)
val PeachInk = Color(0xFF6B3420)
val RoseSoft = Color(0xFFF3DCE2)
val RoseInk = Color(0xFF682B3D)
val InkGreen = Color(0xFF193429)
val MutedNeutral = Color(0xFF56685C)
val StoneBorder = Color(0xFFE0E3D7)
val SanctuaryError = Color(0xFFBA1A1A)

// Midnight Canopy Sanctuary Dark Tokens (deep botanical greens, never sterile black)
val NightCanopy = Color(0xFF0E1813)
val NightSurface = Color(0xFF14251E)
val NightElevated = Color(0xFF1C3027)
val MoonlitMatcha = Color(0xFFB3DAB0)
val NightMatchaContainer = Color(0xFF234736)
val LanternHoney = Color(0xFFE8C483)
val NightHoneyTint = Color(0xFF3A2D1C)
val NightSkyTint = Color(0xFF1D333B)
val NightLavenderTint = Color(0xFF2B263D)
val NightPeachTint = Color(0xFF3A241C)
val NightPeachInk = Color(0xFFF2BEA5)
val NightRoseTint = Color(0xFF361E26)
val NightRoseInk = Color(0xFFEEB5C4)
val MistInk = Color(0xFFEDF2EC)
val MutedMist = Color(0xFFA2B5A9)
val NightBorder = Color(0xFF2A3F34)

@Immutable
data class FocusSanctuaryExtras(
    val isDark: Boolean,
    val matchaSoft: Color,
    val honeyTint: Color,
    val honeyInk: Color,
    val lavenderTint: Color,
    val lavenderInk: Color,
    val skyTint: Color,
    val skyInk: Color,
    val peachTint: Color,
    val peachInk: Color,
    val roseTint: Color,
    val roseInk: Color,
    val hairlineBorder: Color,
    val statusActiveBg: Color,
    val statusActiveInk: Color,
    val statusOffBg: Color,
    val statusOffInk: Color,
    val chartTrack: Color,
    val chartBar: Color
)

private val LightExtras = FocusSanctuaryExtras(
    isDark = false,
    matchaSoft = MatchaSoft,
    honeyTint = HoneySoft,
    honeyInk = HoneyInk,
    lavenderTint = LavenderMist,
    lavenderInk = LavenderInk,
    skyTint = PowderSky,
    skyInk = SkyInk,
    peachTint = PeachSoft,
    peachInk = PeachInk,
    roseTint = RoseSoft,
    roseInk = RoseInk,
    hairlineBorder = StoneBorder,
    statusActiveBg = Color(0xFFE4EFE0),
    statusActiveInk = Evergreen,
    statusOffBg = Color(0xFFF6E8CE),
    statusOffInk = Color(0xFF624212),
    chartTrack = WarmLinen,
    chartBar = Evergreen
)

private val DarkExtras = FocusSanctuaryExtras(
    isDark = true,
    matchaSoft = NightMatchaContainer,
    honeyTint = NightHoneyTint,
    honeyInk = LanternHoney,
    lavenderTint = NightLavenderTint,
    lavenderInk = Color(0xFFDBD4F0),
    skyTint = NightSkyTint,
    skyInk = Color(0xFFCDE4EC),
    peachTint = NightPeachTint,
    peachInk = NightPeachInk,
    roseTint = NightRoseTint,
    roseInk = NightRoseInk,
    hairlineBorder = NightBorder,
    statusActiveBg = NightMatchaContainer,
    statusActiveInk = MoonlitMatcha,
    statusOffBg = NightHoneyTint,
    statusOffInk = LanternHoney,
    chartTrack = NightElevated,
    chartBar = MoonlitMatcha
)

val LocalFocusExtras = staticCompositionLocalOf { LightExtras }

private val LightColors: ColorScheme = lightColorScheme(
    primary = Evergreen,
    onPrimary = Color.White,
    primaryContainer = Matcha,
    onPrimaryContainer = Color(0xFF153427),
    secondary = Color(0xFF456D59),
    onSecondary = Color.White,
    secondaryContainer = MatchaSoft,
    onSecondaryContainer = InkGreen,
    tertiary = Color(0xFF946421),
    onTertiary = Color.White,
    tertiaryContainer = HoneySoft,
    onTertiaryContainer = HoneyInk,
    background = WarmCream,
    onBackground = InkGreen,
    surface = PureIvory,
    onSurface = InkGreen,
    surfaceVariant = WarmLinen,
    onSurfaceVariant = MutedNeutral,
    surfaceContainerLowest = PureIvory,
    surfaceContainerLow = Color(0xFFFBFBF7),
    surfaceContainer = WarmCream,
    surfaceContainerHigh = WarmLinen,
    surfaceContainerHighest = Color(0xFFE7E8DF),
    outline = Color(0xFFC5CEC2),
    outlineVariant = StoneBorder,
    error = SanctuaryError,
    onError = Color.White,
    errorContainer = Color(0xFFFBEAE9),
    onErrorContainer = Color(0xFF6B1E1B)
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = MoonlitMatcha,
    onPrimary = Color(0xFF0E291C),
    primaryContainer = NightMatchaContainer,
    onPrimaryContainer = Color(0xFFD8EDD2),
    secondary = Color(0xFF8DBB99),
    onSecondary = Color(0xFF0E291C),
    secondaryContainer = NightElevated,
    onSecondaryContainer = MistInk,
    tertiary = LanternHoney,
    onTertiary = Color(0xFF302008),
    tertiaryContainer = NightHoneyTint,
    onTertiaryContainer = LanternHoney,
    background = NightCanopy,
    onBackground = MistInk,
    surface = NightSurface,
    onSurface = MistInk,
    surfaceVariant = NightElevated,
    onSurfaceVariant = MutedMist,
    surfaceContainerLowest = Color(0xFF09120E),
    surfaceContainerLow = NightCanopy,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightElevated,
    surfaceContainerHighest = Color(0xFF263B30),
    outline = Color(0xFF395045),
    outlineVariant = NightBorder,
    error = Color(0xFFF29A95),
    onError = Color(0xFF4A120E),
    errorContainer = Color(0xFF4A201E),
    onErrorContainer = Color(0xFFFADAD8)
)

val HeadingFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold)
)

private val StillTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = HeadingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun modeCardTint(
    category: ModeCategory,
    templateKey: String,
    customColorHex: String? = null
): Pair<Color, Color> {
    val extras = LocalFocusExtras.current
    val cs = MaterialTheme.colorScheme
    if (!customColorHex.isNullOrBlank()) {
        when (customColorHex.uppercase()) {
            "#204A39", "#3A6351", "#456D59" -> return extras.matchaSoft to cs.onPrimaryContainer
            "#1D4E89" -> return extras.skyTint to extras.skyInk
            "#5A4D7C" -> return extras.lavenderTint to extras.lavenderInk
            "#946421" -> return extras.honeyTint to extras.honeyInk
            "#BA433D" -> return extras.roseTint to extras.roseInk
            "#2F4858" -> return extras.peachTint to extras.peachInk
        }
    }
    return when {
        templateKey == "kids" || templateKey == "morning_routine" || templateKey == "exam" ->
            extras.honeyTint to extras.honeyInk
        templateKey == "sleep" || templateKey == "meditation" || templateKey == "mindful" || templateKey == "deep_focus" ->
            extras.lavenderTint to extras.lavenderInk
        templateKey == "browser_study" || templateKey == "youtube_study" || category == ModeCategory.SAFETY || templateKey == "meeting" ->
            extras.skyTint to extras.skyInk
        templateKey == "gaming_detox" || templateKey == "social_detox" || templateKey == "reels_free" || templateKey == "shorts_free" ->
            extras.peachTint to extras.peachInk
        templateKey == "family_time" || templateKey == "weekend" || category == ModeCategory.CUSTOM ->
            extras.roseTint to extras.roseInk
        else -> extras.matchaSoft to cs.onPrimaryContainer
    }
}

@Composable
fun StillFocusTheme(
    darkTheme: Boolean,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val extras = if (darkTheme) DarkExtras else LightExtras
    val scheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    CompositionLocalProvider(LocalFocusExtras provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = StillTypography,
            content = content
        )
    }
}
