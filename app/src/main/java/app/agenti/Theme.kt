package app.agenti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Di notte fondo nero, schede antracite e pulsanti bianchi, come nelle altre app; di giorno avorio e arancio.
private val Dark = darkColorScheme(
    background = Color(0xFF000000), onBackground = Color(0xFFF2F3F5),
    surface = Color(0xFF000000), onSurface = Color(0xFFF2F3F5),
    surfaceVariant = Color(0xFF24262D), onSurfaceVariant = Color(0xFFA8ACB6),
    surfaceContainerLowest = Color(0xFF000000), surfaceContainerLow = Color(0xFF141519),
    surfaceContainer = Color(0xFF17181C), surfaceContainerHigh = Color(0xFF1A1B20), surfaceContainerHighest = Color(0xFF24262D),
    primary = Color(0xFFF2F3F5), onPrimary = Color(0xFF101114),
    primaryContainer = Color(0xFF8C3D12), onPrimaryContainer = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2B2D34), onSecondaryContainer = Color(0xFFE6E8EE),
    tertiary = Color(0xFFE8743B),
    outline = Color(0xFF8A8F99), outlineVariant = Color(0xFF34363E), error = Color(0xFFFF8A7A),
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
    extraSmall = RoundedCornerShape(20.dp), small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(28.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AgentiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, shapes = Forme, content = content)
}

/** Il filo di bordo che stacca le schede dal fondo. */
@Composable
fun bordoScheda() = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
