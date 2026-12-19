package com.amlabstech.skim.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val NEW_ARTICLES_CHANNEL_ID = "skim_new_articles"
private const val NEW_ARTICLES_CHANNEL_NAME = "New Articles"

@Volatile
private var notifierAppContext: Context? = null
private val nextNotificationId = AtomicInteger(1000)

internal fun initArticleNotifier(context: Context) {
    notifierAppContext = context.applicationContext
}

actual suspend fun notifyNewArticle(
    sourceName: String,
    title: String,
    imageUrl: String?,
) {
    val context = notifierAppContext ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }

    val bitmap = imageUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { url ->
        withContext(Dispatchers.IO) { downloadBitmap(url) }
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

    builder
        .setSmallIcon(android.R.drawable.stat_notify_more)
        .setContentTitle(title)
        .setContentText(sourceName)
        .setAutoCancel(true)

    if (bitmap != null) {
        builder
            .setLargeIcon(bitmap)
            .setStyle(
                Notification.BigPictureStyle()
                    .bigPicture(bitmap)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(sourceName),
            )
    }

    manager.notify(nextNotificationId.getAndIncrement(), builder.build())
}

private fun downloadBitmap(imageUrl: String): Bitmap? {
    return runCatching {
        val connection = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 5_000
            instanceFollowRedirects = true
        }
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            connection.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}