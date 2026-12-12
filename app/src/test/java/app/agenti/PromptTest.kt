package app.agenti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTest {
    private val agent = Agent("codice", "Codice", "Scrive codice.", "Sei un assistente.")
    private val ctx = Ctx("personale", "Personale", "Rispondi in italiano.")

    @Test fun senzaFontiAggiuntive() {
        val t = Prompt.forAgent(agent, ctx, "Ciao")
        assertTrue(t.contains("Agisci come l'agente «Codice»"))
        assertTrue(t.endsWith("Richiesta:\nCiao"))
        assertFalse(t.contains("Memoria"))
        assertFalse(t.contains("Documenti allegati"))
    }

    @Test fun memoriaAgendaEDocumentiNelOrdineGiusto() {
        val extras = Extras("Preferisco Python.", "- gio 12 dic 09:00–10:00: Riunione", 7, listOf(Attachment("note.txt", "contenuto")))
        val t = Prompt.forAgent(agent, ctx, "Ciao", extras)
        val order = listOf("Istruzioni:", "Contesto «Personale»", "Memoria dell'agente", "Agenda dei prossimi 7 giorni", "--- note.txt ---", "Richiesta:").map { t.indexOf(it) }
        assertTrue(order.all { it >= 0 })
        assertEquals(order.sorted(), order)
    }

    @Test fun idocumentiHannoUnLimite() {
        val long = Attachment("grande.txt", "Q".repeat(50_000))
        val t = Prompt.forAgent(agent, ctx, "Ciao", Extras(attachments = listOf(long)))
        assertTrue(t.count { it == 'Q' } == 12_000)
    }

    @Test fun lMemoriaPiuLungaTienePerLeNoteRecenti() {
        val t = Prompt.forAgent(agent, ctx, "Ciao", Extras(memory = "vecchia " + "a".repeat(9_000) + " recente"))
        assertFalse(t.contains("vecchia"))
        assertTrue(t.contains("recente"))
    }

    @Test fun passoDiFlussoPortaIlRisultatoPrecedente() {
        assertEquals("Trova X", Prompt.flowRequest("Trova X", null, null))
        val r = Prompt.flowRequest("Trova X", "Ricerca", "Risultato A")
        assertTrue(r.startsWith("Risultato del passo precedente («Ricerca»):\nRisultato A"))
        assertTrue(r.endsWith("Richiesta originale:\nTrova X"))
    }

    @Test fun eventoDiGiornataIntera() {
        // 1 gennaio 2027 a mezzanotte UTC: resta il 1 gennaio in qualunque fuso del telefono.
        val begin = 1_798_761_600_000L
        val t = Sources.formatEvent("Ferie", begin, begin + 86_400_000L, true, "")
        assertTrue(t, t.contains("1 gen") && t.contains("giornata intera") && t.contains("Ferie"))
    }
}
