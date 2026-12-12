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

    @Test fun fraseDavantiEDopoIlFile() {
        val p = AgentFile.parseLoose("Ecco l'agente:\n\n```markdown\n---\nname: Viaggi\nrole: Organizza viaggi\n---\nSei un assistente.\n- punto\n```\n\nDimmi se vuoi cambiare qualcosa.")
        assertNotNull(p)
        assertEquals("Viaggi", p!!.fields["name"])
        assertEquals("Sei un assistente.\n- punto", p.body)
    }

    @Test fun fileSenzaRecinzioniConFraseDavanti() {
        val p = AgentFile.parseLoose("Certo!\n---\nname: A\nrole: B\n---\nTesto.")
        assertEquals("Testo.", p!!.body)
    }

    @Test fun nonUnAgente() {
        assertNull(AgentFile.parseLoose("Ciao, non c'è nessun file qui."))
    }
}

class UpdaterTest {
    @Test fun numeroDiBuildDalNomeDelFile() {
        assertEquals(12L, Updater.buildOf("Agenti-12.apk"))
        assertEquals(7L, Updater.buildOf("Turni-7.apk"))
        assertNull(Updater.buildOf("agenti.apk"))
        assertNull(Updater.buildOf("Agenti-12.zip"))
    }
}
