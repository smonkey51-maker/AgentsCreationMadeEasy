package app.agenti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AgentFileTest {
    @Test fun roundTrip() {
        val text = AgentFile.render(mapOf("name" to "Codice", "role" to "Scrive: codice"), "Sei un assistente.\n- punto")
        val p = AgentFile.parse(text)!!
        assertEquals("Codice", p.fields["name"])
        assertEquals("Scrive: codice", p.fields["role"])
        assertEquals("Sei un assistente.\n- punto", p.body)
    }

    @Test fun senzaIntestazioneNonValido() {
        assertNull(AgentFile.parse("solo testo"))
        assertNull(AgentFile.parse("---\nname: x\nmanca la chiusura"))
    }

    @Test fun recintoDiCodiceDiClaude() {
        val p = AgentFile.parseLoose("```markdown\n---\nname: Mail\nrole: Posta\n---\nSei un assistente.\n```")
        assertNotNull(p)
        assertEquals("Mail", p!!.fields["name"])
        assertEquals("Sei un assistente.", p.body)
    }

    @Test fun slugSenzaAccentiEUnivoco() {
        assertEquals("citta-e-viaggi", AgentFile.slug("Città e Viaggi!", emptySet()))
        assertEquals("codice-2", AgentFile.slug("Codice", setOf("codice")))
        assertEquals("agente", AgentFile.slug("???", emptySet()))
    }
}
