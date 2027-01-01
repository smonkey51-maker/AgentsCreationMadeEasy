package app.agenti

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Una versione pubblicata: numero di build, data e cosa è cambiato (vuoto se la release non ha note). */
data class Novita(val build: Long, val data: String, val testo: String)

data class Update(val name: String, val code: Long)

/**
 * Aggiornamento dall'app: cerca nell'ultima Release del repo un APK con numero di build più alto
 * di quello installato, lo scarica e lo passa all'installatore di Android.
 * Il repo è pubblico: non serve nessun token.
 */
object Updater {
    const val REPO = "smonkey51-maker/AgentsCreationMadeEasy"

    /** Il numero di build sta nel nome del file: `Agenti-12.apk` è la build 12. */
    fun buildOf(assetName: String): Long? =
        Regex("-(\\d+)\\.apk$").find(assetName)?.groupValues?.get(1)?.toLongOrNull()

    fun installedBuild(context: Context): Long =
        context.packageManager.getPackageInfo(context.packageName, 0).let { if (android.os.Build.VERSION.SDK_INT >= 28) it.longVersionCode else @Suppress("DEPRECATION") it.versionCode.toLong() }

    fun installedName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    private fun open(url: String, accept: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("Accept", accept)
        }

    /** Il messaggio con cui GitHub spiega il rifiuto, per capire cosa non va. */
    private fun detail(conn: HttpURLConnection): String =
        runCatching {
            JSONObject(conn.errorStream.bufferedReader().use { it.readText() }).optString("message")
        }.getOrDefault("").ifBlank { "nessun dettaglio" }

    /** Restituisce l'aggiornamento disponibile, o null se l'app è già l'ultima versione. */
    fun check(installed: Long): Update? {
        val conn = open("https://api.github.com/repos/$REPO/releases/latest", "application/vnd.github+json")
        when (conn.responseCode) {
            200 -> Unit
            // Senza token GitHub conta le richieste per indirizzo, e sulla rete mobile lo si divide con altri.
            403, 429 -> return dalSito(installed)
            404 -> throw IOException("Nessuna versione pubblicata (GitHub 404)")
                        else -> throw IOException("GitHub ${conn.responseCode}: ${detail(conn)}")
        }
        val assets = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).getJSONArray("assets")
        var best: Update? = null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            val code = buildOf(a.getString("name")) ?: continue
            if (code > installed && (best == null || code > best.code)) {
                best = Update(a.getString("name"), code)
            }
        }
        return best
    }

    /** La pagina dell'ultima Release rimanda a `…/tag/build-N`: basta l'indirizzo per sapere il numero. */
    fun dalRimando(indirizzo: String, installed: Long): Update? =
        Regex("/tag/build-(\\d+)$").find(indirizzo)?.groupValues?.get(1)?.toLongOrNull()?.takeIf { it > installed }
            ?.let { Update("Agenti-$it.apk", it) }

    private fun dalSito(installed: Long): Update? {
        val conn = open("https://github.com/$REPO/releases/latest", "text/html")
        if (conn.responseCode !in 301..302) throw IOException("GitHub ${conn.responseCode}")
        return dalRimando(conn.getHeaderField("Location").orEmpty(), installed)
    }

    private val NOTE_GENERICHE = listOf("APK firmato", "APK di App Turni")

    /** Legge l'elenco delle Release di GitHub: dalla più recente, senza bozze e senza le note generiche. */
    fun parseNovita(json: String): List<Novita> {
        val arr = JSONArray(json)
        return (0 until arr.length()).mapNotNull { i ->
            val r = arr.getJSONObject(i)
            if (r.optBoolean("draft")) return@mapNotNull null
            val assets = r.optJSONArray("assets")
            val daAsset = (0 until (assets?.length() ?: 0)).mapNotNull { buildOf(assets!!.getJSONObject(it).optString("name")) }.maxOrNull()
            val build = daAsset ?: Regex("\\d+").find(r.optString("tag_name"))?.value?.toLongOrNull() ?: return@mapNotNull null
            val nota = r.optString("body").trim().let { b -> if (NOTE_GENERICHE.any { b.startsWith(it) }) "" else b }
            Novita(build, r.optString("published_at").take(10), nota)
        }.sortedByDescending { it.build }
    }

    fun novita(): List<Novita> {
        val conn = open("https://api.github.com/repos/$REPO/releases?per_page=30", "application/vnd.github+json")
        if (conn.responseCode != 200) throw IOException("GitHub ${conn.responseCode}: ${detail(conn)}")
        return parseNovita(conn.inputStream.bufferedReader().use { it.readText() })
    }

    fun download(update: Update, dest: File) {
        var conn = open("https://github.com/$REPO/releases/download/build-${update.code}/${update.name}", "application/octet-stream")
        // GitHub rimanda a un indirizzo firmato.
        if (conn.responseCode in 301..303 || conn.responseCode == 307) {
            val target = conn.getHeaderField("Location") ?: throw IOException("Download non disponibile")
            conn = open(target, "application/octet-stream")
        }
        if (conn.responseCode != 200) throw IOException("Download non riuscito (${conn.responseCode})")
        dest.parentFile?.mkdirs()
        conn.inputStream.use { input -> dest.outputStream().use { input.copyTo(it) } }
    }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Apre la schermata di Android dove si consente a quest'app di installare APK. */
    fun askInstallPermission(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun install(context: Context, apk: File, sottofondo: Boolean = false) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        // Da Android 12 l'aggiornamento di un'app installata da sé stessa può non chiedere conferma.
        if (android.os.Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("aggiornamento.apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val pending = PendingIntent.getBroadcast(
                context, id, Intent(context, InstallReceiver::class.java).putExtra(AggiornaDaSola.SOTTOFONDO, sottofondo),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pending.intentSender)
        }
    }
}

/** Riceve l'esito dell'installazione: chiede conferma all'utente o mostra l'errore. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (AggiornaDaSola.gestisce(context, intent)) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                confirm?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> {
                Rifiuti.volte++
                Toast.makeText(context, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "Installazione non riuscita", Toast.LENGTH_LONG).show()
            }
        }
    }
}
