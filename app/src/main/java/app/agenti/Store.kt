package app.agenti

import android.content.Context
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** `agendaDays` > 0: all'invio si aggiunge l'agenda del calendario dei prossimi giorni. */
data class Agent(val id: String, val name: String, val role: String, val instructions: String, val agendaDays: Int = 0)
data class Ctx(val slug: String, val name: String, val notes: String)
data class Attachment(val name: String, val text: String)

/** Una sequenza di agenti: l'uscita di ciascuno diventa l'ingresso del successivo. `steps` sono id di agenti. */
data class Flow(val id: String, val name: String, val steps: List<String>)

/**
 * Struttura su disco (nella memoria privata dell'app):
 *   contesti/<contesto>/contesto.md          nome e regole comuni
 *   contesti/<contesto>/agents/<agente>.md   un file per agente
 *   contesti/<contesto>/memoria/<agente>.md  note che l'agente porta con sé
 *   contesti/<contesto>/allegati/<agente>/  i documenti di testo allegati all'agente
 *   contesti/<contesto>/flussi/<flusso>.md   sequenze di agenti
 * Un contesto è una cartella: duplicarla basta per replicare tutto altrove.
 */
class Store(private val app: Context) {
    private val root = File(app.filesDir, "contesti")
    private val inCorso = app.getSharedPreferences("flussi_in_corso", Context.MODE_PRIVATE)
    private val prefs = app.getSharedPreferences("agenti", Context.MODE_PRIVATE)

    init { seedIfEmpty() }

    private fun seedIfEmpty() {
        if (root.listFiles()?.any { it.isDirectory } == true) return
        val dir = File(root, "personale")
        File(dir, "agents").mkdirs()
        val assets = app.assets
        File(dir, "contesto.md").writeText(assets.open("seed/contesto.md").bufferedReader().use { it.readText() })
        for (name in assets.list("seed/agents").orEmpty()) {
            File(dir, "agents/$name").writeText(assets.open("seed/agents/$name").bufferedReader().use { it.readText() })
        }
    }

    private fun dir(slug: String) = File(root, slug)

    fun contexts(): List<Ctx> =
        root.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name }.map { readContext(it) }

    private fun readContext(d: File): Ctx {
        val parsed = File(d, "contesto.md").takeIf { it.exists() }?.readText()?.let { AgentFile.parse(it) }
        return Ctx(d.name, parsed?.fields?.get("name")?.ifBlank { null } ?: d.name, parsed?.body.orEmpty())
    }

    fun activeSlug(): String {
        val saved = prefs.getString("active", null)
        return if (saved != null && dir(saved).isDirectory) saved else contexts().first().slug
    }

    fun setActive(slug: String) { prefs.edit().putString("active", slug).apply() }

    /** App AI predefinita per l'invio (nome del pacchetto), o null per scegliere ogni volta. */
    /** Quante volte è stato inviato un agente, per mettere in evidenza il più usato. */
    fun usi(slug: String, id: String): Int = prefs.getInt("usi:$slug:$id", 0)
    fun usato(slug: String, id: String) { prefs.edit().putInt("usi:$slug:$id", usi(slug, id) + 1).apply() }

    fun target(): String? = prefs.getString("target", null)

    fun setTarget(pkg: String?) { prefs.edit().putString("target", pkg).apply() }

    fun activeContext(): Ctx = readContext(dir(activeSlug()))

    // ---- Agenti ----

    fun agents(slug: String): List<Agent> =
        File(dir(slug), "agents").listFiles().orEmpty()
            .filter { it.isFile && it.name.endsWith(".md") }.sortedBy { it.name }
            .mapNotNull { f ->
                val p = AgentFile.parse(f.readText()) ?: return@mapNotNull null
                Agent(
                    f.name.removeSuffix(".md"), p.fields["name"] ?: f.name.removeSuffix(".md"),
                    p.fields["role"].orEmpty(), p.body, p.fields["agenda"]?.toIntOrNull() ?: 0,
                )
            }

    /** Salva un agente. Con id null ne crea uno nuovo e ne ricava il nome file dal nome. */
    fun saveAgent(slug: String, id: String?, name: String, role: String, instructions: String, agendaDays: Int = 0): Agent {
        val agentsDir = File(dir(slug), "agents").also { it.mkdirs() }
        val finalId = id ?: AgentFile.slug(name, agentsDir.list().orEmpty().map { it.removeSuffix(".md") }.toSet())
        val fields = linkedMapOf("name" to name.trim(), "role" to role.trim())
        if (agendaDays > 0) fields["agenda"] = agendaDays.toString()
        File(agentsDir, "$finalId.md").writeText(AgentFile.render(fields, instructions))
        return Agent(finalId, name.trim(), role.trim(), instructions.trim(), agendaDays)
    }

    fun deleteAgent(slug: String, id: String) {
        File(dir(slug), "agents/$id.md").delete()
        File(dir(slug), "memoria/$id.md").delete()
        File(dir(slug), "allegati/$id").deleteRecursively()
    }

    // ---- Memoria e documenti di un agente ----

    fun memory(slug: String, id: String): String =
        File(dir(slug), "memoria/$id.md").takeIf { it.exists() }?.readText().orEmpty()

    fun saveMemory(slug: String, id: String, text: String) {
        val f = File(dir(slug), "memoria/$id.md")
        if (text.isBlank()) { f.delete(); return }
        f.parentFile?.mkdirs()
        f.writeText(text.trim() + "\n")
    }

    fun attachments(slug: String, id: String): List<Attachment> =
        File(dir(slug), "allegati/$id").listFiles().orEmpty().filter { it.isFile }.sortedBy { it.name }
            .map { Attachment(it.name, it.readText()) }

    fun addAttachment(slug: String, id: String, name: String, text: String) {
        val safe = name.replace(Regex("[^A-Za-z0-9._-]+"), "-").trim('-', '.').take(80).ifEmpty { "documento.txt" }
        val f = File(dir(slug), "allegati/$id/$safe")
        f.parentFile?.mkdirs()
        f.writeText(text)
    }

    fun deleteAttachment(slug: String, id: String, name: String) { File(dir(slug), "allegati/$id/$name").delete() }

    // ---- Flussi ----

    /** Dove si è arrivati in un flusso: la richiesta e le risposte già incollate. */
    fun progresso(slug: String, id: String): Pair<String, List<String>> = runCatching {
        val o = org.json.JSONObject(inCorso.getString("$slug:$id", null) ?: return "" to emptyList())
        val r = o.getJSONArray("risposte")
        o.getString("richiesta") to List(r.length()) { r.getString(it) }
    }.getOrDefault("" to emptyList())

    fun salvaProgresso(slug: String, id: String, richiesta: String, risposte: List<String>) {
        val chiave = "$slug:$id"
        if (richiesta.isEmpty() && risposte.isEmpty()) inCorso.edit().remove(chiave).apply()
        else inCorso.edit().putString(chiave, org.json.JSONObject().put("richiesta", richiesta).put("risposte", org.json.JSONArray(risposte)).toString()).apply()
    }

    fun flows(slug: String): List<Flow> =
        File(dir(slug), "flussi").listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".md") }.sortedBy { it.name }
            .mapNotNull { f ->
                val p = AgentFile.parse(f.readText()) ?: return@mapNotNull null
                Flow(f.name.removeSuffix(".md"), p.fields["name"] ?: f.name.removeSuffix(".md"),
                    p.body.lines().map { it.trim() }.filter { it.isNotEmpty() })
            }

    fun saveFlow(slug: String, id: String?, name: String, steps: List<String>): Flow {
        val d = File(dir(slug), "flussi").also { it.mkdirs() }
        val finalId = id ?: AgentFile.slug(name, d.list().orEmpty().map { it.removeSuffix(".md") }.toSet())
        File(d, "$finalId.md").writeText(AgentFile.render(mapOf("name" to name.trim()), steps.joinToString("\n")))
        return Flow(finalId, name.trim(), steps)
    }

    fun deleteFlow(slug: String, id: String) { inCorso.edit().remove("$slug:$id").apply(); File(dir(slug), "flussi/$id.md").delete() }

    // ---- Contesti ----

    /** Un testo di memoria o un documento non possono superare questa dimensione. */
    val maxFile get() = MAX_FILE

    fun saveContext(slug: String, name: String, notes: String) {
        File(dir(slug), "contesto.md").writeText(AgentFile.render(mapOf("name" to name.trim()), notes))
    }

    /** Crea un contesto nuovo, vuoto o copia di un altro. Restituisce il suo nome cartella. */
    fun createContext(name: String, copyFrom: String?): String {
        val slug = AgentFile.slug(name, root.list().orEmpty().toSet())
        val target = dir(slug)
        if (copyFrom != null) dir(copyFrom).copyRecursively(target) else File(target, "agents").mkdirs()
        val notes = if (copyFrom != null) readContext(dir(copyFrom)).notes else ""
        saveContext(slug, name, notes)
        return slug
    }

    fun deleteContext(slug: String) { dir(slug).deleteRecursively() }

    fun exportContext(slug: String, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            val base = dir(slug)
            for (f in base.walkTopDown().filter { it.isFile }.sortedBy { it.path }) {
                zip.putNextEntry(ZipEntry(f.relativeTo(base).path.replace(File.separatorChar, '/')))
                zip.write(f.readBytes())
                zip.closeEntry()
            }
        }
    }

    /** Importa un contesto esportato. Accetta solo i percorsi previsti, per evitare file fuori cartella. */
    fun importContext(input: InputStream): String {
        val files = LinkedHashMap<String, String>()
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                require(files.size < 400) { "Troppi file" }
                require(ALLOWED.matches(entry.name)) { "File non previsto: ${entry.name}" }
                val bytes = zip.readUpTo(MAX_FILE + 1)
                require(bytes.size <= MAX_FILE) { "File troppo grande: ${entry.name}" }
                files[entry.name] = bytes.toString(Charsets.UTF_8)
            }
        }
        val main = files["contesto.md"]?.let { AgentFile.parse(it) } ?: throw IllegalArgumentException("Manca contesto.md")
        val name = main.fields["name"]?.ifBlank { null } ?: "Importato"
        val slug = AgentFile.slug(name, root.list().orEmpty().toSet())
        for ((path, text) in files) File(dir(slug), path).also { it.parentFile?.mkdirs() }.writeText(text)
        File(dir(slug), "agents").mkdirs()
        return slug
    }

    private companion object {
        val ALLOWED = Regex("^(contesto\\.md|(agents|memoria|flussi)/[a-z0-9-]+\\.md|allegati/[a-z0-9-]+/[A-Za-z0-9._-]+)$")
        const val MAX_FILE = 256 * 1024
    }
}
