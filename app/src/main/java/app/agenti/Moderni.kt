package app.agenti

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Ingresso a cascata: ogni elemento sale e appare con un piccolo ritardo in più del precedente. */
@Composable
fun Modifier.entra(indice: Int): Modifier {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(minOf(indice, 10) * 55L)
        p.animateTo(1f, tween(360))
    }
    return this.alpha(p.value).graphicsLayer { translationY = (1f - p.value) * 22.dp.toPx() }
}

private val TINTE = listOf(
    Color(0xFFE8743B), Color(0xFFD9A441), Color(0xFF6FA287), Color(0xFF5E9BC7), Color(0xFFB07CC6), Color(0xFFD0687C),
)

/** Tondo colorato con l'iniziale: il colore dipende dal nome, quindi resta sempre lo stesso. */
@Composable
fun Avatar(nome: String, misura: androidx.compose.ui.unit.Dp = 44.dp) {
    val colore = TINTE[(nome.hashCode().and(0x7fffffff)) % TINTE.size]
    Box(Modifier.size(misura).clip(CircleShape).background(colore.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
        Text(nome.trim().take(1).uppercase(), color = colore, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    }
}

/** Il flusso come percorso a tappe: un tondo numerato per ogni agente, uniti da una linea. */
@Composable
fun PercorsoFlusso(passi: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until passi) {
            if (i > 0) Box(Modifier.weight(1f).height(2.dp).background(MaterialTheme.colorScheme.outlineVariant))
            Box(Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
