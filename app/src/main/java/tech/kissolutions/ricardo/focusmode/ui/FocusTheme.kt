package tech.kissolutions.ricardo.focusmode.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FocusColorScheme = lightColorScheme(
    primary = Color(0xFF275DAD),
    secondary = Color(0xFF4F6354),
    tertiary = Color(0xFF8B3A62),
    background = Color(0xFFFAF9F6),
    surface = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onBackground = Color(0xFF1B1B1F),
    onSurface = Color(0xFF1B1B1F),
)

@Composable
fun FocusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FocusColorScheme,
        typography = MaterialTheme.typography,
        content = content,
    )
}
