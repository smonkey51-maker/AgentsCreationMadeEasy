package app.agenti

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Arancio su neri caldi di notte, avorio di giorno; le schede usano i livelli di superficie.
private val Dark = darkColorScheme(
    background = Color(0xFF171716), onBackground = Color(0xFFECEAE5),
    surface = Color(0xFF171716), onSurface = Color(0xFFECEAE5),
    surfaceVariant = Color(0xFF2A2927), onSurfaceVariant = Color(0xFFB0ACA4),
    surfaceContainerLowest = Color(0xFF121211), surfaceContainerLow = Color(0xFF1E1D1B),
    surfaceContainer = Color(0xFF242321), surfaceContainerHigh = Color(0xFF2E2C29), surfaceContainerHighest = Color(0xFF393734),
    primary = Color(0xFFE8743B), onPrimary = Color(0xFF1A0F08),
    primaryContainer = Color(0xFF5A2E14), onPrimaryContainer = Color(0xFFFFDCC9),
    secondaryContainer = Color(0xFF3B322C), onSecondaryContainer = Color(0xFFEDE0D8),
    outline = Color(0xFF8A867F), outlineVariant = Color(0xFF433F3A), error = Color(0xFFFF8A7A),
)

private val Light = lightColorScheme(
    background = Color(0xFFF6F4F0), onBackground = Color(0xFF1F1E1C),
    surface = Color(0xFFF6F4F0), onSurface = Color(0xFF1F1E1C),
    surfaceVariant = Color(0xFFECE9E3), onSurfaceVariant = Color(0xFF55524C),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFBF9F5),
    surfaceContainer = Color(0xFFF1EEE8), surfaceContainerHigh = Color(0xFFEBE7E0), surfaceContainerHighest = Color(0xFFE4DFD7),
    primary = Color(0xFFB8501F), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCC9), onPrimaryContainer = Color(0xFF3A1600),
    secondaryContainer = Color(0xFFEDE0D8), onSecondaryContainer = Color(0xFF30261F),
    outline = Color(0xFF77736C), outlineVariant = Color(0xFFD6D1C8), error = Color(0xFFB3261E),
)

/** Angoli morbidi su tutto: campi di testo, schede, finestre. */
private val Forme = Shapes(
    extraSmall = RoundedCornerShape(14.dp), small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AgentiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, shapes = Forme, content = content)
}
