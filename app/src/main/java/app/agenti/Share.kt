package app.agenti

import android.content.Context
import android.content.Intent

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

object Share {
    private const val CLAUDE_PACKAGE = "com.anthropic.claude"

    /** Apre l'app Claude con il testo pronto; se non c'è, mostra la scelta delle app. */
    fun send(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val direct = Intent(send).setPackage(CLAUDE_PACKAGE)
        val intent = if (direct.resolveActivity(context.packageManager) != null) direct
        else Intent.createChooser(send, "Invia a")
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
