package app.agenti

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

/** Attività senza schermata: il widget la apre, lei invia l'agente a Claude e si chiude. */
class ShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(applicationContext)
        val ctx = store.activeContext()
        val agent = store.agents(ctx.slug).firstOrNull { it.id == intent.getStringExtra(AGENT_ID) }
        if (agent == null) Toast.makeText(this, "Agente non trovato", Toast.LENGTH_SHORT).show()
        else {
            store.usato(ctx.slug, agent.id)
            Share.send(this, Prompt.forAgent(agent, ctx, "", Sources.extras(this, store, ctx.slug, agent)), store.target())
        }
        finish()
    }

    companion object { const val AGENT_ID = "agent_id" }
}
