package app.agenti

import android.content.Context
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class Agent(val id: String, val name: String, val role: String, val instructions: String)
data class Ctx(val slug: String, val name: String, val notes: String)

/**
 * Struttura su disco (nella memoria privata dell'app):
 *   contesti/<contesto>/contesto.md
 *   contesti/<contesto>/agents/<agente>.md
 * Un contesto è una cartella: duplicarla basta per replicare gli agenti altrove.
 */
class Store(private val app: Context) {
    private val root = File(app.filesDir, "contesti")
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
    fun target(): String? = prefs.getString("target", null)

    fun setTarget(pkg: String?) { prefs.edit().putString("target", pkg).apply() }

    fun activeContext(): Ctx = readContext(dir(activeSlug()))

    fun agents(slug: String): List<Agent> =
        File(dir(slug), "agents").listFiles().orEmpty()
            .filter { it.isFile && it.name.endsWith(".md") }.sortedBy { it.name }
            .mapNotNull { f ->
                val p = AgentFile.parse(f.readText()) ?: return@mapNotNull null
                Agent(f.name.removeSuffix(".md"), p.fields["name"] ?: f.name.removeSuffix(".md"), p.fields["role"].orEmpty(), p.body)
            }

    /** Salva un agente. Con id null ne crea uno nuovo e ne ricava il nome file dal nome. */
    fun saveAgent(slug: String, id: String?, name: String, role: String, instructions: String): Agent {
        val agentsDir = File(dir(slug), "agents").also { it.mkdirs() }
        val finalId = id ?: AgentFile.slug(name, agentsDir.list().orEmpty().map { it.removeSuffix(".md") }.toSet())
        File(agentsDir, "$finalId.md").writeText(AgentFile.render(mapOf("name" to name.trim(), "role" to role.trim()), instructions))
        return Agent(finalId, name.trim(), role.trim(), instructions.trim())
    }

    fun deleteAgent(slug: String, id: String) { File(dir(slug), "agents/$id.md").delete() }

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
            for (f in listOf(File(base, "contesto.md")) + File(base, "agents").listFiles().orEmpty().sortedBy { it.name }) {
                if (!f.isFile) continue
                zip.putNextEntry(ZipEntry(f.relativeTo(base).path))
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
                require(files.size < 200) { "Troppi file" }
                require(ALLOWED.matches(entry.name)) { "File non previsto: ${entry.name}" }
                val bytes = zip.readNBytes(MAX_FILE + 1)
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
        val ALLOWED = Regex("^(contesto\\.md|agents/[a-z0-9-]+\\.md)$")
        const val MAX_FILE = 256 * 1024
    }
}
