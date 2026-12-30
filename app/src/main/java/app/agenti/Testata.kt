package app.agenti

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

/** Una pagina che scorre fino al bordo in basso e si accorcia quando si apre la tastiera. */
@Composable
fun Modifier.pagina(margini: PaddingValues): Modifier =
    padding(top = margini.calculateTopPadding()).imePadding().verticalScroll(rememberScrollState()).padding(bottom = margini.calculateBottomPadding())

/** La scheda in evidenza: dal quasi nero all'arancio, col testo bianco, di giorno e di notte. */
@Composable
fun Eroe(modifier: Modifier = Modifier, contenuto: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(36.dp)
    Column(
        modifier.fillMaxWidth().clip(forma)
            .background(Brush.verticalGradient(listOf(Color(0xFF2A1105), Color(0xFF8C3D12), Color(0xFFC25A22))))
            .border(1.dp, Color.White.copy(alpha = 0.28f), forma)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = contenuto,
    )
}
