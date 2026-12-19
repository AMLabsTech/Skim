package com.amlabstech.skim.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.util.concurrent.atomic.AtomicInteger

private const val NEW_ARTICLES_CHANNEL_ID = "skim_new_articles"
private const val NEW_ARTICLES_CHANNEL_NAME = "New Articles"

@Volatile
private var notifierAppContext: Context? = null
private val nextNotificationId = AtomicInteger(1000)

internal fun initArticleNotifier(context: Context) {
    notifierAppContext = context.applicationContext
}

actual fun notifyNewArticle(sourceName: String, title: String) {
    val context = notifierAppContext ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }

    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            NEW_ARTICLES_CHANNEL_ID,
            NEW_ARTICLES_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
        Notification.Builder(context, NEW_ARTICLES_CHANNEL_ID)
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(context)
    }

    val notification = builder
        .setSmallIcon(android.R.drawable.stat_notify_more)
        .setContentTitle(sourceName)
        .setContentText(title)
        .setAutoCancel(true)
        .build()

    manager.notify(nextNotificationId.getAndIncrement(), notification)
}