package app.agenti

import org.junit.Assert.assertEquals
import org.junit.Test

class MestiereTest {
    @Test fun siCapisceDalNome() {
        assertEquals(Mestiere.POSTA, Mestiere.di("Mail", "Scrive e riassume"))
        assertEquals(Mestiere.POSTA, Mestiere.di("Corrispondenza condominiale", ""))
        assertEquals(Mestiere.CUCINA, Mestiere.di("Ricette di casa", ""))
        assertEquals(Mestiere.CODICE, Mestiere.di("Programmatore", "Cerca errori"))
    }

    @Test fun oDaQuelloCheFa() = assertEquals(Mestiere.VIAGGI, Mestiere.di("Ugo", "Organizza viaggi in treno"))

    @Test fun altrimentiTuttofare() = assertEquals(Mestiere.JOLLY, Mestiere.di("Ugo", ""))

    /** Le parole si guardano dall'inizio: «accasare» non è «casa». */
    @Test fun nonDentroLeParole() = assertEquals(Mestiere.JOLLY, Mestiere.di("Rincasare", ""))
}
