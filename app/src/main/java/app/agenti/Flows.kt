package app.agenti

import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FlowEditScreen(store: Store, slug: String, agents: List<Agent>, flow: Flow?, onBack: () -> Unit, onSaved: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(flow?.name.orEmpty()) }
    var steps by rememberSaveable { mutableStateOf(flow?.steps.orEmpty().filter { id -> agents.any { it.id == id } }) }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Testata(if (flow == null) "Nuovo flusso" else "Modifica flusso", onBack)
        },
        bottomBar = {
            val manca = when {
                name.isBlank() -> "Manca il nome"
                steps.isEmpty() -> "Aggiungi due agenti"
                steps.size == 1 -> "Aggiungi un altro agente"
                else -> null
            }
            Button(
                onClick = { store.saveFlow(slug, flow?.id, name, steps); onSaved() },
                enabled = manca == null,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp).heightIn(min = 56.dp),
            ) { Text(manca ?: "Salva flusso") }
        },
    ) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome del flusso") }, singleLine = true)
            TitoloSezione("Passi, in ordine")
            Text(
                "La risposta del primo agente passa al secondo, e così via. Tocca gli agenti qui sotto nell'ordine in cui devono lavorare.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            steps.forEachIndexed { i, id ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val a = agents.firstOrNull { it.id == id }
                    Volto(a?.name ?: id, a?.role.orEmpty(), 40.dp)
                    Text("${i + 1}. ${a?.name ?: id}", Modifier.weight(1f).padding(start = 12.dp))
                    TastoTesto("Togli") { steps = steps.filterIndexed { j, _ -> j != i } }
                }
            }
            TitoloSezione("Aggiungi un agente")
            if (agents.isEmpty()) Text("Prima crea almeno due agenti: un flusso li mette in fila.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            for (a in agents) Surface(
                onClick = { steps = steps + a.id }, shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow, border = bordoScheda(), modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Volto(a.name, a.role, 44.dp)
                    Text(a.name, Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleMedium)
                    Icon(painterResource(R.drawable.ic_piu), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Esecuzione guidata: un passo alla volta, incollando la risposta dell'AI per passarla al passo dopo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FlowRunScreen(store: Store, ctx: Ctx, agents: List<Agent>, flow: Flow, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    val steps = flow.steps.mapNotNull { id -> agents.firstOrNull { it.id == id } }
    // Il punto a cui si è arrivati resta sul telefono: tra un passo e l'altro si va nell'app dell'AI, e Android può chiudere questa.
    val ripreso = remember(flow.id) { store.progresso(ctx.slug, flow.id) }
    var request by remember(flow.id) { mutableStateOf(ripreso.first) }
    var outputs by remember(flow.id) { mutableStateOf(ripreso.second) }
    LaunchedEffect(flow.id, request, outputs) { store.salvaProgresso(ctx.slug, flow.id, request, outputs) }
    var picking by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val index = outputs.size
    val done = steps.size >= 2 && index >= steps.size
    val defaultLabel = remember(store.target()) { Share.label(context, store.target()) }

    fun text(): String {
        val agent = steps[index]
        val request = Prompt.flowRequest(request, steps.getOrNull(index - 1)?.name, outputs.lastOrNull())
        return Prompt.forAgent(agent, ctx, request, Sources.extras(context, store, ctx.slug, agent))
    }

    Scaffold(containerColor = Color.Transparent, topBar = {
        Testata(flow.name, onBack)
    }) { padding ->
        Column(Modifier.pagina(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (steps.size < 2) {
                Text("Questo flusso ha bisogno di almeno due agenti esistenti.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (!done) {
                val agent = steps[index]
                PercorsoFlusso(steps.map { it.name to it.role }, inCorso = index)
                TitoloSezione("Passo ${index + 1} di ${steps.size}: ${agent.name}")
                if (agent.role.isNotBlank()) Text(agent.role, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (index == 0) {
                    OutlinedTextField(request, { request = it }, Modifier.fillMaxWidth(), label = { Text("Richiesta") }, minLines = 3)
                } else {
                    OutlinedTextField(
                        outputs.last(), { outputs = outputs.dropLast(1) + it }, Modifier.fillMaxWidth(),
                        label = { Text("Risultato del passo precedente (si può correggere)") }, minLines = 4,
                    )
                }
                Button(
                    enabled = request.isNotBlank(),
                    onClick = { if (defaultLabel != null) Share.send(context, text(), store.target()) else picking = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (defaultLabel != null) "Invia a $defaultLabel" else "Invia a…") }
                OutlinedButton(onClick = {
                    val clip = clipboardText(context)
                    if (clip.isBlank()) toast(context, "Negli appunti non c'è testo") else outputs = outputs + clip.trim()
                }, modifier = Modifier.fillMaxWidth()) { Text("Incolla la risposta e vai avanti") }
                if (index > 0) {
                    TastoTesto("Torna al passo precedente") { outputs = outputs.dropLast(1) }
                    TastoTesto("Ricomincia") { outputs = emptyList() }
                }
            } else {
                PercorsoFlusso(steps.map { it.name to it.role })
                TitoloSezione("Flusso completato")
                OutlinedTextField(outputs.last(), {}, Modifier.fillMaxWidth(), readOnly = true, label = { Text("Risultato finale") }, minLines = 6)
                Button(onClick = { Share.copy(context, outputs.last()) }, modifier = Modifier.fillMaxWidth()) { Text("Copia il risultato") }
                OutlinedButton(onClick = { outputs = emptyList() }) { Text("Ricomincia") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) { Text("Modifica") }
                OutlinedButton(onClick = { confirmDelete = true }) { Text("Elimina") }
            }
        }
    }
    if (picking && steps.size >= 2 && !done) SendDialog(
        onDismiss = { picking = false },
        onCopy = { picking = false; Share.copy(context, text()) },
        onPick = { pkg -> picking = false; Share.send(context, text(), pkg) },
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Eliminare «${flow.name}»?") },
        text = { Text("Gli agenti restano: si toglie solo la sequenza.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Elimina") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annulla") } },
    )
}

internal fun clipboardText(context: Context): String =
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
        .primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
