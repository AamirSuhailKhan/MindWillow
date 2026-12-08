package com.stillfocus.app.ui.premium

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object PremiumColors {
    val Cream = Color(0xFFFAFAF4)
    val Ivory = Color(0xFFFFFFFF)
    val Linen = Color(0xFFF0F0E8)
    val Evergreen = Color(0xFF234C3A)
    val EvergreenDeep = Color(0xFF193429)
    val Matcha = Color(0xFFC9EBCE)
    val MatchaSoft = Color(0xFFE7F2E4)
    val Honey = Color(0xFFE8CB91)
    val HoneySoft = Color(0xFFFBE9CA)
    val Sage = Color(0xFF8EAA92)
    val Stone = Color(0xFFE0E3D7)
    val Muted = Color(0xFF56685C)
    val Rose = Color(0xFFF3DCE2)
    val Sky = Color(0xFFCEDFEA)
    val Lavender = Color(0xFFD9CDEB)
    val Peach = Color(0xFFF7DFD2)

    val Night = Color(0xFF0E1813)
    val NightSurface = Color(0xFF14251E)
    val NightElevated = Color(0xFF1C3027)
    val NightBorder = Color(0xFF2A3F34)
    val Mist = Color(0xFFEDF2EC)
    val MutedMist = Color(0xFFA2B5A9)
}

object PremiumDimens {
    val PagePadding = 20.dp
    val CardRadius = 28.dp
    val ButtonRadius = 22.dp
    val SmallRadius = 16.dp
    val CardGap = 16.dp
    val TouchTarget = 56.dp
}

object PremiumGradients {
    val Sanctuary = Brush.linearGradient(
        listOf(
            Color(0xFFFAFAF4),
            Color(0xFFEAF4E7),
            Color(0xFFFBE9CA)
        )
    )

    val Evergreen = Brush.linearGradient(
        listOf(
            Color(0xFF234C3A),
            Color(0xFF3A6351)
        )
    )

    val NightCanopy = Brush.linearGradient(
        listOf(
            Color(0xFF0E1813),
            Color(0xFF14251E),
            Color(0xFF1C3027)
        )
    )
}
