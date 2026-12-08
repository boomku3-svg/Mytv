package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
import androidx.compose.ui.unit.dp
import com.example.data.model.SurfaceMode

@Immutable
data class MyTvExtendedColors(
    val isDark: Boolean,
    val isCartoon: Boolean,
    val glowStart: Color,
    val glowEnd: Color,
    val tertiaryAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val cardBorder: Color,
    val subtleCard: Color,
    val comicShadow: Color
)

val LocalMyTvColors = staticCompositionLocalOf {
    MyTvExtendedColors(
        isDark = true,
        isCartoon = true,
        glowStart = Color(0xFF00D4FF),
        glowEnd = Color(0xFF00F5D4),
        tertiaryAccent = Color(0xFFFFD600),
        success = StatusSuccess,
        warning = StatusWarning,
        danger = StatusDanger,
        cardBorder = OledOutline,
        subtleCard = OledSurfaceElevated,
        comicShadow = Color(0xFF000000)
    )
}

private val SleekShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val CartoonShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun MyTvTheme(
    themeId: String = "obsidian_gold",
    surfaceMode: SurfaceMode = SurfaceMode.OLED_MIDNIGHT,
    cartoonUiEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val preset = ThemeCatalog.byId(themeId)
    val isCartoon = cartoonUiEnabled || surfaceMode == SurfaceMode.CARTOON_POP

    val isDark = when (surfaceMode) {
        SurfaceMode.OLED_MIDNIGHT -> true
        SurfaceMode.CARTOON_POP -> true
        SurfaceMode.DAYLIGHT -> false
        SurfaceMode.DYNAMIC_MATERIAL_YOU -> systemDark
    }

    val colorScheme = when {
        surfaceMode == SurfaceMode.DYNAMIC_MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> darkColorScheme(
            primary = preset.primary,
            onPrimary = Color(0xFF06080F),
            primaryContainer = preset.primary.copy(alpha = 0.22f),
            onPrimaryContainer = OledTextPrimary,
            secondary = preset.secondary,
            onSecondary = Color(0xFF06080F),
            secondaryContainer = preset.secondary.copy(alpha = 0.18f),
            onSecondaryContainer = OledTextPrimary,
            tertiary = preset.tertiary,
            background = if (surfaceMode == SurfaceMode.OLED_MIDNIGHT) OledBackground else preset.darkBg,
            onBackground = OledTextPrimary,
            surface = if (surfaceMode == SurfaceMode.OLED_MIDNIGHT) OledSurface else preset.darkSurface,
            onSurface = OledTextPrimary,
            surfaceVariant = OledSurfaceElevated,
            onSurfaceVariant = OledTextSecondary,
            outline = if (isCartoon) preset.primary.copy(alpha = 0.72f) else OledOutline,
            outlineVariant = OledOutlineSubtle,
            error = StatusDanger,
            onError = Color.White
        )
        else -> lightColorScheme(
            primary = preset.primary,
            onPrimary = Color.White,
            primaryContainer = preset.primary.copy(alpha = 0.16f),
            onPrimaryContainer = DaylightTextPrimary,
            secondary = preset.secondary,
            onSecondary = Color.White,
            secondaryContainer = preset.secondary.copy(alpha = 0.16f),
            onSecondaryContainer = DaylightTextPrimary,
            tertiary = preset.tertiary,
            background = preset.lightBg,
            onBackground = DaylightTextPrimary,
            surface = preset.lightSurface,
            onSurface = DaylightTextPrimary,
            surfaceVariant = DaylightSurfaceElevated,
            onSurfaceVariant = DaylightTextSecondary,
            outline = if (isCartoon) Color(0xFF181825) else DaylightOutline,
            error = StatusDanger,
            onError = Color.White
        )
    }

    val extended = MyTvExtendedColors(
        isDark = isDark,
        isCartoon = isCartoon,
        glowStart = preset.primary,
        glowEnd = preset.secondary,
        tertiaryAccent = preset.tertiary,
        success = StatusSuccess,
        warning = StatusWarning,
        danger = StatusDanger,
        cardBorder = if (isCartoon) {
            if (isDark) preset.primary.copy(alpha = 0.65f) else Color(0xFF181825)
        } else {
            if (isDark) OledOutline else DaylightOutline
        },
        subtleCard = if (isDark) OledSurfaceElevated else DaylightSurfaceElevated,
        comicShadow = if (isDark) preset.primary.copy(alpha = 0.28f) else Color(0xFF181825)
    )

    CompositionLocalProvider(LocalMyTvColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = if (isCartoon) CartoonShapes else SleekShapes,
            content = content
        )
    }
}
