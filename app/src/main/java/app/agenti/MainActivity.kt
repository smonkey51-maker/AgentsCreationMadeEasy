package app.agenti

import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AgentiTheme { App(Store(applicationContext)) } }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data class Detail(val id: String) : Screen
    data class Edit(val id: String?) : Screen
    data object Contexts : Screen
    data object Settings : Screen
}

@Composable
private fun App(store: Store) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var contexts by remember { mutableStateOf(store.contexts()) }
    var active by remember { mutableStateOf(store.activeSlug()) }
    var agents by remember { mutableStateOf(store.agents(active)) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var update by remember { mutableStateOf<Update?>(null) }

    // Con il token salvato, all'apertura controlla in silenzio se c'è una versione nuova.
    LaunchedEffect(Unit) {
        val token = Secret(context, "github").get() ?: return@LaunchedEffect
        update = withContext(Dispatchers.IO) { runCatching { Updater.check(token, Updater.installedBuild(context)) }.getOrNull() }
    }

    // Rilegge i dati dal disco e aggiorna il widget sulla home.
    fun reload() {
        contexts = store.contexts(); active = store.activeSlug(); agents = store.agents(active)
        scope.launch { AgentsWidget().updateAll(context) }
    }

    val current = contexts.firstOrNull { it.slug == active } ?: contexts.first()
    BackHandler(screen != Screen.Home) { screen = Screen.Home }

    when (val s = screen) {
        Screen.Home -> HomeScreen(current, agents, update,
            onOpen = { screen = Screen.Detail(it.id) },
            onSettings = { screen = Screen.Settings },
            onNew = { screen = Screen.Edit(null) },
            onContexts = { screen = Screen.Contexts })
        is Screen.Detail -> {
            val agent = agents.firstOrNull { it.id == s.id }
            if (agent == null) screen = Screen.Home else DetailScreen(store, agent, current,
                onBack = { screen = Screen.Home },
                onEdit = { screen = Screen.Edit(agent.id) },
                onDelete = { store.deleteAgent(active, agent.id); reload(); screen = Screen.Home })
        }
        is Screen.Edit -> EditScreen(store, agents.firstOrNull { it.id == s.id },
            onBack = { screen = Screen.Home },
            onSave = { name, role, text ->
                store.saveAgent(active, s.id, name, role, text); reload(); screen = Screen.Home
            })
        Screen.Settings -> SettingsScreen(store, update, onFound = { update = it }, onBack = { screen = Screen.Home })
        Screen.Contexts -> ContextsScreen(store, contexts, current,
            onBack = { screen = Screen.Home },
            onChanged = { reload() })
    }
}

private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(ctx: Ctx, agents: List<Agent>, update: Update?, onOpen: (Agent) -> Unit, onSettings: () -> Unit, onNew: () -> Unit, onContexts: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ctx.name) },
                actions = {
                    TextButton(onClick = onContexts) { Text("Contesti") }
                    TextButton(onClick = onSettings) { Text("Impostazioni") }
                },
            )
        },
        bottomBar = {
            Button(onClick = onNew, modifier = Modifier.fillMaxWidth().padding(16.dp)) { Text("Nuovo agente") }
        },
    ) { padding ->
        if (agents.isEmpty()) {
            Text("Nessun agente in questo contesto.", Modifier.padding(padding).padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(vertical = 8.dp)) {
                if (update != null) item {
                    TextButton(onClick = onSettings, modifier = Modifier.padding(horizontal = 8.dp)) { Text("Disponibile la build ${update.code}: aggiorna") }
                }
                items(agents, key = { it.id }) { agent ->
                    ListItem(
                        headlineContent = { Text(agent.name) },
                        supportingContent = { if (agent.role.isNotBlank()) Text(agent.role) },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                        modifier = Modifier.clickable { onOpen(agent) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailScreen(store: Store, agent: Agent, ctx: Ctx, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    var request by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val defaultLabel = Share.label(context, store.target())
    val text = Prompt.forAgent(agent, ctx, request)
    fun send() = Share.send(context, text, store.target())
    Scaffold(topBar = {
        TopAppBar(title = { Text(agent.name) }, navigationIcon = { TextButton(onClick = onBack) { Text("Indietro") } })
    }) { padding ->
        Column(Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (agent.role.isNotBlank()) Text(agent.role, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(agent.instructions)
            OutlinedTextField(request, { request = it }, Modifier.fillMaxWidth(), label = { Text("Richiesta (facoltativa)") }, minLines = 3)
            Button(onClick = { if (defaultLabel != null) send() else picking = true }, modifier = Modifier.fillMaxWidth()) {
                Text(if (defaultLabel != null) "Invia a $defaultLabel" else "Invia a…")
            }
            if (defaultLabel != null) TextButton(onClick = { picking = true }) { Text("Scegli un'altra app") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) { Text("Modifica") }
                OutlinedButton(onClick = { confirmDelete = true }) { Text("Elimina") }
            }
        }
    }
    if (picking) SendDialog(onDismiss = { picking = false }, onCopy = { picking = false; Share.copy(context, text) }, onPick = { pkg -> picking = false; Share.send(context, text, pkg) })
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Eliminare «${agent.name}»?") },
        text = { Text("Il file dell'agente viene rimosso da questo contesto.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Elimina") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annulla") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditScreen(store: Store, agent: Agent?, onBack: () -> Unit, onSave: (String, String, String) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(agent?.name.orEmpty()) }
    var role by remember { mutableStateOf(agent?.role.orEmpty()) }
    var text by remember { mutableStateOf(agent?.instructions.orEmpty()) }
    var idea by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    val defaultLabel = Share.label(context, store.target())
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (agent == null) "Nuovo agente" else "Modifica agente") },
            navigationIcon = { TextButton(onClick = onBack) { Text("Indietro") } },
        )
    }, bottomBar = {
        Button(
            onClick = { onSave(name, role, text) },
            enabled = name.isNotBlank() && text.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) { Text("Salva") }
    }) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (agent == null) {
                Text("Far scrivere l'agente a un'AI", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(idea, { idea = it }, Modifier.fillMaxWidth(), label = { Text("Che attività deve fare?") }, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (defaultLabel != null) Share.send(context, Prompt.forNewAgent(idea), store.target()) else picking = true }, enabled = idea.isNotBlank()) {
                        Text(if (defaultLabel != null) "Invia a $defaultLabel" else "Invia a…")
                    }
                    OutlinedButton(onClick = {
                        val clip = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                            .primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        val parsed = AgentFile.parseLoose(clip)
                        if (parsed == null || parsed.body.isBlank()) toast(context, "Negli appunti non c'è un agente nel formato giusto")
                        else { name = parsed.fields["name"].orEmpty(); role = parsed.fields["role"].orEmpty(); text = parsed.body }
                    }) { Text("Incolla agente") }
                }
                Text("Copia la risposta dell'AI e premi «Incolla agente», oppure scrivi l'agente a mano qui sotto.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true)
            OutlinedTextField(role, { role = it }, Modifier.fillMaxWidth(), label = { Text("Cosa fa, in una frase") })
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Istruzioni") }, minLines = 8)
        }
    }
    if (picking) SendDialog(onDismiss = { picking = false }, onCopy = { picking = false; Share.copy(context, Prompt.forNewAgent(idea)) }, onPick = { pkg -> picking = false; Share.send(context, Prompt.forNewAgent(idea), pkg) })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContextsScreen(store: Store, contexts: List<Ctx>, current: Ctx, onBack: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    var name by remember(current.slug) { mutableStateOf(current.name) }
    var notes by remember(current.slug) { mutableStateOf(current.notes) }
    var duplicating by remember { mutableStateOf(false) }
    var copyName by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) runCatching { context.contentResolver.openOutputStream(uri)!!.use { store.exportContext(current.slug, it) } }
            .onSuccess { toast(context, "Contesto esportato") }.onFailure { toast(context, "Esportazione non riuscita") }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { context.contentResolver.openInputStream(uri)!!.use { store.importContext(it) } }
            .onSuccess { store.setActive(it); onChanged(); toast(context, "Contesto importato") }
            .onFailure { toast(context, it.message ?: "Importazione non riuscita") }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Contesti") }, navigationIcon = { TextButton(onClick = onBack) { Text("Indietro") } })
    }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (c in contexts) ListItem(
                headlineContent = { Text(c.name) },
                supportingContent = { if (c.slug == current.slug) Text("Attivo, usato dal widget") },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                modifier = Modifier.clickable { store.setActive(c.slug); onChanged() },
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome del contesto") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Regole del contesto, aggiunte a ogni agente") }, minLines = 4)
                Button(onClick = { store.saveContext(current.slug, name.ifBlank { current.name }, notes); onChanged() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Salva contesto")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { copyName = current.name + " copia"; duplicating = true }) { Text("Duplica") }
                    OutlinedButton(onClick = { export.launch("contesto-${current.slug}.zip") }) { Text("Esporta") }
                    OutlinedButton(onClick = { import.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }) { Text("Importa") }
                }
                if (contexts.size > 1) TextButton(onClick = { confirmDelete = true }) { Text("Elimina questo contesto") }
            }
        }
    }
    if (duplicating) AlertDialog(
        onDismissRequest = { duplicating = false },
        title = { Text("Duplica contesto") },
        text = { OutlinedTextField(copyName, { copyName = it }, label = { Text("Nome del nuovo contesto") }, singleLine = true) },
        confirmButton = {
            TextButton(enabled = copyName.isNotBlank(), onClick = {
                duplicating = false
                store.setActive(store.createContext(copyName, current.slug)); onChanged()
            }) { Text("Duplica") }
        },
        dismissButton = { TextButton(onClick = { duplicating = false }) { Text("Annulla") } },
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Eliminare «${current.name}»?") },
        text = { Text("Vengono rimossi anche tutti i suoi agenti.") },
        confirmButton = {
            TextButton(onClick = {
                confirmDelete = false
                store.deleteContext(current.slug); onChanged(); onBack()
            }) { Text("Elimina") }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annulla") } },
    )
}

@Composable
private fun SendDialog(onDismiss: () -> Unit, onCopy: () -> Unit, onPick: (String?) -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invia a") },
        text = {
            Column {
                for (t in Share.installed(context)) TextButton(onClick = { onPick(t.pkg) }, modifier = Modifier.fillMaxWidth()) { Text(t.label) }
                TextButton(onClick = { onPick(null) }, modifier = Modifier.fillMaxWidth()) { Text("Altre app") }
                TextButton(onClick = onCopy, modifier = Modifier.fillMaxWidth()) { Text("Copia il testo") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(store: Store, found: Update?, onFound: (Update?) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val secret = remember { Secret(context, "github") }
    var targetPkg by remember { mutableStateOf(store.target()) }
    var token by remember { mutableStateOf("") }
    var hasToken by remember { mutableStateOf(secret.get() != null) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Impostazioni") }, navigationIcon = { TextButton(onClick = onBack) { Text("Indietro") } })
    }) { padding ->
        Column(Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("App a cui inviare gli agenti", style = MaterialTheme.typography.titleSmall)
            for ((pkg, label) in listOf<Pair<String?, String>>(null to "Chiedi ogni volta") + Share.installed(context).map { it.pkg to it.label }) {
                Row(Modifier.fillMaxWidth().clickable { store.setTarget(pkg); targetPkg = pkg }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = targetPkg == pkg, onClick = { store.setTarget(pkg); targetPkg = pkg })
                    Text(label)
                }
            }

            Text("Aggiornamenti", style = MaterialTheme.typography.titleSmall)
            Text("Versione installata ${Updater.installedName(context)}, build ${Updater.installedBuild(context)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!hasToken) {
                Text(
                    "Il repo è privato: incolla un token di GitHub con sola lettura dei contenuti (Contents: Read-only) per ${Updater.REPO}. Resta sul telefono, cifrato.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(token, { token = it }, Modifier.fillMaxWidth(), label = { Text("Token GitHub") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                Button(enabled = token.isNotBlank(), onClick = { secret.set(token); token = ""; hasToken = true; status = null }) { Text("Salva token") }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !busy, onClick = {
                        scope.launch {
                            busy = true; status = "Controllo in corso…"
                            val r = withContext(Dispatchers.IO) { runCatching { Updater.check(secret.get().orEmpty(), Updater.installedBuild(context)) } }
                            busy = false
                            r.onSuccess { onFound(it); status = if (it == null) "Hai già l'ultima versione." else "Disponibile la build ${it.code}." }
                                .onFailure { status = it.message ?: "Controllo non riuscito" }
                        }
                    }) { Text("Controlla aggiornamenti") }
                    TextButton(onClick = { secret.set(null); hasToken = false; onFound(null); status = null }) { Text("Rimuovi token") }
                }
            }
            status?.let { Text(it) }
            if (found != null && hasToken) Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                if (!Updater.canInstall(context)) {
                    status = "Consenti ad Agenti di installare app, poi torna qui e riprova."
                    Updater.askInstallPermission(context)
                    return@Button
                }
                scope.launch {
                    busy = true; status = "Download in corso…"
                    val file = File(context.cacheDir, "aggiornamento/${found.name}")
                    val r = withContext(Dispatchers.IO) { runCatching { Updater.download(secret.get().orEmpty(), found, file); Updater.install(context, file) } }
                    busy = false
                    status = r.exceptionOrNull()?.let { it.message ?: "Aggiornamento non riuscito" } ?: "Conferma l'installazione quando Android lo chiede."
                }
            }) { Text("Scarica e installa la build ${found.code}") }
        }
    }
}
