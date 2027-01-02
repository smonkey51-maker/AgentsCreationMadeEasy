package app.agenti

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * La foto in cima a una pagina: il titolo a sinistra sulla parete, la scrivania della squadra a destra, i tasti in alto.
 * È ancorata in basso: lo spazio in più in cima (l'orologio) è altra parete e gli oggetti non si ingrandiscono.
 */
@Composable
internal fun TestataFoto(@DrawableRes foto: Int, titolo: String, sotto: String?, colore: Color, tasti: @Composable () -> Unit) {
    // Col telefono di traverso l'altezza serve alla pagina.
    val basso = LocalConfiguration.current.screenHeightDp < 480
    Box(Modifier.fillMaxWidth()) {
        Image(painterResource(foto), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomEnd)
        Row(Modifier.statusBarsPadding().heightIn(min = if (basso) 88.dp else 188.dp).fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)) {
            Column(Modifier.fillMaxWidth(.5f).align(Alignment.CenterVertically)) {
                Text(
                    titolo, Modifier.semantics { heading() }, color = colore, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 32.sp, stepSize = 1.sp),
                )
                if (sotto != null) Text(sotto, color = colore, style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) { tasti() }
        }
    }
}

/** Il foglio della pagina, con gli angoli tondi: sale di 28 punti sopra la foto e si allunga di altrettanto, così in fondo non resta un vuoto. */
internal fun Modifier.foglioSullaFoto(): Modifier = layout { misurabile, v ->
    val su = 28.dp.roundToPx()
    val p = misurabile.measure(v.copy(minHeight = v.minHeight + su, maxHeight = v.maxHeight + su))
    layout(p.width, p.height - su) { p.place(0, -su) }
}.clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
