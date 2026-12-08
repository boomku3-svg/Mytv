package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.model.AppThemeAccent

// OLED Midnight Base Surfaces
val OledBackground = Color(0xFF05070B)
val OledSurface = Color(0xFF0D121B)
val OledSurfaceElevated = Color(0xFF151D2B)
val OledSurfaceHighest = Color(0xFF1D2738)
val OledOutline = Color(0xFF28354B)
val OledOutlineSubtle = Color(0xFF1A2333)
val OledTextPrimary = Color(0xFFF3F6FC)
val OledTextSecondary = Color(0xFF97A6BD)

// Clean Daylight Base Surfaces
val DaylightBackground = Color(0xFFF4F7FC)
val DaylightSurface = Color(0xFFFFFFFF)
val DaylightSurfaceElevated = Color(0xFFE9EFF8)
val DaylightSurfaceHighest = Color(0xFFDCE5F3)
val DaylightOutline = Color(0xFFC2D0E3)
val DaylightTextPrimary = Color(0xFF0B1220)
val DaylightTextSecondary = Color(0xFF4B5B73)

// Semantic Status Colors
val StatusSuccess = Color(0xFF10E89B)
val StatusWarning = Color(0xFFFFB703)
val StatusDanger = Color(0xFFFF4D6D)

data class AccentPalette(
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val primaryContainerDark: Color,
    val secondaryDark: Color,
    val tertiaryDark: Color,
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val primaryContainerLight: Color,
    val secondaryLight: Color,
    val swatchStart: Color,
    val swatchEnd: Color
)

fun AppThemeAccent.palette(): AccentPalette = when (this) {
    AppThemeAccent.ELECTRIC_CYAN -> AccentPalette(
        primaryDark = Color(0xFF00D4FF),
        onPrimaryDark = Color(0xFF00212B),
        primaryContainerDark = Color(0xFF003B4C),
        secondaryDark = Color(0xFF00F5D4),
        tertiaryDark = Color(0xFF38BDF8),
        primaryLight = Color(0xFF006B82),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFC7F2FF),
        secondaryLight = Color(0xFF007A6B),
        swatchStart = Color(0xFF00D4FF),
        swatchEnd = Color(0xFF00F5D4)
    )
    AppThemeAccent.AURORA_EMERALD -> AccentPalette(
        primaryDark = Color(0xFF10E89B),
        onPrimaryDark = Color(0xFF002919),
        primaryContainerDark = Color(0xFF06422C),
        secondaryDark = Color(0xFF38BDF8),
        tertiaryDark = Color(0xFF34D399),
        primaryLight = Color(0xFF006C46),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFBFFAE0),
        secondaryLight = Color(0xFF0369A1),
        swatchStart = Color(0xFF10E89B),
        swatchEnd = Color(0xFF38BDF8)
    )
    AppThemeAccent.CINEMA_CRIMSON -> AccentPalette(
        primaryDark = Color(0xFFFF4D6D),
        onPrimaryDark = Color(0xFF31000B),
        primaryContainerDark = Color(0xFF5A0B1F),
        secondaryDark = Color(0xFFFF9E64),
        tertiaryDark = Color(0xFFFB7185),
        primaryLight = Color(0xFFB91C3B),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFFD9DF),
        secondaryLight = Color(0xFFC2410C),
        swatchStart = Color(0xFFFF4D6D),
        swatchEnd = Color(0xFFFF9E64)
    )
    AppThemeAccent.SOLAR_AMBER -> AccentPalette(
        primaryDark = Color(0xFFFFB703),
        onPrimaryDark = Color(0xFF2B1C00),
        primaryContainerDark = Color(0xFF4D3300),
        secondaryDark = Color(0xFFFB8500),
        tertiaryDark = Color(0xFFFCD34D),
        primaryLight = Color(0xFF9A6300),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFFECC2),
        secondaryLight = Color(0xFFB45309),
        swatchStart = Color(0xFFFFB703),
        swatchEnd = Color(0xFFFB8500)
    )
    AppThemeAccent.ROYAL_VIOLET -> AccentPalette(
        primaryDark = Color(0xFFA78BFA),
        onPrimaryDark = Color(0xFF1F0C4D),
        primaryContainerDark = Color(0xFF351C75),
        secondaryDark = Color(0xFFF472B6),
        tertiaryDark = Color(0xFF38BDF8),
        primaryLight = Color(0xFF6D28D9),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFEDE9FE),
        secondaryLight = Color(0xFFBE185D),
        swatchStart = Color(0xFFA78BFA),
        swatchEnd = Color(0xFFF472B6)
    )
}
