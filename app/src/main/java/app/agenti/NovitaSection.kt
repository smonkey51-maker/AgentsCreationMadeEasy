package app.agenti

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val fmtData = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

/** Data come "12 dic 2026"; il testo originale se non si legge. */
fun dataNovita(iso: String): String = runCatching { LocalDate.parse(iso).format(fmtData) }.getOrDefault(iso)

/** Elenco delle versioni pubblicate con le note, scaricato dalle Release alla prima apertura. */
@Composable
fun NovitaSection(token: String) {
    var aperta by remember { mutableStateOf(false) }
    var elenco by remember { mutableStateOf<List<Novita>?>(null) }
    var errore by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(aperta) {
        if (aperta && elenco == null) {
            runCatching { withContext(Dispatchers.IO) { Updater.novita(token) } }
                .onSuccess { elenco = it; errore = null }
                .onFailure { errore = it.message ?: "Non riesco a leggere le versioni" }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { aperta = !aperta }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(if (aperta) "Nascondi le novità" else "Novità delle versioni")
        }
        if (aperta) {
            errore?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            val lista = elenco
            if (lista == null && errore == null) Text("Carico…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            lista?.forEach { n ->
                Column(Modifier.padding(bottom = 6.dp)) {
                    Text("Build ${n.build} · ${dataNovita(n.data)}", fontWeight = FontWeight.SemiBold)
                    if (n.testo.isNotBlank()) Text(n.testo, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
