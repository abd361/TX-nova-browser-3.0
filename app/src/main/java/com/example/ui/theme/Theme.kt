package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val TxNovaDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = NovaAbyss,
    primaryContainer = Color(0xFF132D5E),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = NeonPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2D1959),
    onSecondaryContainer = Color(0xFFE9D5FF),
    tertiary = NovaCyan,
    onTertiary = NovaAbyss,
    tertiaryContainer = Color(0xFF0E3A4D),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = NovaAbyss,
    onBackground = DarkOnBackground,
    surface = NovaDeepNavy,
    onSurface = DarkOnSurface,
    surfaceVariant = NovaSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = NovaAbyss,
    surfaceContainerLow = NovaDeepNavy,
    surfaceContainer = NovaSurface,
    surfaceContainerHigh = NovaSurfaceElevated,
    surfaceContainerHighest = NovaSurfaceBright,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DangerCrimson,
    onError = Color.White,
)

private val TxNovaLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFD5E0F5),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = DangerCrimson,
    onError = Color.White,
)

private val TxNovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class NovaAccentTokens(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassBorder: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val secureColor: Color,
    val warningColor: Color,
)

val LocalNovaAccents = staticCompositionLocalOf {
    NovaAccentTokens(
        isDark = true,
        glassSurface = Color(0xCC0F172E),
        glassBorder = Color(0x5538BDF8),
        glowPrimary = ElectricBlue,
        glowSecondary = NeonPurple,
        secureColor = SecureEmerald,
        warningColor = WarningAmber,
    )
}

@Composable
fun TxNovaTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) TxNovaDarkColorScheme else TxNovaLightColorScheme
    val accents = if (isDark) {
        NovaAccentTokens(
            isDark = true,
            glassSurface = Color(0xCC111A36),
            glassBorder = Color(0x4D38BDF8),
            glowPrimary = ElectricBlue,
            glowSecondary = NeonPurple,
            secureColor = SecureEmerald,
            warningColor = WarningAmber,
        )
    } else {
        NovaAccentTokens(
            isDark = false,
            glassSurface = Color(0xEBFFFFFF),
            glassBorder = Color(0x3D2563EB),
            glowPrimary = LightPrimary,
            glowSecondary = LightSecondary,
            secureColor = Color(0xFF059669),
            warningColor = Color(0xFFD97706),
        )
    }

    CompositionLocalProvider(LocalNovaAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TxNovaTypography,
            shapes = TxNovaShapes,
            content = content,
        )
    }
}
