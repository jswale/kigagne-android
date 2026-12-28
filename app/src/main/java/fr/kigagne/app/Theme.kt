package fr.kigagne.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// surface is also window_background in res/values(-night)/theme.xml
private val Light = lightColorScheme(
    primary = Color(0xFF4338CA), onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E2FF), onPrimaryContainer = Color(0xFF1E1B6B),
    secondaryContainer = Color(0xFFE3E2FF), onSecondaryContainer = Color(0xFF1E1B6B),
    tertiaryContainer = Color(0xFFFDE08A), onTertiaryContainer = Color(0xFF3B2A00),
    background = Color(0xFFF3F2FB), onBackground = Color(0xFF1B1A2E),
    surface = Color(0xFFF3F2FB), onSurface = Color(0xFF1B1A2E), onSurfaceVariant = Color(0xFF5B5975),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White, surfaceContainerHighest = Color.White,
    outline = Color(0xFF817F9C), outlineVariant = Color(0xFFDCDAEB),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFB4B8FF), onPrimary = Color(0xFF1E1B6B),
    primaryContainer = Color(0xFF3A349B), onPrimaryContainer = Color(0xFFE6E6FF),
    secondaryContainer = Color(0xFF3A349B), onSecondaryContainer = Color(0xFFE6E6FF),
    tertiaryContainer = Color(0xFF6B4E00), onTertiaryContainer = Color(0xFFFFE7A8),
    background = Color(0xFF12111F), onBackground = Color(0xFFECEBFA),
    surface = Color(0xFF12111F), onSurface = Color(0xFFECEBFA), onSurfaceVariant = Color(0xFFB7B5D0),
    surfaceContainerLowest = Color(0xFF0D0C17), surfaceContainerLow = Color(0xFF1D1C30), surfaceContainer = Color(0xFF1D1C30),
    surfaceContainerHigh = Color(0xFF232239), surfaceContainerHighest = Color(0xFF232239),
    outline = Color(0xFF7D7B9A), outlineVariant = Color(0xFF3A3854),
)

private val KigagneShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(22.dp),
)

private val KigagneTypography = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Black, fontFeatureSettings = "tnum"),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.Bold),
    )
}

/** The new styles keep the color for the players: their buttons are black or white. */
private fun ColorScheme.neutral(dark: Boolean) = if (dark) copy(
    primary = Color(0xFFF4F4F8), onPrimary = Color(0xFF0A0A0F),
    primaryContainer = Color(0xFF32313F), onPrimaryContainer = Color(0xFFF4F4F8),
    secondaryContainer = Color(0xFF32313F), onSecondaryContainer = Color(0xFFF4F4F8),
) else copy(
    primary = Color(0xFF17162A), onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E2ED), onPrimaryContainer = Color(0xFF17162A),
    secondaryContainer = Color(0xFFE4E2ED), onSecondaryContainer = Color(0xFF17162A),
)

private fun colors(style: Style, dark: Boolean): ColorScheme {
    val base = if (dark) Dark else Light
    val black = Color(0xFF0A0A0F)
    val card = Color(0xFF17171F)
    val paper = Color(0xFFF4F4F8)
    return when {
        style == Style.CLASSIC -> base
        style == Style.NIGHT && dark -> base.neutral(true).copy(
            background = black, surface = black, surfaceContainerLowest = black, surfaceContainerLow = card, surfaceContainer = card,
            surfaceContainerHigh = card, surfaceContainerHighest = card, outlineVariant = Color(0xFF32313F),
        )
        style == Style.SHEET && !dark -> base.neutral(false).copy(
            background = Color.White, surface = Color.White, surfaceContainerLow = paper, surfaceContainer = paper, surfaceContainerHighest = paper,
        )
        else -> base.neutral(dark)
    }
}

@Composable
fun KigagneTheme(content: @Composable () -> Unit) =
    MaterialTheme(colors(Store.data.settings.style, isSystemInDarkTheme()), KigagneShapes, KigagneTypography, content)
