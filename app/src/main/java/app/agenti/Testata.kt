package app.agenti

import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Tasto tondo col filo di bordo, per le azioni della testata. */
@Composable
fun TastoTondo(icona: Int, descrizione: String, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick, Modifier.size(48.dp), border = bordoScheda(),
        colors = IconButtonDefaults.outlinedIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) { Icon(painterResource(icona), descrizione) }
}

/** Titolo al centro fra i due tasti tondi. */
@Composable
fun Testata(
    titolo: String,
    onIndietro: (() -> Unit)? = null,
    modifier: Modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
    sotto: String? = null,
    sinistra: (@Composable () -> Unit)? = null,
    destra: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp)) {
            if (onIndietro != null) TastoTondo(R.drawable.ic_indietro, "Indietro", onIndietro) else sinistra?.invoke()
        }
        Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(titolo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (sotto != null) Text(
                sotto, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
        Box(Modifier.size(48.dp)) { destra?.invoke() }
    }
}

/** Un tasto di solo testo che parte dal margine, in riga con quello che ha sopra. */
@Composable
fun TastoTesto(testo: String, modifier: Modifier = Modifier, colore: Color = Color.Unspecified, onClick: () -> Unit) =
    TextButton(onClick, modifier.widthIn(min = 1.dp).heightIn(min = 48.dp), contentPadding = PaddingValues(0.dp)) { Text(testo, color = colore) }

/** Il titolo di un gruppo: più grande del testo e staccato da quello che viene prima. */
@Composable
fun TitoloSezione(testo: String, modifier: Modifier = Modifier) = Text(
    testo, modifier.padding(top = 12.dp).semantics { heading() },
    style = MaterialTheme.typography.titleMedium, fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold,
)

/** Una pagina che scorre fino al bordo in basso e si accorcia quando si apre la tastiera. */
@Composable
fun Modifier.pagina(margini: PaddingValues): Modifier =
    padding(top = margini.calculateTopPadding()).imePadding().verticalScroll(rememberScrollState()).padding(bottom = margini.calculateBottomPadding())

/** La scheda in evidenza: il tesserino dell'agente, arancio scuro con l'asola in alto, il viso e il testo bianco. */
@Composable
fun Eroe(modifier: Modifier = Modifier, viso: @Composable () -> Unit, contenuto: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(32.dp)
    Column(
        modifier.fillMaxWidth().clip(forma).background(Brush.linearGradient(listOf(Color(0xFF9C4317), Color(0xFF5A220B))))
            .border(1.dp, Color.White.copy(alpha = .14f), forma).padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 20.dp),
    ) {
        // L'asola del laccetto.
        Box(Modifier.align(Alignment.CenterHorizontally).size(52.dp, 9.dp).background(Color.Black.copy(alpha = .35f), CircleShape))
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.border(3.dp, Color(0xFFFFE0CC), CircleShape).padding(3.dp)) { viso() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp), content = contenuto)
        }
    }
}
