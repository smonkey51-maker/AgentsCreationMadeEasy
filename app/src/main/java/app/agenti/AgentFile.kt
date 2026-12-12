package app.agenti

import java.text.Normalizer

/** Contenuto di un file .md con intestazione `---` (campi chiave: valore) e corpo. */
data class ParsedFile(val fields: Map<String, String>, val body: String)

object AgentFile {
    /** Legge un file con intestazione. Restituisce null se il formato non è valido. */
    fun parse(text: String): ParsedFile? {
        val t = text.replace("\r\n", "\n").trimStart('﻿').trim()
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

    /** Come [parse], ma toglie prima le recinzioni di codice che Claude aggiunge spesso. */
    fun parseLoose(text: String): ParsedFile? {
        var t = text.replace("\r\n", "\n").trim()
        if (t.startsWith("```")) {
            t = t.substringAfter('\n', "").trim()
            if (t.endsWith("```")) t = t.removeSuffix("```").trim()
        }
        return parse(t)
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
