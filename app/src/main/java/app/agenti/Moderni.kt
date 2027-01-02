package app.agenti

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** La cascata si vede una volta per avvio: tornando a una schermata le schede sono già al loro posto. */
private var giaEntrate = false

/** Come in SELF: la scheda sale e si ingrandisce con una molla, una dopo l’altra; il valore si legge solo nel disegno, senza ricomporre. */
@Composable
fun Modifier.entra(indice: Int): Modifier {
    val p = remember { Animatable(if (giaEntrate) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (p.value == 1f) return@LaunchedEffect
        delay(minOf(indice * 60L, 300L))
        // Chi arriva dopo, scorrendo, è già al suo posto.
        giaEntrate = true
        p.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 180f))
    }
    return graphicsLayer {
        val v = p.value
        alpha = v.coerceIn(0f, 1f)
        translationY = (1f - v) * 40.dp.toPx()
        scaleX = 0.96f + 0.04f * v
        scaleY = scaleX
    }
}

/** Il flusso come passaggio di consegne: i visi degli agenti in ordine, uniti da una linea. [inCorso] è chi lavora adesso. */
@Composable
fun PercorsoFlusso(agenti: List<Pair<String, String>>, modifier: Modifier = Modifier, inCorso: Int? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        agenti.forEachIndexed { i, (nome, ruolo) ->
            if (i > 0) Box(Modifier.weight(1f).widthIn(min = 2.dp).height(2.dp).background(MaterialTheme.colorScheme.outlineVariant))
            val adesso = i == inCorso
            // Con tanti passi i visi si stringono: la riga deve starci intera.
            val misura = if (agenti.size > 6) 32.dp else 44.dp
            Box(Modifier.border(2.5.dp, if (adesso) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape).padding(3.dp)) {
                Volto(nome, ruolo, misura, Modifier.graphicsLayer { alpha = if (inCorso == null || i <= inCorso) 1f else .45f })
            }
        }
    }
}
