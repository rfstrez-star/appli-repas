package fr.appli.repas.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import fr.appli.repas.MainActivity
import fr.appli.repas.R
import fr.appli.repas.core.Catalog
import fr.appli.repas.core.PromotionMatcher
import fr.appli.repas.core.Stores
import fr.appli.repas.data.PromoRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Vérification quotidienne des promotions : télécharge les promos relevées automatiquement,
 * puis prévient pour les nouvelles promos qui concernent nos recettes, et pour celles
 * qui se terminent demain.
 */
class PromoCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = PromoRepository(applicationContext)
        repo.refreshRemote()
        val today = LocalDate.now()
        repo.purgeOld(today)
        val catalog = Catalog.loadDefault()
        val relevant = PromotionMatcher.relevant(repo.all(), catalog, today)
        val notified = repo.notified.toMutableSet()

        val fmt = DateTimeFormatter.ofPattern("dd/MM", Locale.FRANCE)
        for ((promo, recipes) in relevant) {
            val store = Stores.DEFAULT.firstOrNull { it.id == promo.storeId }?.let { "${it.name} ${it.town}" } ?: promo.storeId
            val price = promo.unitPrice?.let { String.format(Locale.FRANCE, " à %.2f €", it) } ?: ""
            val end = java.time.LocalDate.parse(promo.endDate).format(fmt)
            val newKey = "new:${promo.id}"
            val endKey = "end:${promo.id}"
            if (newKey !in notified) {
                notify(
                    applicationContext, promo.id.hashCode(),
                    "Promo : ${promo.label}$price",
                    "$store, jusqu'au $end. Utile pour ${recipes.size} recette(s) : ${recipes.take(2).joinToString { it.name }}.",
                )
                notified += newKey
            } else if (promo.daysLeft(today) == 1L && endKey !in notified) {
                notify(
                    applicationContext, promo.id.hashCode() + 1,
                    "Dernier jour demain : ${promo.label}$price",
                    "$store. Pensez-y si vous faites les courses.",
                )
                notified += endKey
            }
        }
        repo.notified = notified
        return Result.success()
    }

    companion object {
        private const val CHANNEL = "promos"
        private const val WORK = "verification-promos"

        /** Programme la vérification une fois par jour, quand le téléphone a du réseau. */
        fun schedule(context: Context) {
            createChannel(context)
            val request = PeriodicWorkRequestBuilder<PromoCheckWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        private fun createChannel(context: Context) {
            val channel = NotificationChannel(CHANNEL, "Promotions des magasins", NotificationManager.IMPORTANCE_DEFAULT)
            channel.description = "Nouvelles promos utiles pour vos recettes, et promos qui se terminent."
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        fun notify(context: Context, id: Int, title: String, text: String) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("onglet", "promos")
            }
            val pending = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}
