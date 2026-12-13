package app.agenti

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Ogni poche ore controlla se c'è una build nuova e avvisa una volta sola per ogni build. */
object AvvisoAggiornamento {
    private const val CANALE = "aggiornamenti"
    private const val PREFS = "aggiornamenti"

    fun pianifica(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<Controllo>(6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("avviso-aggiornamenti", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun permesso(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Chiede il permesso per le notifiche una sola volta, all'apertura dell'app. */
    fun chiediPermesso(activity: Activity) {
        if (permesso(activity)) return
        val sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (sp.getBoolean("chiesto", false)) return
        sp.edit().putBoolean("chiesto", true).apply()
        activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    class Controllo(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
        override suspend fun doWork(): Result {
            val token = Secret(ctx, "github").get() ?: return Result.success()
            val nuova = runCatching { Updater.check(token, Updater.installedBuild(ctx)) }.getOrNull() ?: return Result.success()
            val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (sp.getLong("avvisata", 0) >= nuova.code) return Result.success()
            if (avvisa(nuova.code)) sp.edit().putLong("avvisata", nuova.code).apply()
            return Result.success()
        }

        private fun avvisa(build: Long): Boolean {
            if (!permesso(ctx)) return false
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CANALE, "Aggiornamenti dell’app", NotificationManager.IMPORTANCE_LOW))
            val apri = PendingIntent.getActivity(
                ctx, 4, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val n = android.app.Notification.Builder(ctx, CANALE)
                .setSmallIcon(R.drawable.ic_foreground).setContentTitle("Nuova versione di Agenti")
                .setContentText("Build $build disponibile: apri l’app per aggiornare.")
                .setContentIntent(apri).setAutoCancel(true).build()
            return runCatching { nm.notify(4, n) }.isSuccess
        }
    }
}
