package com.vegasatech.ads.work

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.vegasatech.ads.MainActivity
import com.vegasatech.ads.R
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Store
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object Reminders {
    const val CHANNEL = "reminders"
    private const val DAILY = "daily-ad"

    fun createChannel(ctx: Context) {
        val ch = NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT)
        ch.description = "Daily ad, festival reminders and planned posts"
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** One morning check at about 9 am: daily ad and festival reminders. */
    fun syncDaily(ctx: Context) {
        val s = Store.state
        val wm = WorkManager.getInstance(ctx)
        if (!s.daily && !s.fest) { wm.cancelUniqueWork(DAILY); return }
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(LocalTime.of(9, 0))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val req = PeriodicWorkRequestBuilder<MorningWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun schedulePost(ctx: Context, adId: String, atMillis: Long, where: String) {
        val delay = (atMillis - System.currentTimeMillis()).coerceAtLeast(0)
        val req = OneTimeWorkRequestBuilder<PostWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("id" to adId, "where" to where))
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("post-$adId", ExistingWorkPolicy.REPLACE, req)
    }

    fun cancelPost(ctx: Context, adId: String) = WorkManager.getInstance(ctx).cancelUniqueWork("post-$adId")

    fun cancelAll(ctx: Context) = WorkManager.getInstance(ctx).cancelAllWork()

    fun show(ctx: Context, id: Int, title: String, body: String, adId: String? = null) {
        if (!canNotify(ctx)) return
        val open = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            adId?.let { putExtra("adId", it) }
        }
        val pi = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setColor(0xFFE5197F.toInt())
            .setContentTitle(title).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi).setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(id, n) }
    }
}

class MorningWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        Store.load(applicationContext)
        val s = Store.state
        if (s.fest) {
            val soon = Catalog.festsSorted().firstOrNull { it.second in listOf(0, 3, 7) }
            if (soon != null) {
                val (f, d) = soon
                val when_ = if (d == 0) "is today" else "is in $d days"
                Reminders.show(applicationContext, 2001, "🎉 ${f.name} $when_", "Make your ${f.name} ad now and share it early.")
                return Result.success()
            }
        }
        if (s.daily) {
            val idea = Catalog.ideasFor(s.brand.cat, (System.currentTimeMillis() / 86_400_000L).toInt()).first()
            Reminders.show(applicationContext, 2000, "☀️ Your ad for today is ready", "${idea.title} — tap to share it on WhatsApp.")
        }
        return Result.success()
    }
}

class PostWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        Store.load(applicationContext)
        val id = inputData.getString("id") ?: return Result.success()
        val ad = Store.ad(id) ?: return Result.success()
        val where = inputData.getString("where").orEmpty()
        Reminders.show(applicationContext, id.hashCode(), "⏰ Time to post your ad",
            "“${ad.title}” is ready for $where. Tap to share it now.", id)
        return Result.success()
    }
}
