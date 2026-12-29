package com.itsmhmod.nazzel.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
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
 * Refined Apple/Linear-grade Nazzel Design System:
 * - Obsidian Dark (OLED-friendly calm dark)
 * - Midnight Slate (Deep sapphire slate)
 * - Snow Light (Apple iOS grouped light canvas with crisp white surfaces)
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
    bg = Color(0xFF070709),
    railBg = Color(0xFF0C0C10),
    surface = Color(0xFF131317),
    surface2 = Color(0xFF1A1A20),
    surfaceHover = Color(0xFF23232B),
    inputBg = Color(0xFF101014),
    border = Color(0x12FFFFFF),
    borderStrong = Color(0x24FFFFFF),
    text = Color(0xFFFAFAFA),
    text2 = Color(0xFFD4D4D8),
    muted = Color(0xFF8E8E98),
    dim = Color(0xFF52525B),
    ctaBg = Color(0xFFFAFAFA),
    ctaText = Color(0xFF09090B),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x1E38BDF8),
    success = Color(0xFF22C55E),
    successSoft = Color(0x1F22C55E),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0x21F59E0B),
    danger = Color(0xFFEF4444),
    dangerSoft = Color(0x1FEF4444),
    dotColor = Color(0x09FFFFFF)
)

val MidnightPalette = NazzelColors(
    isDark = true,
    bg = Color(0xFF090E1A),
    railBg = Color(0xFF0D1424),
    surface = Color(0xFF121B2E),
    surface2 = Color(0xFF19253D),
    surfaceHover = Color(0xFF22314F),
    inputBg = Color(0xFF0E1627),
    border = Color(0x1A94A3B8),
    borderStrong = Color(0x3394A3B8),
    text = Color(0xFFF8FAFC),
    text2 = Color(0xFFCBD5E1),
    muted = Color(0xFF94A3B8),
    dim = Color(0xFF64748B),
    ctaBg = Color(0xFFF8FAFC),
    ctaText = Color(0xFF090E1A),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x2138BDF8),
    success = Color(0xFF22C55E),
    successSoft = Color(0x1F22C55E),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0x21F59E0B),
    danger = Color(0xFFEF4444),
    dangerSoft = Color(0x1FEF4444),
    dotColor = Color(0x0B94A3B8)
)

val SnowPalette = NazzelColors(
    isDark = false,
    bg = Color(0xFFF2F2F7),
    railBg = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE9ECF2),
    surfaceHover = Color(0xFFE1E5EE),
    inputBg = Color(0xFFF7F8FA),
    border = Color(0x12000000),
    borderStrong = Color(0x22000000),
    text = Color(0xFF0A0A0C),
    text2 = Color(0xFF2C2C32),
    muted = Color(0xFF6B6B76),
    dim = Color(0xFFA1A1AA),
    ctaBg = Color(0xFF0A0A0C),
    ctaText = Color(0xFFFFFFFF),
    accent = Color(0xFF0284C7),
    accentSoft = Color(0x170284C7),
    success = Color(0xFF16A34A),
    successSoft = Color(0x1816A34A),
    warning = Color(0xFFD97706),
    warningSoft = Color(0x1AD97706),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0x17DC2626),
    dotColor = Color(0x0A000000)
)

val LocalNazzelColors = staticCompositionLocalOf { ObsidianPalette }

val CairoFontFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(com.itsmhmod.nazzel.R.font.cairo_regular, FontWeight.Normal),
    androidx.compose.ui.text.font.Font(com.itsmhmod.nazzel.R.font.cairo_medium, FontWeight.Medium),
    androidx.compose.ui.text.font.Font(com.itsmhmod.nazzel.R.font.cairo_semibold, FontWeight.SemiBold),
    androidx.compose.ui.text.font.Font(com.itsmhmod.nazzel.R.font.cairo_bold, FontWeight.Bold)
)

val InterFontFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(com.itsmhmod.nazzel.R.font.inter_regular, FontWeight.Normal),
    androidx.compose.ui.text.font.Font(com.itsmhmod.nazzel.R.font.inter_medium, FontWeight.Medium),
    androidx.compose.ui.text.font.Font(com.itsmhmod.nazzel.R.font.inter_semibold, FontWeight.SemiBold),
    androidx.compose.ui.text.font.Font(com.itsmhmod.nazzel.R.font.inter_bold, FontWeight.Bold)
)

/**
 * Matches Nazzel Desktop typography: Cairo for Arabic RTL (0.sp letterSpacing), Inter for English LTR.
 */
private fun typographyFor(language: AppLanguage): Typography {
    val isAr = language == AppLanguage.ARABIC
    val family = if (isAr) CairoFontFamily else InterFontFamily
    val headingSpacing = if (isAr) 0.sp else (-0.4).sp
    val titleSpacing = if (isAr) 0.sp else (-0.2).sp
    return Typography(
        displaySmall = TextStyle(fontFamily = family, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp, letterSpacing = headingSpacing),
        headlineMedium = TextStyle(fontFamily = family, fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp, letterSpacing = headingSpacing),
        headlineSmall = TextStyle(fontFamily = family, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp, letterSpacing = headingSpacing),
        titleLarge = TextStyle(fontFamily = family, fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp, letterSpacing = titleSpacing),
        titleMedium = TextStyle(fontFamily = family, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp, letterSpacing = titleSpacing),
        titleSmall = TextStyle(fontFamily = family, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp),
        bodyLarge = TextStyle(fontFamily = family, fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 23.sp, letterSpacing = 0.sp),
        bodyMedium = TextStyle(fontFamily = family, fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp, letterSpacing = 0.sp),
        bodySmall = TextStyle(fontFamily = family, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp),
        labelLarge = TextStyle(fontFamily = family, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp),
        labelMedium = TextStyle(fontFamily = family, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp),
        labelSmall = TextStyle(fontFamily = family, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp, letterSpacing = 0.sp)
    )
}

@Composable
private fun resolveDynamicPalette(): NazzelColors {
    val isSystemDark = androidx.compose.foundation.isSystemInDarkTheme()
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) {
        return if (isSystemDark) MidnightPalette else SnowPalette
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val dyn = if (isSystemDark) {
        androidx.compose.material3.dynamicDarkColorScheme(ctx)
    } else {
        androidx.compose.material3.dynamicLightColorScheme(ctx)
    }
    val base = if (isSystemDark) ObsidianPalette else SnowPalette
    return base.copy(
        isDark = isSystemDark,
        bg = dyn.background,
        railBg = dyn.surface,
        surface = dyn.surfaceContainer,
        surface2 = dyn.surfaceContainerHigh,
        surfaceHover = dyn.surfaceContainerHighest,
        inputBg = dyn.surfaceContainerLow,
        border = dyn.outlineVariant.copy(alpha = if (isSystemDark) 0.35f else 0.45f),
        borderStrong = dyn.outline.copy(alpha = if (isSystemDark) 0.45f else 0.55f),
        text = dyn.onBackground,
        text2 = dyn.onSurfaceVariant,
        muted = dyn.onSurfaceVariant.copy(alpha = 0.78f),
        ctaBg = dyn.primary,
        ctaText = dyn.onPrimary,
        accent = dyn.primary,
        accentSoft = dyn.primary.copy(alpha = if (isSystemDark) 0.20f else 0.14f)
    )
}

@Composable
fun NazzelTheme(
    appTheme: AppTheme,
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val target = when (appTheme) {
        AppTheme.OBSIDIAN -> ObsidianPalette
        AppTheme.MIDNIGHT -> MidnightPalette
        AppTheme.SNOW -> SnowPalette
        AppTheme.DYNAMIC -> resolveDynamicPalette()
    }

    val spec = androidx.compose.animation.core.tween<Color>(
        durationMillis = 280,
        easing = androidx.compose.animation.core.FastOutSlowInEasing
    )
    val bg by androidx.compose.animation.animateColorAsState(target.bg, spec, label = "tBg")
    val railBg by androidx.compose.animation.animateColorAsState(target.railBg, spec, label = "tRailBg")
    val surface by androidx.compose.animation.animateColorAsState(target.surface, spec, label = "tSurface")
    val surface2 by androidx.compose.animation.animateColorAsState(target.surface2, spec, label = "tSurface2")
    val surfaceHover by androidx.compose.animation.animateColorAsState(target.surfaceHover, spec, label = "tSurfaceHover")
    val inputBg by androidx.compose.animation.animateColorAsState(target.inputBg, spec, label = "tInputBg")
    val border by androidx.compose.animation.animateColorAsState(target.border, spec, label = "tBorder")
    val borderStrong by androidx.compose.animation.animateColorAsState(target.borderStrong, spec, label = "tBorderStrong")
    val text by androidx.compose.animation.animateColorAsState(target.text, spec, label = "tText")
    val text2 by androidx.compose.animation.animateColorAsState(target.text2, spec, label = "tText2")
    val muted by androidx.compose.animation.animateColorAsState(target.muted, spec, label = "tMuted")
    val ctaBg by androidx.compose.animation.animateColorAsState(target.ctaBg, spec, label = "tCtaBg")
    val ctaText by androidx.compose.animation.animateColorAsState(target.ctaText, spec, label = "tCtaText")
    val accent by androidx.compose.animation.animateColorAsState(target.accent, spec, label = "tAccent")
    val accentSoft by androidx.compose.animation.animateColorAsState(target.accentSoft, spec, label = "tAccentSoft")

    val palette = target.copy(
        bg = bg,
        railBg = railBg,
        surface = surface,
        surface2 = surface2,
        surfaceHover = surfaceHover,
        inputBg = inputBg,
        border = border,
        borderStrong = borderStrong,
        text = text,
        text2 = text2,
        muted = muted,
        ctaBg = ctaBg,
        ctaText = ctaText,
        accent = accent,
        accentSoft = accentSoft
    )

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
    val activeFontFamily = if (language == AppLanguage.ARABIC) CairoFontFamily else InterFontFamily

    CompositionLocalProvider(
        LocalNazzelColors provides palette,
        LocalLayoutDirection provides direction
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyFor(language)
        ) {
            androidx.compose.material3.ProvideTextStyle(
                value = TextStyle(fontFamily = activeFontFamily)
            ) {
                content()
            }
        }
    }
}
