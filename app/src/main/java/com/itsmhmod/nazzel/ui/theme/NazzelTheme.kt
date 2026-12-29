package com.itsmhmod.nazzel.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.AppTheme

/**
 * Exact Nazzel Design System palette ported from desktop uiStyles.ts:
 * - Obsidian Dark
 * - Midnight Slate
 * - Snow Light
 */
@Immutable
data class NazzelColors(
    val isDark: Boolean,
    val bg: Color,
    val railBg: Color,
    val surface: Color,
    val surface2: Color,
    val surfaceHover: Color,
    val inputBg: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val text2: Color,
    val muted: Color,
    val dim: Color,
    val ctaBg: Color,
    val ctaText: Color,
    val accent: Color,
    val accentSoft: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dotColor: Color
)

val ObsidianPalette = NazzelColors(
    isDark = true,
    bg = Color(0xFF09090B),
    railBg = Color(0xFF0C0C0F),
    surface = Color(0xFF121215),
    surface2 = Color(0xFF18181C),
    surfaceHover = Color(0xFF1F1F25),
    inputBg = Color(0xFF0E0E11),
    border = Color(0x14FFFFFF),
    borderStrong = Color(0x29FFFFFF),
    text = Color(0xFFFAFAFA),
    text2 = Color(0xFFD4D4D8),
    muted = Color(0xFF8A8A96),
    dim = Color(0xFF52525B),
    ctaBg = Color(0xFFFAFAFA),
    ctaText = Color(0xFF09090B),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x1F38BDF8),
    success = Color(0xFF22C55E),
    successSoft = Color(0x2122C55E),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0x24F59E0B),
    danger = Color(0xFFEF4444),
    dangerSoft = Color(0x24EF4444),
    dotColor = Color(0x0CFFFFFF)
)

val MidnightPalette = NazzelColors(
    isDark = true,
    bg = Color(0xFF0B0F19),
    railBg = Color(0xFF0E1320),
    surface = Color(0xFF131A29),
    surface2 = Color(0xFF1A2336),
    surfaceHover = Color(0xFF212C44),
    inputBg = Color(0xFF0F1522),
    border = Color(0x2194A3B8),
    borderStrong = Color(0x3D94A3B8),
    text = Color(0xFFF8FAFC),
    text2 = Color(0xFFCBD5E1),
    muted = Color(0xFF94A3B8),
    dim = Color(0xFF64748B),
    ctaBg = Color(0xFFF8FAFC),
    ctaText = Color(0xFF0B0F19),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x2438BDF8),
    success = Color(0xFF22C55E),
    successSoft = Color(0x2122C55E),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0x24F59E0B),
    danger = Color(0xFFEF4444),
    dangerSoft = Color(0x24EF4444),
    dotColor = Color(0x0E94A3B8)
)

val SnowPalette = NazzelColors(
    isDark = false,
    bg = Color(0xFFF6F7F9),
    railBg = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF1F3F6),
    surfaceHover = Color(0xFFE9ECF1),
    inputBg = Color(0xFFFFFFFF),
    border = Color(0x1709090B),
    borderStrong = Color(0x2E09090B),
    text = Color(0xFF09090B),
    text2 = Color(0xFF27272A),
    muted = Color(0xFF63636E),
    dim = Color(0xFFA1A1AA),
    ctaBg = Color(0xFF09090B),
    ctaText = Color(0xFFFFFFFF),
    accent = Color(0xFF0284C7),
    accentSoft = Color(0x1A0284C7),
    success = Color(0xFF16A34A),
    successSoft = Color(0x1C16A34A),
    warning = Color(0xFFD97706),
    warningSoft = Color(0x1CD97706),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0x1CDC2626),
    dotColor = Color(0x0D09090B)
)

val LocalNazzelColors = staticCompositionLocalOf { ObsidianPalette }

private val NazzelTypography = Typography(
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 17.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun NazzelTheme(
    appTheme: AppTheme,
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val palette = when (appTheme) {
        AppTheme.OBSIDIAN -> ObsidianPalette
        AppTheme.MIDNIGHT -> MidnightPalette
        AppTheme.SNOW -> SnowPalette
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.ctaBg,
            onPrimary = palette.ctaText,
            secondary = palette.accent,
            onSecondary = palette.bg,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.text2,
            outline = palette.borderStrong,
            error = palette.danger,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.ctaBg,
            onPrimary = palette.ctaText,
            secondary = palette.accent,
            onSecondary = Color.White,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.text2,
            outline = palette.borderStrong,
            error = palette.danger,
            onError = Color.White
        )
    }

    val direction = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalNazzelColors provides palette,
        LocalLayoutDirection provides direction
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NazzelTypography,
            content = content
        )
    }
}
