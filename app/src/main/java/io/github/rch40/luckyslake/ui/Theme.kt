package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LakeBlue = Color(0xFF0B5C8A)
private val LakeTeal = Color(0xFF138A8A)
private val CapYellow = Color(0xFFF2B705)

private val Light = lightColorScheme(primary = LakeBlue, secondary = LakeTeal, tertiary = CapYellow)
private val Dark = darkColorScheme(primary = Color(0xFF8CCBF2), secondary = Color(0xFF7FD6D6), tertiary = CapYellow)

@Composable
fun LuckysTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
