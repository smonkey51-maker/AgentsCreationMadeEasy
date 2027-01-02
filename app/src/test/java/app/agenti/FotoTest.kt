package app.agenti

import androidx.core.view.WindowInsetsCompat
import androidx.core.view.ViewCompat
import androidx.core.graphics.Insets
import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Le foto delle schermate, con agenti di prova: ./gradlew testDebugUnitTest --tests '*FotoTest' -Pfoto=cartella */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w411dp-h891dp-xhdpi", application = Application::class)
class FotoTest {
    @get:Rule val regola = createAndroidComposeRule<ComponentActivity>()
    private val cartella: String? = System.getProperty("foto")

    @Before fun soloSuRichiesta() = assumeTrue(cartella != null)

    private val squadra = listOf(
        "Mail" to "Scrive e sistema le email", "Cuoca di casa" to "Propone ricette con quello che c'è in frigo", "Programmatore" to "Aiuta col codice",
        "Assistente per la corrispondenza amministrativa e condominiale" to "Legge, riassume, classifica e prepara le risposte a lettere, raccomandate e verbali",
        "Conti" to "Tiene il budget", "Viaggi" to "Prepara gli itinerari", "Allenatore" to "Schede di allenamento", "Tutor" to "Spiega le lezioni", "Salute" to "Domande per il medico",
        "Ricerca" to "Cerca fonti", "Agenda" to "Mette in ordine la settimana", "Scrittore" to "Scrive testi", "Ugo" to "Fa un po' di tutto",
    )

    private fun apri(vuoto: Boolean = false): Store = Store(regola.activity).also { s ->
        val slug = s.activeSlug()
        s.agents(slug).forEach { s.deleteAgent(slug, it.id) }
        if (!vuoto) {
            val fatti = squadra.map { (n, r) -> s.saveAgent(slug, null, n, r, "Istruzioni di prova.") }
            repeat(3) { s.usato(slug, fatti[1].id) }
            s.saveFlow(slug, null, "Dalla lettera alla risposta", listOf(fatti[0].id, fatti[9].id, fatti[11].id))
        }
        regola.setContent { AgentiTheme { App(s) } }
        conOrologio()
    }

    /** L'orologio in cima occupa spazio anche nella foto, come sul telefono. */
    private fun conOrologio() {
        regola.activity.runOnUiThread {
            val alto = (40 * regola.activity.resources.displayMetrics.density).toInt()
            ViewCompat.dispatchApplyWindowInsets(regola.activity.window.decorView, WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, alto, 0, 0)).build())
        }
    }

    private fun foto(nome: String) {
        regola.waitForIdle()
        // La build di prova ne trova sempre una più nuova.
        regola.onAllNodes(hasText("Più tardi")).fetchSemanticsNodes().firstOrNull()?.let { regola.onNodeWithText("Più tardi").performClick(); regola.waitForIdle() }
        File(cartella!!).mkdirs()
        File(cartella, "$nome.png").outputStream().use { regola.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun casa() { apri(); foto("1-casa") }
    @Test @Config(qualifiers = "+h2200dp") fun tutti() { apri(); foto("9-tutti") }
    @Test @Config(qualifiers = "+night") fun notte() { apri(); foto("2-notte") }
    @Test @Config(qualifiers = "+w360dp-h640dp", fontScale = 1.5f) fun piccolo() { apri(); foto("7-piccolo") }
    @Test fun vuoto() { apri(vuoto = true); foto("3-vuoto") }
    @Test fun agente() { apri(); regola.onNodeWithText("Cuoca di casa").performClick(); foto("4-agente") }
    @Test fun nuovo() { apri(); regola.onAllNodes(hasContentDescription("Nuovo agente")).onFirst().performClick(); regola.onAllNodes(hasText("Nome")).onFirst().performTextInput("Giardiniere"); foto("5-nuovo") }
    @Test @Config(qualifiers = "+h2200dp") fun flusso() { apri(); regola.onNodeWithText("Dalla lettera alla risposta").performClick(); foto("6-flusso") }
}
