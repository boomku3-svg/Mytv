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
import com.example.data.model.AppThemeAccent
import com.example.data.model.SurfaceMode

@Immutable
data class MyTvExtendedColors(
    val isDark: Boolean,
    val glowStart: Color,
    val glowEnd: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val cardBorder: Color,
    val subtleCard: Color
)

val LocalMyTvColors = staticCompositionLocalOf {
    MyTvExtendedColors(
        isDark = true,
        glowStart = Color(0xFF00D4FF),
        glowEnd = Color(0xFF00F5D4),
        success = StatusSuccess,
        warning = StatusWarning,
        danger = StatusDanger,
        cardBorder = OledOutline,
        subtleCard = OledSurfaceElevated
    )
}

private val MyTvShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyTvTheme(
    accent: AppThemeAccent = AppThemeAccent.ELECTRIC_CYAN,
    surfaceMode: SurfaceMode = SurfaceMode.OLED_MIDNIGHT,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val palette = accent.palette()

    val isDark = when (surfaceMode) {
        SurfaceMode.OLED_MIDNIGHT -> true
        SurfaceMode.DAYLIGHT -> false
        SurfaceMode.DYNAMIC_MATERIAL_YOU -> systemDark
    }

    val colorScheme = when {
        surfaceMode == SurfaceMode.DYNAMIC_MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> darkColorScheme(
            primary = palette.primaryDark,
            onPrimary = palette.onPrimaryDark,
            primaryContainer = palette.primaryContainerDark,
            onPrimaryContainer = OledTextPrimary,
            secondary = palette.secondaryDark,
            onSecondary = OledBackground,
            secondaryContainer = OledSurfaceHighest,
            onSecondaryContainer = OledTextPrimary,
            tertiary = palette.tertiaryDark,
            background = OledBackground,
            onBackground = OledTextPrimary,
            surface = OledSurface,
            onSurface = OledTextPrimary,
            surfaceVariant = OledSurfaceElevated,
            onSurfaceVariant = OledTextSecondary,
            surfaceContainerLowest = OledBackground,
            surfaceContainerLow = OledSurface,
            surfaceContainer = OledSurfaceElevated,
            surfaceContainerHigh = OledSurfaceHighest,
            outline = OledOutline,
            outlineVariant = OledOutlineSubtle,
            error = StatusDanger,
            onError = Color.White
        )
        else -> lightColorScheme(
            primary = palette.primaryLight,
            onPrimary = palette.onPrimaryLight,
            primaryContainer = palette.primaryContainerLight,
            onPrimaryContainer = DaylightTextPrimary,
            secondary = palette.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = DaylightSurfaceHighest,
            onSecondaryContainer = DaylightTextPrimary,
            tertiary = palette.primaryLight,
            background = DaylightBackground,
            onBackground = DaylightTextPrimary,
            surface = DaylightSurface,
            onSurface = DaylightTextPrimary,
            surfaceVariant = DaylightSurfaceElevated,
            onSurfaceVariant = DaylightTextSecondary,
            surfaceContainerLowest = DaylightSurface,
            surfaceContainerLow = DaylightBackground,
            surfaceContainer = DaylightSurfaceElevated,
            surfaceContainerHigh = DaylightSurfaceHighest,
            outline = DaylightOutline,
            outlineVariant = DaylightSurfaceHighest,
            error = StatusDanger,
            onError = Color.White
        )
    }

    val extended = MyTvExtendedColors(
        isDark = isDark,
        glowStart = palette.swatchStart,
        glowEnd = palette.swatchEnd,
        success = StatusSuccess,
        warning = StatusWarning,
        danger = StatusDanger,
        cardBorder = if (isDark) OledOutline else DaylightOutline,
        subtleCard = if (isDark) OledSurfaceElevated else DaylightSurfaceElevated
    )

    CompositionLocalProvider(LocalMyTvColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MyTvShapes,
            content = content
        )
    }
}
