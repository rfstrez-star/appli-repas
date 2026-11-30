package fr.appli.repas.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF2E6B3F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE8C9),
    onPrimaryContainer = Color(0xFF0B2913),
    secondary = Color(0xFFB4562B),
    secondaryContainer = Color(0xFFFFDBCC),
    onSecondaryContainer = Color(0xFF3A0B00),
    background = Color(0xFFFCFAF4),
    surface = Color(0xFFFCFAF4),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9AD2A0),
    onPrimary = Color(0xFF00391A),
    primaryContainer = Color(0xFF15512A),
    secondary = Color(0xFFFFB596),
    secondaryContainer = Color(0xFF7A3112),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
