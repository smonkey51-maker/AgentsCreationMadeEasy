package app.agenti

import org.junit.Assert.assertEquals
import org.junit.Test

class NovitaTest {
    @Test fun leggeLeReleaseDallaPiuRecente() {
        val json = """[
          {"tag_name":"build-5","published_at":"2026-12-10T10:00:00Z","draft":false,"body":"Widget settimana","assets":[{"name":"X-5.apk"}]},
          {"tag_name":"build-7","published_at":"2026-12-13T09:00:00Z","draft":false,"body":"APK firmato con la chiave fissa","assets":[{"name":"X-7.apk"}]},
          {"tag_name":"build-6","published_at":"2026-12-11T09:00:00Z","draft":true,"body":"bozza","assets":[]}
        ]"""
        val l = Updater.parseNovita(json)
        assertEquals(listOf(7L, 5L), l.map { it.build })
        assertEquals("", l[0].testo)
        assertEquals("Widget settimana", l[1].testo)
        assertEquals("2026-12-10", l[1].data)
    }
}
