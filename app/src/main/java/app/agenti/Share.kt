package app.agenti

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast

object Prompt {
    /** Testo che l'agente manda a Claude: ruolo, istruzioni, contesto e uno spazio per la richiesta. */
    fun forAgent(agent: Agent, ctx: Ctx, request: String): String = buildString {
        append("Agisci come l'agente «${agent.name}»")
        if (agent.role.isNotBlank()) append(" (${agent.role})")
        append(".\n\nIstruzioni:\n${agent.instructions}\n")
        if (ctx.notes.isNotBlank()) append("\nContesto «${ctx.name}»:\n${ctx.notes}\n")
        append("\nRichiesta:\n${request.trim()}")
    }

    /** Chiede a Claude di scrivere il file di un nuovo agente, nel formato che l'app sa importare. */
    fun forNewAgent(description: String): String = """
        Crea un agente AI per questa attività: ${description.trim()}

        Rispondi solo con un file in questo formato, senza altro testo:

        ---
        name: Nome breve dell'agente
        role: Una frase che dice cosa fa
        ---
        Istruzioni in italiano, in seconda persona ("Sei..."), con 4-6 punti concreti.
    """.trimIndent()
}

/** App AI a cui si può inviare un agente. Compare nell'elenco solo se installata. */
data class Target(val label: String, val pkg: String)

object Share {
    val KNOWN = listOf(
        Target("Claude", "com.anthropic.claude"),
        Target("ChatGPT", "com.openai.chatgpt"),
        Target("Gemini", "com.google.android.apps.bard"),
        Target("Copilot", "com.microsoft.copilot"),
        Target("Perplexity", "ai.perplexity.app.android"),
        Target("Le Chat", "ai.mistral.chat"),
        Target("DeepSeek", "com.deepseek.chat"),
        Target("Grok", "ai.x.grok"),
    )

    private fun sendIntent(text: String) = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }

    private fun accepts(context: Context, pkg: String): Boolean =
        Intent(sendIntent("")).setPackage(pkg).resolveActivity(context.packageManager) != null

    /** Le app AI note che sono installate e accettano testo condiviso. */
    fun installed(context: Context): List<Target> = KNOWN.filter { accepts(context, it.pkg) }

    fun label(context: Context, pkg: String?): String? = installed(context).firstOrNull { it.pkg == pkg }?.label

    /** Copia il testo negli appunti, per chi usa un'AI senza app o senza condivisione. */
    fun copy(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Agente", text))
        Toast.makeText(context, "Testo copiato", Toast.LENGTH_SHORT).show()
    }

    /** Invia il testo all'app indicata. Senza app (o se non c'è più) mostra la scelta di Android. */
    fun send(context: Context, text: String, pkg: String?) {
        val intent = if (pkg != null && accepts(context, pkg)) Intent(sendIntent(text)).setPackage(pkg)
        else Intent.createChooser(sendIntent(text), "Invia a")
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
