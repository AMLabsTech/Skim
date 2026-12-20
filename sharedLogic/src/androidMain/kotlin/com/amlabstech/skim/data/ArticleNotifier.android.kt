package com.amlabstech.skim.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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

const val EXTRA_ARTICLE_ID = "com.amlabstech.skim.EXTRA_ARTICLE_ID"
const val EXTRA_ARTICLE_SOURCE = "com.amlabstech.skim.EXTRA_ARTICLE_SOURCE"
const val EXTRA_ARTICLE_LINK = "com.amlabstech.skim.EXTRA_ARTICLE_LINK"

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
    itemId: Long,
    link: String?,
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

    val notificationId = nextNotificationId.getAndIncrement()
    val contentIntent = context.packageManager
        .getLaunchIntentForPackage(context.packageName)
        ?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ARTICLE_ID, itemId)
            putExtra(EXTRA_ARTICLE_SOURCE, sourceName)
            putExtra(EXTRA_ARTICLE_LINK, link.orEmpty())
        }
        ?.let { intent ->
            PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

    builder
        .setSmallIcon(android.R.drawable.stat_notify_more)
        .setContentTitle(title)
        .setContentText(sourceName)
        .setAutoCancel(true)

    if (contentIntent != null) {
        builder.setContentIntent(contentIntent)
    }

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

    manager.notify(notificationId, builder.build())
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