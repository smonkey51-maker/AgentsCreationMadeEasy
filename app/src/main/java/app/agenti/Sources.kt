package app.agenti

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import android.provider.OpenableColumns
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Le fonti da cui un agente attinge oltre alle sue istruzioni: memoria, documenti e agenda. */
object Sources {
    fun extras(context: Context, store: Store, slug: String, agent: Agent): Extras = Extras(
        memory = store.memory(slug, agent.id),
        agenda = if (agent.agendaDays > 0) agenda(context, agent.agendaDays) else "",
        agendaDays = agent.agendaDays,
        attachments = store.attachments(slug, agent.id),
    )

    fun canReadCalendar(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Gli eventi dei calendari del telefono (compreso Google Calendar) nei prossimi `days` giorni, uno per riga. */
    fun agenda(context: Context, days: Int): String {
        if (!canReadCalendar(context)) return ""
        val start = System.currentTimeMillis()
        val end = start + days * 86_400_000L
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, start); ContentUris.appendId(it, end)
        }.build()
        val columns = arrayOf(
            CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.EVENT_LOCATION,
        )
        val rows = mutableListOf<String>()
        context.contentResolver.query(uri, columns, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
            while (c.moveToNext() && rows.size < MAX_EVENTS) {
                rows += formatEvent(c.getString(0).orEmpty(), c.getLong(1), c.getLong(2), c.getInt(3) == 1, c.getString(4).orEmpty())
            }
        }
        return rows.joinToString("\n")
    }

    private val day = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)
    private val hour = DateTimeFormatter.ofPattern("HH:mm", Locale.ITALIAN)

    internal fun formatEvent(title: String, begin: Long, end: Long, allDay: Boolean, place: String): String {
        // Gli eventi di giornata intera sono memorizzati a mezzanotte UTC, gli altri nel fuso del telefono.
        val zone = if (allDay) ZoneOffset.UTC else ZoneId.systemDefault()
        val b = Instant.ofEpochMilli(begin).atZone(zone)
        val e = Instant.ofEpochMilli(end).atZone(zone)
        val when_ = if (allDay) "${day.format(b)}, giornata intera" else "${day.format(b)} ${hour.format(b)}–${hour.format(e)}"
        return "- $when_: ${title.ifBlank { "(senza titolo)" }}" + if (place.isNotBlank()) " ($place)" else ""
    }

    /**
     * Legge un documento scelto dal selettore di file di Android (quindi anche da Google Drive).
     * I Documenti Google vengono esportati come testo. Restituisce null se non è un testo o supera il limite.
     */
    fun readDocument(context: Context, uri: Uri, maxBytes: Int): Attachment? {
        val resolver = context.contentResolver
        var name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "documento.txt"
        val virtual = resolver.getType(uri)?.startsWith("application/vnd.google-apps") == true
        val bytes = if (virtual) {
            if (!name.endsWith(".txt")) name += ".txt"
            resolver.openTypedAssetFileDescriptor(uri, "text/plain", null)?.createInputStream()?.use { it.readUpTo(maxBytes + 1) }
        } else resolver.openInputStream(uri)?.use { it.readUpTo(maxBytes + 1) }
        if (bytes == null || bytes.size > maxBytes || bytes.any { it == 0.toByte() }) return null
        return Attachment(name, bytes.toString(Charsets.UTF_8))
    }

    private const val MAX_EVENTS = 60
}

/** Legge al massimo [limit] byte (readNBytes esiste solo da Android 13). */
fun java.io.InputStream.readUpTo(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var left = limit
    while (left > 0) {
        val n = read(buf, 0, minOf(buf.size, left))
        if (n < 0) break
        out.write(buf, 0, n)
        left -= n
    }
    return out.toByteArray()
}
