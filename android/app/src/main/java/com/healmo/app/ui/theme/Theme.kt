package com.healmo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

@Immutable
data class HealmoColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val surfaceInput: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val cobalt: Color,
    val lime: Color,
    val onLime: Color,
    val limeSoftBg: Color,
    val limeSoftBorder: Color,
    val limeAccentText: Color,
    val dangerBg: Color,
    val dangerBorder: Color,
    val dangerText: Color,
    val navBarBg: Color,
    val starGold: Color,
)

val LightHealmoColors = HealmoColors(
    isDark = false,
    background = Color(0xFFF6F8FB),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF1F5F9),
    surfaceInput = Color(0xFFF8FAFC),
    border = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    cobalt = Color(0xFF0066FF),
    lime = Color(0xFFC7F636),
    onLime = Color(0xFF0B0C0E),
    limeSoftBg = Color(0xFFECFCCB),
    limeSoftBorder = Color(0xFFBEF264),
    limeAccentText = Color(0xFF3F6212),
    dangerBg = Color(0xFFFEF2F2),
    dangerBorder = Color(0xFFFECACA),
    dangerText = Color(0xFFB91C1C),
    navBarBg = Color(0xF5FFFFFF),
    starGold = Color(0xFFEAB308),
)

val DarkHealmoColors = HealmoColors(
    isDark = true,
    background = Color(0xFF0B0C0E),
    surface = Color(0xFF14161A),
    surfaceElevated = Color(0xFF191C24),
    surfaceSubtle = Color(0xFF16181D),
    surfaceInput = Color(0xFF1A1D24),
    border = Color(0x16FFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFD1D5DB),
    textMuted = Color(0xFF8A909B),
    cobalt = Color(0xFF0066FF),
    lime = Color(0xFFC7F636),
    onLime = Color(0xFF0B0C0E),
    limeSoftBg = Color(0x22C7F636),
    limeSoftBorder = Color(0x59C7F636),
    limeAccentText = Color(0xFFC7F636),
    dangerBg = Color(0x24F43F5E),
    dangerBorder = Color(0x55F43F5E),
    dangerText = Color(0xFFFDA4AF),
    navBarBg = Color(0xF5111318),
    starGold = Color(0xFFFACC15),
)

val LocalHealmoColors = staticCompositionLocalOf { LightHealmoColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0066FF),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFC7F636),
    onSecondary = Color(0xFF0B0C0E),
    background = Color(0xFFF6F8FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFE2E8F0),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF0066FF),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFC7F636),
    onSecondary = Color(0xFF0B0C0E),
    background = Color(0xFF0B0C0E),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF14161A),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1A1D24),
    onSurfaceVariant = Color(0xFFD1D5DB),
    outline = Color(0x26FFFFFF),
)

object HealmoTheme {
    val colors: HealmoColors
        @Composable get() = LocalHealmoColors.current
}

@Composable
fun HealmoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkHealmoColors else LightHealmoColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalHealmoColors provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HealmoTypography,
            content = content,
        )
    }
}
