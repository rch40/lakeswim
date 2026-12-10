package io.github.rch40.luckyslake.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** luckysapp.com's look: black background with a lime accent. */
val Lime = Color(0xFFC1D82F)
private val Black = Color(0xFF000000)
private val Panel = Color(0xFF1C1C1C)
private val PanelHigh = Color(0xFF2A2A2A)

private val LuckysColors = darkColorScheme(
    primary = Lime,
    onPrimary = Black,
    primaryContainer = Lime,
    onPrimaryContainer = Black,
    secondary = Lime,
    onSecondary = Black,
    secondaryContainer = PanelHigh,
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFF2B705),
    background = Black,
    onBackground = Color.White,
    surface = Black,
    onSurface = Color.White,
    surfaceVariant = Panel,
    onSurfaceVariant = Color(0xFFBDBDBD),
    surfaceContainer = Panel,
    surfaceContainerHigh = PanelHigh,
    surfaceContainerHighest = PanelHigh,
    surfaceContainerLow = Panel,
    outline = Color(0xFF5A5A5A),
)

private val base = Typography()

/** Bold, slightly spaced headings to echo the site's condensed uppercase type. */
private val LuckysType = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
)

@Composable
fun LuckysTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LuckysColors, typography = LuckysType, content = content)
}
