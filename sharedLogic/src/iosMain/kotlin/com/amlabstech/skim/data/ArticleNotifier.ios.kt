package com.amlabstech.skim.data

import platform.Foundation.NSUUID
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

actual fun notifyNewArticle(sourceName: String, title: String) {
    val content = UNMutableNotificationContent().apply {
        setTitle(sourceName)
        setBody(title)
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