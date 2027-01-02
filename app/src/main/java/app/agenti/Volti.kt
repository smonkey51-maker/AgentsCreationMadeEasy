package app.agenti

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * La squadra: ogni agente ha un viso suo, che dipende dal nome, e gli attrezzi del mestiere, che si capiscono
 * da quello che fa. Niente da scegliere: si scrive il nome e il viso arriva da solo.
 */

/** I mestieri che si riconoscono dalle parole del nome e del compito. L'ordine conta: vince il primo che corrisponde. */
enum class Mestiere(val nome: String, private vararg val radici: String) {
    CUCINA("In cucina", "cucin", "ricett", "chef", "cuoc", "spesa", "menu", "pasti", "dieta"),
    SALUTE("Salute", "salute", "medic", "sintom", "farmac", "benessere", "psicolog"),
    SPORT("Allenamento", "sport", "allena", "palestra", "fitness", "corsa", "coach"),
    CODICE("Informatica", "codice", "programm", "svilupp", "software", "informatic", "python", "kotlin", "debug"),
    CONTI("Conti", "conti", "contabil", "budget", "fattur", "tasse", "fiscal", "spese", "finanz", "bilanc", "bollett", "pagament"),
    VIAGGI("Viaggi", "viagg", "vacanz", "itinerar", "turis", "volo", "hotel"),
    POSTA("Posta", "mail", "posta", "lettere", "corrispond", "messagg"),
    CASA("Casa e lavori", "casa", "ripara", "manutenz", "giardin", "ristruttur", "condomin", "bricol"),
    RICERCA("Ricerca", "ricerc", "cerca", "fonti", "indag", "confront", "verific", "analis"),
    AGENDA("Agenda", "agenda", "calendar", "appuntament", "riunion", "pianific", "organizz", "promemoria"),
    STUDIO("Studio", "studi", "scuola", "insegn", "lezion", "esam", "tutor", "lingu", "tradu"),
    SCRITTURA("Scrittura", "scriv", "scritt", "testo", "testi", "redat", "document", "riassu", "articol", "blog", "storia", "relazion"),
    JOLLY("Tuttofare");

    companion object {
        fun di(nome: String, ruolo: String): Mestiere {
            fun trova(testo: String): Mestiere? {
                val parole = testo.lowercase().split(Regex("[^\\p{L}]+"))
                return entries.firstOrNull { m -> m.radici.any { r -> parole.any { it.startsWith(r) } } }
            }
            // Il nome dice il mestiere meglio della descrizione, che cita anche altro.
            return trova(nome) ?: trova(ruolo) ?: JOLLY
        }
    }
}

private val PELLE = listOf(Color(0xFFFFDCC2), Color(0xFFF2C29B), Color(0xFFD79C6E), Color(0xFFA96E45), Color(0xFF744628))
private val CAPELLI = listOf(Color(0xFF2B2320), Color(0xFF5B3622), Color(0xFFB4602C), Color(0xFFE0B25A), Color(0xFF9AA0A8), Color(0xFF3D2A4D))
private val FONDI = listOf(Color(0xFFFFC9A8), Color(0xFFFFE09A), Color(0xFFB9DDC6), Color(0xFFB5D8F0), Color(0xFFDCC4EC), Color(0xFFF6BECB))
private val MAGLIE = listOf(Color(0xFFB8501F), Color(0xFF2F6F7E), Color(0xFF6A4C93), Color(0xFF3F7D4E), Color(0xFFA83A52), Color(0xFF345A9C))
private val Tratto = Color(0xFF33241C)

/** Un viso tondo. [occhiChiusi] per chi riposa, quando la squadra è vuota. */
@Composable
fun Volto(nome: String, ruolo: String, misura: Dp, modifier: Modifier = Modifier, occhiChiusi: Boolean = false) {
    Canvas(modifier.size(misura).clip(CircleShape)) {
        scale(size.minDimension / 100f, Offset.Zero) { volto(nome, Mestiere.di(nome, ruolo), occhiChiusi) }
    }
}

/** Il viso in un riquadro di 100 per 100. */
private fun DrawScope.volto(nome: String, m: Mestiere, occhiChiusi: Boolean) {
    // Rimescolato, perché nomi simili non diano visi simili.
    var seme = (nome.trim().lowercase().hashCode() * -0x61c88647).let { it xor (it ushr 15) } and 0x7fffffff
    fun scegli(n: Int): Int { val v = seme % n; seme = seme / n + 7919 * (v + 1); return v }
    val fondo = FONDI[scegli(FONDI.size)]
    val pelle = PELLE[scegli(PELLE.size)]
    val capelli = CAPELLI[scegli(CAPELLI.size)]
    val taglio = scegli(6)
    val maglia = MAGLIE[scegli(MAGLIE.size)]
    val bocca = scegli(3)
    val occhiali = m == Mestiere.STUDIO || m == Mestiere.RICERCA || scegli(5) == 0

    fun linea(vararg p: Float, colore: Color = Tratto, spesso: Float = 2.6f) = drawPath(Path().apply { moveTo(p[0], p[1]); for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1]) }, colore, style = Stroke(spesso, cap = StrokeCap.Round, join = StrokeJoin.Round))
    fun curva(a: Offset, c: Offset, b: Offset, colore: Color = Tratto, spesso: Float = 2.6f) = drawPath(Path().apply { moveTo(a.x, a.y); quadraticTo(c.x, c.y, b.x, b.y) }, colore, style = Stroke(spesso, cap = StrokeCap.Round))

    drawRect(fondo, size = Size(100f, 100f))
    // I capelli lunghi passano dietro.
    when (taglio) {
        1 -> drawRoundRect(capelli, Offset(23f, 28f), Size(54f, 54f), CornerRadius(24f))
        2 -> { drawCircle(capelli, 12f, Offset(50f, 15f)) }
        3 -> for ((x, y, r) in listOf(Triple(28f, 40f, 13f), Triple(72f, 40f, 13f), Triple(33f, 25f, 13f), Triple(67f, 25f, 13f), Triple(50f, 19f, 14f), Triple(26f, 54f, 10f), Triple(74f, 54f, 10f))) drawCircle(capelli, r, Offset(x, y))
    }
    // Spalle e collo.
    val busto = Path().apply { moveTo(14f, 104f); quadraticTo(16f, 78f, 40f, 76f); lineTo(60f, 76f); quadraticTo(84f, 78f, 86f, 104f); close() }
    drawPath(busto, if (m == Mestiere.SALUTE || m == Mestiere.CUCINA) Color(0xFFFDFDFD) else maglia)
    drawRoundRect(pelle, Offset(42f, 64f), Size(16f, 18f), CornerRadius(8f))
    drawOval(Color.Black.copy(alpha = .10f), Offset(42f, 68f), Size(16f, 7f))
    // Orecchie e testa.
    drawCircle(pelle, 5.5f, Offset(27f, 49f)); drawCircle(pelle, 5.5f, Offset(73f, 49f))
    drawRoundRect(pelle, Offset(28f, 24f), Size(44f, 48f), CornerRadius(22f))
    drawCircle(Color(0xFFE8604C).copy(alpha = .22f), 4.5f, Offset(35f, 57f)); drawCircle(Color(0xFFE8604C).copy(alpha = .22f), 4.5f, Offset(65f, 57f))

    // Davanti: frangia, ciuffo, riga di lato. Il taglio 5 è una testa rasata.
    val testa = Path().apply { addRoundRect(RoundRect(Rect(Offset(27f, 23f), Size(46f, 49f)), CornerRadius(23f))) }
    fun fronte(f: Path.() -> Unit) = drawPath(Path().apply { op(testa, Path().apply(f), PathOperation.Intersect) }, capelli)
    when (taglio) {
        0 -> fronte { moveTo(20f, 20f); lineTo(80f, 20f); lineTo(80f, 46f); quadraticTo(70f, 34f, 58f, 35f); quadraticTo(40f, 37f, 28f, 46f); lineTo(20f, 46f); close() }
        1 -> fronte { moveTo(20f, 20f); lineTo(80f, 20f); lineTo(80f, 52f); quadraticTo(70f, 34f, 50f, 32f); quadraticTo(30f, 34f, 20f, 52f); close() }
        2 -> fronte { moveTo(20f, 20f); lineTo(80f, 20f); lineTo(80f, 42f); quadraticTo(50f, 26f, 20f, 42f); close() }
        3 -> fronte { moveTo(20f, 20f); lineTo(80f, 20f); lineTo(80f, 36f); lineTo(20f, 36f); close() }
        4 -> { fronte { moveTo(20f, 20f); lineTo(80f, 20f); lineTo(80f, 40f); lineTo(20f, 40f); close() }; drawPath(Path().apply { moveTo(34f, 26f); quadraticTo(44f, 8f, 68f, 17f); quadraticTo(74f, 24f, 70f, 32f); lineTo(36f, 32f); close() }, capelli) }
        5 -> fronte { moveTo(20f, 20f); lineTo(80f, 20f); lineTo(80f, 31f); quadraticTo(50f, 24f, 20f, 31f); close() }
    }

    // Occhi, naso e bocca.
    for (x in listOf(41f, 59f)) {
        if (occhiChiusi) curva(Offset(x - 4.5f, 49f), Offset(x, 53f), Offset(x + 4.5f, 49f))
        else { drawOval(Tratto, Offset(x - 2.7f, 46f), Size(5.4f, 6.6f)); drawCircle(Color.White, 1.1f, Offset(x + 1f, 47.8f)) }
        curva(Offset(x - 4.5f, 42f), Offset(x, 39.4f), Offset(x + 4.5f, 42f), spesso = 2f)
    }
    curva(Offset(49f, 54f), Offset(51.5f, 57f), Offset(48.5f, 57.5f), Tratto.copy(alpha = .55f), 1.8f)
    when (if (occhiChiusi) 0 else bocca) {
        0 -> curva(Offset(43.5f, 62.5f), Offset(50f, 67.5f), Offset(56.5f, 62.5f))
        1 -> drawPath(Path().apply { moveTo(42.5f, 61.5f); lineTo(57.5f, 61.5f); quadraticTo(50f, 72f, 42.5f, 61.5f); close() }, Color(0xFF7A2A25))
        2 -> curva(Offset(45f, 64.5f), Offset(53f, 66f), Offset(57f, 61.5f))
    }
    if (occhiali) {
        drawCircle(Tratto, 7.2f, Offset(40.5f, 49f), style = Stroke(2f)); drawCircle(Tratto, 7.2f, Offset(59.5f, 49f), style = Stroke(2f))
        linea(47.7f, 48.5f, 52.3f, 48.5f, spesso = 2f)
    }

    // Gli attrezzi del mestiere.
    val bianco = Color(0xFFFDFDFD)
    val ombra = Color(0xFFD5D9DE)
    when (m) {
        Mestiere.CUCINA -> {
            drawCircle(bianco, 11f, Offset(36f, 15f)); drawCircle(bianco, 11f, Offset(64f, 15f)); drawCircle(bianco, 13f, Offset(50f, 11f))
            drawRoundRect(bianco, Offset(31f, 17f), Size(38f, 16f), CornerRadius(3f)); linea(31f, 29f, 69f, 29f, colore = ombra, spesso = 2f)
            for (y in listOf(85f, 93f)) { drawCircle(Tratto, 1.6f, Offset(46f, y)); drawCircle(Tratto, 1.6f, Offset(54f, y)) }
        }
        Mestiere.SALUTE -> {
            linea(42f, 77f, 50f, 88f, 58f, 77f, colore = Color(0xFF7FC3C0), spesso = 4f)
            curva(Offset(37f, 78f), Offset(36f, 92f), Offset(46f, 94f), spesso = 2.8f); curva(Offset(63f, 78f), Offset(66f, 88f), Offset(62f, 92f), spesso = 2.8f)
            drawCircle(ombra, 4.2f, Offset(62f, 93f)); drawCircle(Tratto, 4.2f, Offset(62f, 93f), style = Stroke(1.6f))
        }
        Mestiere.SPORT -> {
            drawRoundRect(Color(0xFFE2483D), Offset(27.5f, 33f), Size(45f, 7.5f), CornerRadius(3f)); linea(29f, 36.7f, 71f, 36.7f, colore = bianco, spesso = 1.6f)
            curva(Offset(40f, 77f), Offset(50f, 98f), Offset(60f, 77f), bianco, 2f); drawCircle(Color(0xFFFFC46B), 4f, Offset(50f, 89f))
        }
        Mestiere.CODICE -> {
            drawArc(Tratto, 180f, 180f, false, Offset(23f, 17f), Size(54f, 62f), style = Stroke(4.4f))
            drawRoundRect(Color(0xFF2F6F7E), Offset(18.5f, 41f), Size(10f, 17f), CornerRadius(4.5f)); drawRoundRect(Color(0xFF2F6F7E), Offset(71.5f, 41f), Size(10f, 17f), CornerRadius(4.5f))
            linea(40f, 86f, 35f, 90.5f, 40f, 95f, colore = bianco); linea(60f, 86f, 65f, 90.5f, 60f, 95f, colore = bianco); linea(52f, 85f, 48f, 96f, colore = bianco)
        }
        Mestiere.CONTI -> {
            drawPath(Path().apply { moveTo(24f, 38f); quadraticTo(50f, 22f, 76f, 38f); quadraticTo(50f, 32f, 24f, 38f); close() }, Color(0xFF2E8B57))
            linea(28f, 34f, 50f, 29.5f, 72f, 34f, colore = Color(0xFF1F5E3B), spesso = 3.4f)
            drawPath(Path().apply { moveTo(50f, 79f); lineTo(54f, 84f); lineTo(52.5f, 100f); lineTo(47.5f, 100f); lineTo(46f, 84f); close() }, Color(0xFFFFC46B))
        }
        Mestiere.VIAGGI -> {
            drawPath(Path().apply { moveTo(33f, 27f); quadraticTo(35f, 9f, 50f, 9f); quadraticTo(65f, 9f, 67f, 27f); close() }, Color(0xFFE3B777))
            drawOval(Color(0xFFD3A25C), Offset(17f, 22f), Size(66f, 11f)); linea(33.5f, 23f, 50f, 25f, 66.5f, 23f, colore = Color(0xFF8A3B22), spesso = 4f)
            linea(36f, 77f, 47f, 91f, colore = Tratto); linea(64f, 77f, 53f, 91f, colore = Tratto); drawRoundRect(Tratto, Offset(42f, 89f), Size(16f, 11f), CornerRadius(2.5f)); drawCircle(ombra, 3.4f, Offset(50f, 95f))
        }
        Mestiere.CASA -> {
            drawArc(Color(0xFFFFC233), 180f, 180f, true, Offset(26f, 9f), Size(48f, 46f)); drawRoundRect(Color(0xFFE5A40F), Offset(22f, 30f), Size(56f, 5f), CornerRadius(2.5f))
            drawRoundRect(Color(0xFFFFD977), Offset(46f, 8f), Size(8f, 23f), CornerRadius(4f))
            linea(37f, 78f, 37f, 100f, colore = Color(0xFFFFC233), spesso = 5f); linea(63f, 78f, 63f, 100f, colore = Color(0xFFFFC233), spesso = 5f)
        }
        Mestiere.POSTA -> {
            drawPath(Path().apply { moveTo(28f, 29f); quadraticTo(30f, 11f, 50f, 11f); quadraticTo(70f, 11f, 72f, 29f); close() }, Color(0xFF345A9C))
            drawPath(Path().apply { moveTo(27f, 29f); quadraticTo(50f, 21f, 73f, 29f); quadraticTo(74f, 35f, 66f, 34f); quadraticTo(50f, 29f, 34f, 34f); quadraticTo(26f, 35f, 27f, 29f); close() }, Color(0xFF1F3765))
            drawRoundRect(bianco, Offset(44.5f, 15f), Size(11f, 7.6f), CornerRadius(1.4f)); linea(45.5f, 16f, 50f, 19.6f, 54.5f, 16f, colore = Color(0xFF345A9C), spesso = 1.4f)
        }
        Mestiere.RICERCA -> {
            drawCircle(Color(0xFFBFE3F5), 8f, Offset(73f, 84f)); drawCircle(Tratto, 8f, Offset(73f, 84f), style = Stroke(3f)); linea(67f, 90f, 60f, 98f, spesso = 4.4f)
        }
        Mestiere.AGENDA -> {
            drawRoundRect(bianco, Offset(58f, 78f), Size(22f, 21f), CornerRadius(3f)); drawRoundRect(Color(0xFFE2483D), Offset(58f, 78f), Size(22f, 7f), CornerRadius(3f))
            linea(64f, 91f, 68f, 95f, 75f, 88f, colore = Color(0xFF3F7D4E))
        }
        Mestiere.STUDIO -> {
            drawPath(Path().apply { moveTo(50f, 8f); lineTo(84f, 20f); lineTo(50f, 32f); lineTo(16f, 20f); close() }, Color(0xFF2B2F3A))
            linea(50f, 20f, 78f, 24f, 78f, 38f, colore = Color(0xFFFFC46B), spesso = 2.2f); drawCircle(Color(0xFFFFC46B), 3f, Offset(78f, 40f))
        }
        Mestiere.SCRITTURA -> {
            // La matita dietro l'orecchio.
            linea(70f, 47f, 86f, 27f, colore = Color(0xFFFFC233), spesso = 5.4f); linea(86f, 27f, 88f, 24.5f, colore = Color(0xFFE88C8C), spesso = 5.4f)
            drawRoundRect(bianco, Offset(24f, 82f), Size(17f, 20f), CornerRadius(2f)); linea(28f, 88f, 37f, 88f, colore = ombra, spesso = 2f); linea(28f, 93f, 37f, 93f, colore = ombra, spesso = 2f)
        }
        Mestiere.JOLLY -> {
            linea(40f, 77f, 50f, 90f, 60f, 77f, colore = bianco, spesso = 2f)
            drawRoundRect(bianco, Offset(43f, 87f), Size(14f, 12f), CornerRadius(2f)); drawCircle(Color(0xFFE8743B), 2.4f, Offset(50f, 92f))
        }
    }
}

/** Una fila di visi affiancati, per la squadra intera. */
@Composable
fun FilaVolti(nomi: List<Pair<String, String>>, misura: Dp, modifier: Modifier = Modifier, occhiChiusi: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(-misura / 6)) { nomi.forEach { (n, r) -> Volto(n, r, misura, occhiChiusi = occhiChiusi) } }
}

/** Sul fondo, appena accennati: sagome di colleghi che si parlano, con i fumetti. Ferme. */
@Composable
fun SfondoSquadra(modifier: Modifier = Modifier) {
    val segno = MaterialTheme.colorScheme.onBackground.copy(alpha = .05f)
    Spacer(modifier.fillMaxSize().drawBehind {
        val d = 1.dp.toPx()
        val passo = 210 * d
        for (i in 0..(size.height / passo).toInt()) for (lato in 0..1) {
            val y = (i + lato * .5f) * passo + 40 * d
            translate(if (lato == 0) -14 * d else size.width - 96 * d, y) {
                // Testa e spalle in una sagoma sola, così le parti non si sommano.
                drawPath(Path().apply {
                    addOval(Rect(Offset(50 * d, 84 * d), 21 * d))
                    addRoundRect(RoundRect(8 * d, 110 * d, 92 * d, 156 * d, CornerRadius(30 * d)))
                }, segno)
                val s = if (lato == 0) 74 * d else -30 * d
                drawPath(Path().apply {
                    op(
                        Path().apply { addRoundRect(RoundRect(s, 22 * d, s + 66 * d, 60 * d, CornerRadius(16 * d))) },
                        Path().apply { val x = if (lato == 0) s + 14 * d else s + 52 * d; moveTo(x - 7 * d, 56 * d); lineTo(x + 7 * d, 56 * d); lineTo(if (lato == 0) x - 11 * d else x + 11 * d, 72 * d); close() },
                        PathOperation.Union,
                    )
                }, segno, style = Stroke(2.4f * d, join = StrokeJoin.Round))
                for (k in 0..2) drawCircle(segno, 3.4f * d, Offset(s + (20 + k * 13) * d, 41 * d))
            }
        }
    })
}
