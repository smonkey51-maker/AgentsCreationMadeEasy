package app.agenti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AggiornaDaSolaTest {
    private val minuto = 60_000L
    private val adesso = 1_000_000_000L

    @Test fun `aspetta se l'app è in uso o appena chiusa`() {
        assertFalse(AggiornaDaSola.ferma(true, 0, adesso))
        assertFalse(AggiornaDaSola.ferma(false, adesso - 10 * minuto, adesso))
        assertTrue(AggiornaDaSola.ferma(false, adesso - 31 * minuto, adesso))
        assertTrue(AggiornaDaSola.ferma(false, 0, adesso))
    }

    @Test fun `una build rifiutata aspetta un giorno, una nuova no`() {
        assertFalse(AggiornaDaSola.daProvare(8, 8, adesso - 60 * minuto, adesso))
        assertTrue(AggiornaDaSola.daProvare(8, 8, adesso - 25 * 60 * minuto, adesso))
        assertTrue(AggiornaDaSola.daProvare(9, 8, adesso - 60 * minuto, adesso))
    }

    @Test fun `il numero di build si legge anche dal rimando del sito`() {
        val sito = "https://github.com/smonkey51-maker/AgentsCreationMadeEasy/releases/tag/build-29"
        assertEquals(Update("Agenti-29.apk", 29), Updater.dalRimando(sito, 28))
        assertNull(Updater.dalRimando(sito, 29))
        assertNull(Updater.dalRimando("https://github.com/login", 1))
    }
}
