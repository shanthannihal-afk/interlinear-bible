package org.openinterlinear.bible.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.openinterlinear.bible.data.FontChoice

/*
 * Codex, the app's design system (docs/design-system.md).
 *
 * The idea is a manuscript page on a phone: parchment and iron-gall ink, red "rubrics"
 * (scribes wrote headings and verse numbers in red), lapis blue for anything that can be
 * tapped, and gold for progress and highlights. Hebrew and Greek each have an accent
 * colour, so Old and New Testament material can be told apart at a glance.
 */

// Light: parchment and ink.
private val Parchment = lightColorScheme(
    primary = Color(0xFF2D4A8A), // lapis
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE3F6),
    onPrimaryContainer = Color(0xFF10204A),
    secondary = Color(0xFF7D5A10), // gold ink, dark enough for text
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E2B8),
    onSecondaryContainer = Color(0xFF3A2900),
    tertiary = Color(0xFFA3301F), // rubric red
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF7DCD5),
    onTertiaryContainer = Color(0xFF410A02),
    background = Color(0xFFF7F1E6),
    onBackground = Color(0xFF221C15),
    surface = Color(0xFFF7F1E6),
    onSurface = Color(0xFF221C15),
    surfaceVariant = Color(0xFFEDE3D0),
    onSurfaceVariant = Color(0xFF5E5446),
    surfaceTint = Color(0xFF2D4A8A),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = Color(0xFFFBF6EC),
    surfaceContainer = Color(0xFFF2EADB),
    surfaceContainerHigh = Color(0xFFEDE3D0),
    surfaceContainerHighest = Color(0xFFE6DAC3),
    outline = Color(0xFF8C7F6C),
    outlineVariant = Color(0xFFD8CCB6),
    inverseSurface = Color(0xFF3A332A),
    inverseOnSurface = Color(0xFFF7F1E6),
    inversePrimary = Color(0xFFA9BEF2),
)

// Dark: night ink, warm rather than blue-black, easier on the eyes for evening reading.
private val NightInk = darkColorScheme(
    primary = Color(0xFFA9BEF2),
    onPrimary = Color(0xFF0E2257),
    primaryContainer = Color(0xFF263F7A),
    onPrimaryContainer = Color(0xFFDCE3F6),
    secondary = Color(0xFFE2C27A),
    onSecondary = Color(0xFF3A2900),
    secondaryContainer = Color(0xFF5A430D),
    onSecondaryContainer = Color(0xFFF6E3B5),
    tertiary = Color(0xFFF0A08F),
    onTertiary = Color(0xFF5C1307),
    tertiaryContainer = Color(0xFF7E2516),
    onTertiaryContainer = Color(0xFFFCDAD2),
    background = Color(0xFF16130F),
    onBackground = Color(0xFFEDE4D3),
    surface = Color(0xFF16130F),
    onSurface = Color(0xFFEDE4D3),
    surfaceVariant = Color(0xFF2E2922),
    onSurfaceVariant = Color(0xFFC2B7A3),
    surfaceTint = Color(0xFFA9BEF2),
    surfaceContainerLowest = Color(0xFF100D0A),
    surfaceContainerLow = Color(0xFF1C1814),
    surfaceContainer = Color(0xFF221E19),
    surfaceContainerHigh = Color(0xFF2C2721),
    surfaceContainerHighest = Color(0xFF37312A),
    outline = Color(0xFF8F8472),
    outlineVariant = Color(0xFF4A4237),
    inverseSurface = Color(0xFFEDE4D3),
    inverseOnSurface = Color(0xFF2A251F),
    inversePrimary = Color(0xFF2D4A8A),
)

// High contrast: pure black/white surfaces and strong accent colours (WCAG AAA
// contrast for body text) for readers with low vision.
private val HighContrastLight = lightColorScheme(
    primary = Color(0xFF0D1A6E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6DBFF),
    onPrimaryContainer = Color.Black,
    secondary = Color(0xFF3D3000),
    secondaryContainer = Color(0xFFCBD0FF),
    onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF6A1F00),
    tertiaryContainer = Color(0xFFFFDBCC),
    onTertiaryContainer = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFEDEDED),
    onSurfaceVariant = Color(0xFF111111),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F7F7),
    surfaceContainer = Color(0xFFF0F0F0),
    surfaceContainerHigh = Color(0xFFEAEAEA),
    surfaceContainerHighest = Color(0xFFE2E2E2),
    outline = Color.Black,
    outlineVariant = Color(0xFF444444),
    error = Color(0xFF8C0009),
)

private val HighContrastDark = darkColorScheme(
    primary = Color(0xFFD9DEFF),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF1B2A8A),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFFFE08A),
    secondaryContainer = Color(0xFF2A3380),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFFFCCA8),
    tertiaryContainer = Color(0xFF5A1D00),
    onTertiaryContainer = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFF2F2F2),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0D0D0D),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF1C1C1C),
    surfaceContainerHighest = Color(0xFF262626),
    outline = Color.White,
    outlineVariant = Color(0xFFBBBBBB),
    error = Color(0xFFFFB4AB),
)

/** Colours Codex adds to Material's roles. */
@Immutable
data class CodexColors(
    /** Verse numbers, section labels: the scribe's red. */
    val rubric: Color,
    /** Progress, plan days, "today". */
    val gold: Color,
    /** Accent for Hebrew and Aramaic (Old Testament) material. */
    val hebrew: Color,
    /** Accent for Greek (New Testament) material. */
    val greek: Color,
    /** Hairline rules between sections. */
    val rule: Color,
    /** The dark theme: pictures are toned down. */
    val night: Boolean = false,
    /** High contrast: no pictures and no coloured cards, only black and white. */
    val plain: Boolean = false,
)

private val ParchmentExtras = CodexColors(
    rubric = Color(0xFFA3301F),
    gold = Color(0xFFA97A22), // 3.4:1 on the page: enough for bars and borders
    hebrew = Color(0xFF5E6B2A),
    greek = Color(0xFF1F6A8C),
    rule = Color(0x26221C15),
)

private val NightExtras = CodexColors(
    rubric = Color(0xFFF0A08F),
    gold = Color(0xFFE2C27A),
    hebrew = Color(0xFFB8C77A),
    greek = Color(0xFF8CC8E3),
    rule = Color(0x26EDE4D3),
    night = true,
)

/** Codex accents; with wallpaper colours the rubric follows the wallpaper's tertiary. */
private fun extrasFor(scheme: ColorScheme, dark: Boolean, highContrast: Boolean, custom: Boolean) = when {
    highContrast -> CodexColors(scheme.tertiary, scheme.secondary, scheme.onSurface, scheme.onSurface, scheme.outline, night = dark, plain = true)
    dark -> if (custom) NightExtras else NightExtras.copy(rubric = scheme.tertiary, gold = scheme.secondary)
    else -> if (custom) ParchmentExtras else ParchmentExtras.copy(rubric = scheme.tertiary, gold = scheme.secondary)
}

val LocalCodex = staticCompositionLocalOf { ParchmentExtras }

/** Codex tokens: `Codex.colors.rubric`, `Codex.space.l`, `Codex.leaf`. */
object Codex {
    val colors: CodexColors
        @Composable get() = LocalCodex.current

    /** A 4-point spacing scale. */
    object space {
        val xxs = 2.dp
        val xs = 4.dp
        val s = 8.dp
        val m = 12.dp
        val l = 16.dp
        val xl = 24.dp
        val xxl = 32.dp
    }

    /** The signature shape: a leaf, rounded generously at two opposite corners. */
    val leaf = RoundedCornerShape(topStart = 22.dp, topEnd = 6.dp, bottomEnd = 22.dp, bottomStart = 6.dp)
    val pill = RoundedCornerShape(50)
}

private val CodexShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

val FontChoice.family: FontFamily get() = if (this == FontChoice.SERIF) FontFamily.Serif else FontFamily.SansSerif

@Composable
fun BibleTheme(
    dark: Boolean,
    dynamicColor: Boolean = false,
    highContrast: Boolean = false,
    boldText: Boolean = false,
    readingFont: FontChoice = FontChoice.SANS,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val wallpaper = !highContrast && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        highContrast -> if (dark) HighContrastDark else HighContrastLight
        wallpaper -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> NightInk
        else -> Parchment
    }
    val typography = remember(boldText, readingFont) { codexTypography(readingFont, boldText) }
    CompositionLocalProvider(LocalCodex provides extrasFor(scheme, dark, highContrast, custom = !wallpaper)) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = CodexShapes, content = content)
    }
}

/**
 * Headings are always serif, like a printed Bible; body text follows the reader's font
 * choice; labels are sans and slightly tracked so they stay legible when small.
 */
private fun codexTypography(readingFont: FontChoice, bold: Boolean): Typography {
    val base = Typography()
    fun TextStyle.weighted(): TextStyle {
        val weight = fontWeight ?: FontWeight.Normal
        return copy(fontWeight = if (bold) FontWeight((weight.weight + 200).coerceAtMost(900)) else weight)
    }
    fun serif(s: TextStyle, weight: FontWeight = FontWeight.Medium) = s.copy(fontFamily = FontFamily.Serif, fontWeight = weight).weighted()
    fun body(s: TextStyle) = s.copy(fontFamily = readingFont.family).weighted()
    fun label(s: TextStyle) = s.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.4.sp).weighted()
    return Typography(
        displayLarge = serif(base.displayLarge, FontWeight.Normal),
        displayMedium = serif(base.displayMedium, FontWeight.Normal),
        displaySmall = serif(base.displaySmall, FontWeight.Normal),
        headlineLarge = serif(base.headlineLarge),
        headlineMedium = serif(base.headlineMedium),
        headlineSmall = serif(base.headlineSmall),
        titleLarge = serif(base.titleLarge),
        titleMedium = body(base.titleMedium.copy(fontWeight = FontWeight.SemiBold)),
        titleSmall = body(base.titleSmall.copy(fontWeight = FontWeight.SemiBold)),
        bodyLarge = body(base.bodyLarge.copy(lineHeight = 26.sp)),
        bodyMedium = body(base.bodyMedium.copy(lineHeight = 21.sp)),
        bodySmall = body(base.bodySmall),
        labelLarge = label(base.labelLarge.copy(fontWeight = FontWeight.SemiBold)),
        labelMedium = label(base.labelMedium.copy(fontWeight = FontWeight.SemiBold)),
        labelSmall = label(base.labelSmall),
    )
}
