package app.agenti

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Appena c'è una build nuova la scarica e la installa da sola, dicendolo. Ci prova una volta per
 * build: se l'installazione viene annullata, poi propone il tasto invece di insistere.
 */
@Composable
fun AggiornamentoAutomatico(nuova: Update) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val memoria = remember { context.getSharedPreferences("auto_aggiornamento", Context.MODE_PRIVATE) }
    var consentito by remember { mutableStateOf(Updater.canInstall(context)) }
    var inCorso by remember { mutableStateOf(false) }
    var errore by remember { mutableStateOf<String?>(null) }
    var chiuso by remember(nuova.code) { mutableStateOf(false) }
    // Si torna dalle Impostazioni di Android con il permesso appena dato.
    LifecycleResumeEffect(Unit) {
        consentito = Updater.canInstall(context)
        onPauseOrDispose { }
    }

    fun avvia() {
        if (inCorso) return
        inCorso = true
        errore = null
        chiuso = false
        scope.launch {
            val app = context.applicationContext
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(app.cacheDir, "aggiornamento/${nuova.name}")
                    Updater.download(nuova, file)
                    Updater.install(app, file)
                }
            }.onSuccess { memoria.edit().putLong("tentata", nuova.code).apply() }
                .onFailure { errore = it.message ?: "Aggiornamento non riuscito"; inCorso = false }
        }
    }

    LaunchedEffect(nuova.code, consentito) {
        if (consentito && memoria.getLong("tentata", 0) < nuova.code) avvia()
    }

    if (chiuso) return
    AlertDialog(
        onDismissRequest = { if (!inCorso) chiuso = true },
        title = { Text(if (inCorso) "Sto aggiornando Agenti" else "Nuova versione di Agenti") },
        text = {
            Text(
                when {
                    inCorso -> "Scarico e installo la build ${nuova.code}. L’app si chiuderà da sola: la riapri dall’icona."
                    errore != null -> "$errore"
                    !consentito -> "Per aggiornarsi da sola, Agenti ha bisogno del permesso di installare app. Si dà una volta sola."
                    else -> "La build ${nuova.code} è pronta da installare."
                },
            )
        },
        confirmButton = {
            if (!inCorso) TextButton({ if (consentito) avvia() else Updater.askInstallPermission(context) }) {
                Text(if (consentito) "Aggiorna ora" else "Consenti")
            }
        },
        dismissButton = { TextButton({ chiuso = true }) { Text(if (inCorso) "Nascondi" else "Più tardi") } },
    )
}
