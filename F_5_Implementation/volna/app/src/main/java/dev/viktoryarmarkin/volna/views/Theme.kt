package dev.viktoryarmarkin.volna.views

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(
    primary = Color(0xFFB5EE52), onPrimary = Color(0xFF233200),
    background = Color(0xFF232628), surface = Color(0xFF232628),
    surfaceVariant = Color(0xFF303638), onSurface = Color(0xFFF0F2EA),
    secondaryContainer = Color(0xFF3E4B31), onSecondaryContainer = Color(0xFFD8F4B8)
)
private val Mist = lightColorScheme(
    primary = Color(0xFF28606A), onPrimary = Color(0xFFF1FAFC),
    background = Color(0xFFDEE6EC), surface = Color(0xFFDEE6EC),
    surfaceVariant = Color(0xFFCAD7E0), onSurface = Color(0xFF24343D),
    secondaryContainer = Color(0xFFB4CED4), onSecondaryContainer = Color(0xFF143B43)
)

@Composable
fun VolnaTheme(light: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (light) Mist else Dark, content = content)
}

