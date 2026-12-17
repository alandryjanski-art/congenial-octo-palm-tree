package com.ascend.app.daily

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ascend.app.R
import com.ascend.app.data.AscendDatabase
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DailyReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val today=LocalDate.now().toString()
        val due=withContext(Dispatchers.IO) { AscendDatabase(applicationContext).tasks().filter { !it.done && it.due==today } }
        if(due.isEmpty()) return Result.success()
        if(Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(applicationContext,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return Result.success()
        val manager=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26) manager.createNotificationChannel(NotificationChannel(CHANNEL_ID,"Przypomnienia ASCEND",NotificationManager.IMPORTANCE_DEFAULT))
        val titles=due.take(5).joinToString("\n") { "• ${it.title}" } + if(due.size>5) "\n… i jeszcze ${due.size-5}" else ""
        val notification=NotificationCompat.Builder(applicationContext,CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("ASCEND: zadania na dziś")
            .setContentText("Masz ${due.size} nieukończonych zadań.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(titles))
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID,notification) }
        return Result.success()
    }

    companion object {
        private const val CHANNEL_ID="ascend_daily_reminders"
        private const val NOTIFICATION_ID=3001
    }
}

object ReminderScheduler {
    fun schedule(context: Context) {
        val now=ZonedDateTime.now()
        var next=now.withHour(8).withMinute(0).withSecond(0).withNano(0)
        if(!next.isAfter(now)) next=next.plusDays(1)
        val delay=Duration.between(now,next).toMillis().coerceAtLeast(0)
        val request=PeriodicWorkRequestBuilder<DailyReminderWorker>(24,TimeUnit.HOURS)
            .setInitialDelay(delay,TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("ascend_daily_due_reminders",ExistingPeriodicWorkPolicy.KEEP,request)
    }
}
