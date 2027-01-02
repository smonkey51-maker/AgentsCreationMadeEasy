package app.agenti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// L'ufficio della squadra: di giorno avorio e arancio, di notte legno scuro e luce di lampada.
private val Dark = darkColorScheme(
    background = Color(0xFF14100D), onBackground = Color(0xFFF2F3F5),
    surface = Color(0xFF14100D), onSurface = Color(0xFFF2F3F5),
    surfaceVariant = Color(0xFF362D26), onSurfaceVariant = Color(0xFFC2B5AA),
    surfaceContainerLowest = Color(0xFF0E0B09), surfaceContainerLow = Color(0xFF201A16),
    surfaceContainer = Color(0xFF241E19), surfaceContainerHigh = Color(0xFF2A231D), surfaceContainerHighest = Color(0xFF362D26),
    primary = Color(0xFFFFB68C), onPrimary = Color(0xFF3A1600),
    primaryContainer = Color(0xFF8C3D12), onPrimaryContainer = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF4A3628), onSecondaryContainer = Color(0xFFFFE3D2),
    tertiary = Color(0xFFE8743B),
    outline = Color(0xFF9C8E83), outlineVariant = Color(0xFF473C34), error = Color(0xFFFF8A7A),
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
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, shapes = Forme) {
        // Il fondo con la squadra è uno solo, sotto tutte le pagine.
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            SfondoSquadra()
            content()
        }
    }
}

/** Il filo di bordo che stacca le schede dal fondo. */
@Composable
fun bordoScheda() = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
