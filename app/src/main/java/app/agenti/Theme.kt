package app.agenti

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(
    background = Color(0xFF171716), onBackground = Color(0xFFECEAE5),
    surface = Color(0xFF171716), onSurface = Color(0xFFECEAE5),
    surfaceVariant = Color(0xFF242422), onSurfaceVariant = Color(0xFFB0ACA4),
    primary = Color(0xFFE8743B), onPrimary = Color(0xFF1A0F08),
    outline = Color(0xFF8A867F), error = Color(0xFFFF8A7A),
)

private val Light = lightColorScheme(
    background = Color(0xFFF6F4F0), onBackground = Color(0xFF1F1E1C),
    surface = Color(0xFFF6F4F0), onSurface = Color(0xFF1F1E1C),
    surfaceVariant = Color(0xFFECE9E3), onSurfaceVariant = Color(0xFF55524C),
    primary = Color(0xFFB8501F), onPrimary = Color(0xFFFFFFFF),
    outline = Color(0xFF77736C), error = Color(0xFFB3261E),
)

@Composable
fun AgentiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
