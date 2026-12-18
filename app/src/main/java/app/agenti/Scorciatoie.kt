package app.agenti

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/** Tenendo premuta l'icona dell'app compaiono i primi agenti: un tocco e partono verso l'app AI. */
object Scorciatoie {
    fun aggiorna(ctx: Context) {
        runCatching {
            val store = Store(ctx)
            val attivo = store.activeContext()
            val lista = store.agents(attivo.slug).take(4).map { a ->
                ShortcutInfoCompat.Builder(ctx, "agente-${a.id}")
                    .setShortLabel(a.name.take(24))
                    .setLongLabel("Invia «${a.name}»")
                    .setIcon(IconCompat.createWithResource(ctx, R.mipmap.ic_launcher))
                    .setIntent(Intent(ctx, ShareActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra(ShareActivity.AGENT_ID, a.id))
                    .build()
            }
            ShortcutManagerCompat.setDynamicShortcuts(ctx, lista)
        }
    }
}
