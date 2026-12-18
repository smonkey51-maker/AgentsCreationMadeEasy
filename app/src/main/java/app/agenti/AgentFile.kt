package app.agenti

import java.text.Normalizer

/** Contenuto di un file .md con intestazione `---` (campi chiave: valore) e corpo. */
data class ParsedFile(val fields: Map<String, String>, val body: String)

object AgentFile {
    /** Legge un file con intestazione. Restituisce null se il formato non è valido. */
    fun parse(text: String): ParsedFile? {
        val t = text.replace("\r\n", "\n").trimStart('\uFEFF').trim()
        if (!t.startsWith("---\n")) return null
        val end = t.indexOf("\n---", 3)
        if (end < 0) return null
        val head = if (end > 4) t.substring(4, end) else ""
        val body = t.substring(end + 4).trim()
        val fields = LinkedHashMap<String, String>()
        for (line in head.lines()) {
            val i = line.indexOf(':')
            if (i > 0) fields[line.substring(0, i).trim()] = line.substring(i + 1).trim()
        }
        return ParsedFile(fields, body)
    }

    /**
     * Come [parse], ma tollera ciò che le AI aggiungono: una frase prima del file, una dopo,
     * le recinzioni di codice. Il file inizia alla prima riga `---`.
     */
    fun parseLoose(text: String): ParsedFile? {
        val lines = text.replace("\r\n", "\n").lines()
        val start = lines.indexOfFirst { it.trim() == "---" }
        if (start < 0) return null
        val rest = lines.drop(start)
        val close = rest.drop(1).indexOfFirst { it.trim() == "---" } + 1
        if (close <= 0) return null
        // Un numero dispari di recinzioni dopo l'intestazione vuol dire che l'ultima chiude il file.
        val fences = rest.indices.filter { it > close && rest[it].trim().startsWith("```") }
        val kept = if (fences.size % 2 == 1) rest.take(fences.last()) else rest
        return parse(kept.joinToString("\n"))
    }

    fun render(fields: Map<String, String>, body: String): String {
        val head = fields.entries.joinToString("\n") { (k, v) -> "$k: ${v.replace('\n', ' ').trim()}" }
        return "---\n$head\n---\n${body.trim()}\n"
    }

    /** Nome file sicuro e univoco (senza accenti, solo a-z, 0-9 e trattini). */
    fun slug(name: String, taken: Set<String>): String {
        val plain = Normalizer.normalize(name, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(40)
            .trim('-')
            .ifEmpty { "agente" }
        if (plain !in taken) return plain
        var n = 2
        while ("$plain-$n" in taken) n++
        return "$plain-$n"
    }
}
