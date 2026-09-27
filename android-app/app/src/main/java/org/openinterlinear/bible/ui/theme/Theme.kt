package org.openinterlinear.bible.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.openinterlinear.bible.data.FontChoice

private val Light = lightColorScheme(
    primary = Color(0xFF3949AB),
    secondary = Color(0xFF6D5E0F),
    tertiary = Color(0xFF8E4B10),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFBAC3FF),
    secondary = Color(0xFFDBC66E),
    tertiary = Color(0xFFFFB783),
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
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFEDEDED),
    onSurfaceVariant = Color(0xFF111111),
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
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFF2F2F2),
    outline = Color.White,
    outlineVariant = Color(0xFFBBBBBB),
    error = Color(0xFFFFB4AB),
)

val FontChoice.family: FontFamily get() = if (this == FontChoice.SERIF) FontFamily.Serif else FontFamily.SansSerif

@Composable
fun BibleTheme(
    dark: Boolean,
    dynamicColor: Boolean = true,
    highContrast: Boolean = false,
    boldText: Boolean = false,
    readingFont: FontChoice = FontChoice.SANS,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = when {
        highContrast -> if (dark) HighContrastDark else HighContrastLight
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> Dark
        else -> Light
    }
    val typography = remember(boldText, readingFont) {
        Typography().map { style ->
            val weight = style.fontWeight ?: FontWeight.Normal
            style.copy(
                fontFamily = readingFont.family,
                fontWeight = if (boldText) FontWeight((weight.weight + 200).coerceAtMost(900)) else weight,
            )
        }
    }
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}

private fun Typography.map(f: (TextStyle) -> TextStyle) = Typography(
    displayLarge = f(displayLarge), displayMedium = f(displayMedium), displaySmall = f(displaySmall),
    headlineLarge = f(headlineLarge), headlineMedium = f(headlineMedium), headlineSmall = f(headlineSmall),
    titleLarge = f(titleLarge), titleMedium = f(titleMedium), titleSmall = f(titleSmall),
    bodyLarge = f(bodyLarge), bodyMedium = f(bodyMedium), bodySmall = f(bodySmall),
    labelLarge = f(labelLarge), labelMedium = f(labelMedium), labelSmall = f(labelSmall),
)
