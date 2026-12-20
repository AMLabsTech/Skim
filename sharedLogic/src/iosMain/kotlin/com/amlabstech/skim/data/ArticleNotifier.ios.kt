package com.amlabstech.skim.data

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUUID
import platform.Foundation.writeToURL
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationAttachment
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

actual suspend fun notifyNewArticle(
    sourceName: String,
    title: String,
    imageUrl: String?,
    itemId: Long,
    link: String?,
) {
    val trimmedUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() }
    val remoteUrl = trimmedUrl?.let { NSURL.URLWithString(it) }

    if (remoteUrl == null) {
        postNotification(
            sourceName = sourceName,
            title = title,
            attachment = null,
            itemId = itemId,
            link = link,
        )
        return
    }

    NSURLSession.sharedSession.dataTaskWithURL(remoteUrl) { data, _, _ ->
        val attachment = data?.let { createTempImageAttachment(it, remoteUrl) }
        postNotification(
            sourceName = sourceName,
            title = title,
            attachment = attachment,
            itemId = itemId,
            link = link,
        )
    }.resume()
}

private fun postNotification(
    sourceName: String,
    title: String,
    attachment: UNNotificationAttachment?,
    itemId: Long,
    link: String?,
) {
    val content = UNMutableNotificationContent().apply {
        setTitle(title)
        setSubtitle(sourceName)
        setUserInfo(
            mapOf(
                "itemId" to itemId,
                "sourceName" to sourceName,
                "link" to link.orEmpty(),
            ),
        )
        if (attachment != null) {
            setAttachments(listOf(attachment))
        }
    }
    val request = UNNotificationRequest.requestWithIdentifier(
        identifier = "skim_article_${NSUUID().UUIDString}",
        content = content,
        trigger = null,
    )
    UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(
        request = request,
        withCompletionHandler = null,
    )
}

@OptIn(ExperimentalForeignApi::class)
private fun createTempImageAttachment(
    data: NSData,
    remoteUrl: NSURL,
): UNNotificationAttachment? {
    val ext = remoteUrl.pathExtension?.lowercase()?.takeIf {
        it in setOf("jpg", "jpeg", "png", "gif")
    } ?: "jpg"
    val fileUrl = NSURL.fileURLWithPath("${NSTemporaryDirectory()}skim_${NSUUID().UUIDString}.$ext")
    if (!data.writeToURL(fileUrl, atomically = true)) return null
    return UNNotificationAttachment.attachmentWithIdentifier(
        identifier = "image",
        URL = fileUrl,
        options = null,
        error = null,
    )
}