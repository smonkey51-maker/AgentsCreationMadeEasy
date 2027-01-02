package app.agenti

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.imePadding
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import android.Manifest
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Icon
import androidx.compose.material3.FloatingActionButton
import androidx.compose.foundation.shape.CircleShape
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Surface
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        AggiornaDaSola.avvia(this)
        enableEdgeToEdge()
        Scorciatoie.aggiorna(this)
        setContent { AgentiTheme { App(Store(applicationContext)) } }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data class Detail(val id: String) : Screen
    data class Edit(val id: String?) : Screen
    data object Contexts : Screen
    data object Settings : Screen
    data class FlowEdit(val id: String?) : Screen
    data class FlowRun(val id: String) : Screen
}

private val SalvaSchermata = listSaver<Screen, String?>(
    save = { s ->
        when (s) {
            Screen.Home -> listOf("home", null)
            is Screen.Detail -> listOf("agente", s.id)
            is Screen.Edit -> listOf("modifica", s.id)
            Screen.Contexts -> listOf("contesti", null)
            Screen.Settings -> listOf("impostazioni", null)
            is Screen.FlowEdit -> listOf("modifica-flusso", s.id)
            is Screen.FlowRun -> listOf("flusso", s.id)
        }
    },
    restore = { (nome, id) ->
        when (nome) {
            "agente" -> Screen.Detail(id!!)
            "modifica" -> Screen.Edit(id)
            "contesti" -> Screen.Contexts
            "impostazioni" -> Screen.Settings
            "modifica-flusso" -> Screen.FlowEdit(id)
            "flusso" -> Screen.FlowRun(id!!)
            else -> Screen.Home
        }
    },
)

@Composable
internal fun App(store: Store) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var contexts by remember { mutableStateOf(store.contexts()) }
    var active by remember { mutableStateOf(store.activeSlug()) }
    var agents by remember { mutableStateOf(store.agents(active)) }
    var flows by remember { mutableStateOf(store.flows(active)) }
    // Se Android chiude l'app mentre si è in quella dell'AI, si riparte da dove si era.
    var screen by rememberSaveable(stateSaver = SalvaSchermata) { mutableStateOf<Screen>(Screen.Home) }
    var update by remember { mutableStateOf<Update?>(null) }

    // All'apertura controlla in silenzio se c'è una versione nuova.
    LaunchedEffect(Unit) {
        update = withContext(Dispatchers.IO) { runCatching { Updater.check(Updater.installedBuild(context)) }.getOrNull() }
    }

    update?.let { nuova ->
        PropostaAggiornamento(nuova.code, { update = null }) { ctx ->
            val file = File(ctx.cacheDir, "aggiornamento/${nuova.name}")
            Updater.download(nuova, file)
            Updater.install(ctx, file)
        }
    }

    // Rilegge i dati dal disco e aggiorna il widget sulla home.
    fun reload() {
        contexts = store.contexts(); active = store.activeSlug(); agents = store.agents(active); flows = store.flows(active)
        scope.launch { AgentsWidget().updateAll(context) }
        scope.launch(Dispatchers.IO) { Scorciatoie.aggiorna(context) }
    }

    val current = contexts.firstOrNull { it.slug == active } ?: contexts.first()
    // Dalla modifica si torna a quello che si stava modificando, non alla Home.
    fun indietro() {
        val s = screen
        screen = when {
            s is Screen.Edit && s.id != null -> Screen.Detail(s.id)
            s is Screen.FlowEdit && s.id != null -> Screen.FlowRun(s.id)
            else -> Screen.Home
        }
    }
    BackHandler(screen != Screen.Home) { indietro() }

    // La schermata nuova arriva in dissolvenza, salendo di poco.
    AnimatedContent(
        screen,
        transitionSpec = { (fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 24 }) togetherWith fadeOut(tween(90)) },
        label = "schermata",
    ) { s -> when (s) {
        Screen.Home -> HomeScreen(store, current, agents, flows,
            onFlow = { screen = Screen.FlowRun(it.id) },
            onNewFlow = { screen = Screen.FlowEdit(null) },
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
            onBack = { indietro() },
            onSave = { name, role, text, days ->
                store.saveAgent(active, s.id, name, role, text, days); reload(); indietro()
            })
        is Screen.FlowEdit -> FlowEditScreen(store, active, agents, flows.firstOrNull { it.id == s.id },
            onBack = { indietro() }, onSaved = { reload(); indietro() })
        is Screen.FlowRun -> {
            val flow = flows.firstOrNull { it.id == s.id }
            if (flow == null) screen = Screen.Home else FlowRunScreen(store, current, agents, flow,
                onBack = { screen = Screen.Home },
                onEdit = { screen = Screen.FlowEdit(flow.id) },
                onDelete = { store.deleteFlow(active, flow.id); reload(); screen = Screen.Home })
        }
        Screen.Settings -> SettingsScreen(store, onFound = { update = it }, onBack = { screen = Screen.Home })
        Screen.Contexts -> ContextsScreen(store, contexts, current,
            onBack = { screen = Screen.Home },
            onChanged = { reload() })
    } }
}

internal fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

/** Chi aspetta che la squadra cominci. */
private val SEDIE_VUOTE = listOf("Ada" to "Scrive testi", "Bruno" to "Cucina", "Cora" to "Programmazione")

@Composable
private fun HomeScreen(store: Store, ctx: Ctx, agents: List<Agent>, flows: List<Flow>, onFlow: (Flow) -> Unit, onNewFlow: () -> Unit, onOpen: (Agent) -> Unit, onSettings: () -> Unit, onNew: () -> Unit, onContexts: () -> Unit) {
    val tocco = LocalHapticFeedback.current
    val piuUsato = remember(agents, ctx.slug) { agents.maxByOrNull { store.usi(ctx.slug, it.id) }?.takeIf { store.usi(ctx.slug, it.id) > 0 } }
    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            // Senza agenti il tasto per crearne uno è già al centro della pagina.
            if (agents.isNotEmpty()) FloatingActionButton(
                onClick = { tocco.performHapticFeedback(HapticFeedbackType.ContextClick); onNew() },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { Icon(painterResource(R.drawable.ic_piu), "Nuovo agente") }
        },
    ) { padding ->
        val sera = isSystemInDarkTheme()
        Column(Modifier.fillMaxSize()) {
        TestataFoto(
            if (sera) R.drawable.foto_ufficio_sera else R.drawable.foto_ufficio, "Agenti",
            ctx.name + " · " + if (agents.size == 1) "1 agente" else "${agents.size} agenti", if (sera) Color.White else Color(0xFF33160A),
        ) {
            TastoTondo(R.drawable.ic_persone, "Contesti", onContexts)
            TastoTondo(R.drawable.ic_impostazioni, "Impostazioni", onSettings)
        }
        Box(Modifier.weight(1f).foglioSullaFoto().background(MaterialTheme.colorScheme.background)) {
        SfondoSquadra()
        LazyColumn(
            // Si scorre fino al bordo in basso, sotto il tasto e la barra di Android.
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp + padding.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (piuUsato != null) item {
                Eroe(Modifier.clickable { onOpen(piuUsato) }.rimbalzo(), viso = { Volto(piuUsato.name, piuUsato.role, 104.dp) }) {
                    Text("Usato più spesso", color = Color(0xFFFFE0CC), style = MaterialTheme.typography.labelLarge)
                    Text(piuUsato.name, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    if (piuUsato.role.isNotBlank()) Text(piuUsato.role, color = Color(0xFFFFF0E6), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (agents.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilaVolti(SEDIE_VUOTE, 84.dp, Modifier.padding(bottom = 12.dp), occhiChiusi = true)
                    Text("Ancora nessun agente", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Un agente è un insieme di istruzioni da mandare alla tua AI con un tocco.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Button(onNew, Modifier.padding(top = 8.dp).heightIn(min = 56.dp)) { Text("Crea il primo agente") }
                }
            }
            // Il più usato è già in evidenza qui sopra.
            itemsIndexed(agents.filter { it != piuUsato }, key = { _, a -> a.id }) { i, agent ->
                Surface(
                    onClick = { tocco.performHapticFeedback(HapticFeedbackType.ContextClick); onOpen(agent) },
                    shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, border = bordoScheda(),
                    modifier = Modifier.fillMaxWidth().entra(i).animateItem().rimbalzo(),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Volto(agent.name, agent.role, 60.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(agent.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            // Se il nome è già il mestiere non si ripete.
                            val mestiere = Mestiere.di(agent.name, agent.role).nome
                            if (!mestiere.equals(agent.name.trim(), ignoreCase = true)) Text(mestiere, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            if (agent.role.isNotBlank()) Text(agent.role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (flows.isNotEmpty()) item {
                TitoloSezione("Flussi")
            }
            itemsIndexed(flows, key = { _, f -> "flusso-" + f.id }) { i, flow ->
                Surface(
                    onClick = { tocco.performHapticFeedback(HapticFeedbackType.ContextClick); onFlow(flow) },
                    shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, border = bordoScheda(),
                    modifier = Modifier.fillMaxWidth().entra(agents.size + i).animateItem().rimbalzo(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(flow.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${flow.steps.size} passi", Modifier.padding(start = 12.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PercorsoFlusso(flow.steps.map { id -> agents.firstOrNull { it.id == id }.let { (it?.name ?: id) to it?.role.orEmpty() } })
                    }
                }
            }
            if (agents.size >= 2) item {
                TastoTesto("Nuovo flusso", onClick = onNewFlow)
            }
        }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailScreen(store: Store, agent: Agent, ctx: Ctx, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    var request by rememberSaveable { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val defaultLabel = remember(store.target()) { Share.label(context, store.target()) }
    // Memoria, documenti e agenda si leggono al momento dell'invio, così il testo è sempre aggiornato.
    fun text() = Prompt.forAgent(agent, ctx, request, Sources.extras(context, store, ctx.slug, agent))
    val tocco = LocalHapticFeedback.current
    fun send() { tocco.performHapticFeedback(HapticFeedbackType.LongPress); store.usato(ctx.slug, agent.id); Share.send(context, text(), store.target()) }
    var memory by rememberSaveable(agent.id) { mutableStateOf(store.memory(ctx.slug, agent.id)) }
    var attachments by remember(agent.id) { mutableStateOf(store.attachments(ctx.slug, agent.id)) }
    val pickDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val doc = runCatching { Sources.readDocument(context, uri, store.maxFile) }.getOrNull()
            if (doc == null) toast(context, "Il file non è un testo leggibile o supera 256 KB")
            else { store.addAttachment(ctx.slug, agent.id, doc.name, doc.text); attachments = store.attachments(ctx.slug, agent.id) }
        }
    }
    Scaffold(containerColor = Color.Transparent, topBar = {
        Testata(agent.name, onBack)
    }) { padding ->
        Column(Modifier.pagina(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Eroe(viso = { Volto(agent.name, agent.role, 104.dp) }) {
                Text(Mestiere.di(agent.name, agent.role).nome, color = Color(0xFFFFE0CC), style = MaterialTheme.typography.labelLarge)
                Text(agent.role.ifBlank { agent.name }, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(request, { request = it }, Modifier.fillMaxWidth(), label = { Text("Cosa ti serve adesso? (facoltativo)") }, minLines = 3)
            Button(onClick = { if (defaultLabel != null) send() else picking = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(if (defaultLabel != null) "Invia a $defaultLabel" else "Invia a…", style = MaterialTheme.typography.titleMedium)
            }
            if (defaultLabel != null) TastoTesto("Scegli un'altra app") { picking = true }
            TitoloSezione("Istruzioni")
            Text("Partono insieme alla tua richiesta.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = bordoScheda(), modifier = Modifier.fillMaxWidth(),
            ) { Text(agent.instructions, Modifier.padding(16.dp)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) { Text("Modifica") }
                OutlinedButton(onClick = { confirmDelete = true }) { Text("Elimina") }
            }

            TitoloSezione("Memoria")
            Text(
                "Note che l'agente porta con sé a ogni invio: preferenze, decisioni, cose da non rifare.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(memory, { memory = it }, Modifier.fillMaxWidth(), label = { Text("Cosa deve ricordare") }, minLines = 3)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { store.saveMemory(ctx.slug, agent.id, memory); toast(context, "Memoria salvata") }) { Text("Salva") }
                OutlinedButton(onClick = {
                    val clip = clipboardText(context).trim()
                    if (clip.isEmpty()) toast(context, "Negli appunti non c'è testo")
                    else { memory = (memory.trim() + "\n" + clip).trim(); store.saveMemory(ctx.slug, agent.id, memory) }
                }) { Text("Aggiungi dagli appunti") }
            }

            TitoloSezione("Documenti")
            Text(
                "File di testo allegati all'agente, anche da Google Drive: i Documenti Google vengono letti come testo.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for (doc in attachments) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(doc.name, Modifier.weight(1f))
                TastoTesto("Togli") { store.deleteAttachment(ctx.slug, agent.id, doc.name); attachments = store.attachments(ctx.slug, agent.id) }
            }
            OutlinedButton(onClick = { pickDocument.launch(arrayOf("text/*", "application/json", "application/vnd.google-apps.document")) }) { Text("Aggiungi documento") }

            if (agent.agendaDays > 0) {
                TitoloSezione("Agenda")
                Text(
                    if (Sources.canReadCalendar(context)) "A ogni invio si aggiungono gli eventi dei prossimi ${agent.agendaDays} giorni."
                    else "L'agente include l'agenda, ma manca il permesso al calendario: riattivalo da Modifica.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (picking) SendDialog(onDismiss = { picking = false }, onCopy = { picking = false; Share.copy(context, text()) }, onPick = { pkg -> picking = false; store.usato(ctx.slug, agent.id); Share.send(context, text(), pkg) })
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
private fun EditScreen(store: Store, agent: Agent?, onBack: () -> Unit, onSave: (String, String, String, Int) -> Unit) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(agent?.name.orEmpty()) }
    var role by rememberSaveable { mutableStateOf(agent?.role.orEmpty()) }
    var text by rememberSaveable { mutableStateOf(agent?.instructions.orEmpty()) }
    var idea by rememberSaveable { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    var agenda by rememberSaveable { mutableStateOf((agent?.agendaDays ?: 0) > 0) }
    val defaultLabel = remember(store.target()) { Share.label(context, store.target()) }
    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) { agenda = false; toast(context, "Senza il permesso al calendario l'agenda non si può includere") }
    }
    Scaffold(containerColor = Color.Transparent, topBar = {
        Testata(if (agent == null) "Nuovo agente" else "Modifica agente", onBack)
    }, bottomBar = {
        val manca = when {
            name.isBlank() && text.isBlank() -> "Mancano il nome e le istruzioni"
            name.isBlank() -> "Manca il nome"
            text.isBlank() -> "Mancano le istruzioni"
            else -> null
        }
        Button(
            onClick = { onSave(name, role, text, if (agenda) 7 else 0) },
            enabled = manca == null,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp).heightIn(min = 56.dp),
        ) { Text(manca ?: "Salva") }
    }) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (agent == null) {
                TitoloSezione("Fallo scrivere a un'AI")
                Text("1. Scrivi cosa deve fare e invialo.\n2. Copia la risposta dell'AI.\n3. Torna qui e tocca «Incolla la risposta»: i campi si riempiono da soli.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(idea, { idea = it }, Modifier.fillMaxWidth(), label = { Text("Cosa deve fare?") }, minLines = 2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (defaultLabel != null) Share.send(context, Prompt.forNewAgent(idea), store.target()) else picking = true }, enabled = idea.isNotBlank()) {
                        Text(if (defaultLabel != null) "Invia a $defaultLabel" else "Invia a…")
                    }
                    OutlinedButton(onClick = {
                        val parsed = AgentFile.parseLoose(clipboardText(context))
                        if (parsed == null || parsed.body.isBlank()) toast(context, "Negli appunti non c'è la risposta dell'AI: copiala tutta e riprova")
                        else { name = parsed.fields["name"].orEmpty(); role = parsed.fields["role"].orEmpty(); text = parsed.body }
                    }) { Text("Incolla la risposta") }
                }
                TitoloSezione("Oppure scrivilo tu")
            }
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true)
            // Il viso arriva mentre si scrive: dice subito che mestiere ha capito l'app.
            if (name.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Volto(name, role, 72.dp)
                Text("Mestiere: ${Mestiere.di(name, role).nome.lowercase()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(role, { role = it }, Modifier.fillMaxWidth(), label = { Text("Cosa fa, in una frase") })
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Istruzioni: come deve comportarsi") }, minLines = 8)
            Row(Modifier.fillMaxWidth().clickable { agenda = !agenda; if (agenda && !Sources.canReadCalendar(context)) askCalendar.launch(Manifest.permission.READ_CALENDAR) }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = agenda, onCheckedChange = null)
                Text("Includi l'agenda dei prossimi 7 giorni", Modifier.padding(start = 8.dp))
            }
        }
    }
    if (picking) SendDialog(onDismiss = { picking = false }, onCopy = { picking = false; Share.copy(context, Prompt.forNewAgent(idea)) }, onPick = { pkg -> picking = false; Share.send(context, Prompt.forNewAgent(idea), pkg) })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContextsScreen(store: Store, contexts: List<Ctx>, current: Ctx, onBack: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    var name by rememberSaveable(current.slug) { mutableStateOf(current.name) }
    var notes by rememberSaveable(current.slug) { mutableStateOf(current.notes) }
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
            .onFailure { toast(context, it.motivo("Importazione non riuscita")) }
    }

    Scaffold(containerColor = Color.Transparent, topBar = {
        Testata("Contesti", onBack)
    }) { padding ->
        Column(Modifier.pagina(padding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Un contesto tiene insieme gli agenti di una parte della tua vita, per esempio lavoro e casa. Tocca quello che vuoi usare.",
                Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for (c in contexts) ListItem(
                headlineContent = { Text(c.name) },
                supportingContent = { if (c.slug == current.slug) Text("In uso, anche dal widget") },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { store.setActive(c.slug); onChanged() },
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Cosa devono sapere tutti i suoi agenti") }, minLines = 4)
                Button(onClick = { store.saveContext(current.slug, name.ifBlank { current.name }, notes); onChanged() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Salva contesto")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { copyName = current.name + " copia"; duplicating = true }) { Text("Duplica") }
                    OutlinedButton(onClick = { export.launch("contesto-${current.slug}.zip") }) { Text("Esporta") }
                    OutlinedButton(onClick = { import.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }) { Text("Importa") }
                }
                if (contexts.size > 1) TastoTesto("Elimina questo contesto", colore = MaterialTheme.colorScheme.error) { confirmDelete = true }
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
internal fun SendDialog(onDismiss: () -> Unit, onCopy: () -> Unit, onPick: (String?) -> Unit) {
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
private fun SettingsScreen(store: Store, onFound: (Update?) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var targetPkg by remember { mutableStateOf(store.target()) }
    var status by remember { mutableStateOf<String?>(null) }

    Scaffold(containerColor = Color.Transparent, topBar = {
        Testata("Impostazioni", onBack)
    }) { padding ->
        Column(Modifier.pagina(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TitoloSezione("App a cui inviare gli agenti")
            for ((pkg, label) in listOf<Pair<String?, String>>(null to "Chiedi ogni volta") + Share.installed(context).map { it.pkg to it.label }) {
                Row(
                    Modifier.fillMaxWidth().selectable(targetPkg == pkg, role = Role.RadioButton) { store.setTarget(pkg); targetPkg = pkg }.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = targetPkg == pkg, onClick = null)
                    Text(label)
                }
            }

            TitoloSezione("Aggiornamenti")
            Text("Build installata: ${Updater.installedBuild(context)}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            FilledTonalButton({
                scope.launch {
                    status = "Cerco…"
                    withContext(Dispatchers.IO) { runCatching { Updater.check(Updater.installedBuild(context)) } }
                        .onSuccess { onFound(it); status = if (it == null) "Hai già l’ultima versione." else null }
                        .onFailure { status = spiega(it) }
                }
            }, Modifier.heightIn(min = 48.dp)) { Text("Cerca ora") }
            status?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            NovitaSection()
        }
    }
}
