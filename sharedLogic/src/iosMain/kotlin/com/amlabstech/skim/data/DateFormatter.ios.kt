package com.amlabstech.skim.data

import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone

private val inputPatterns = listOf(
    "EEE, dd MMM yyyy HH:mm:ss Z",
    "EEE, dd MMM yyyy HH:mm:ss z",
    "yyyy-MM-dd'T'HH:mm:ssZ",
    "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
    "yyyy-MM-dd HH:mm:ss",
    "yyyy-MM-dd",
)

actual fun formatPubDate(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val outputFormatter = NSDateFormatter().apply {
        dateFormat = "HH:mm dd/MM/yyyy"
        timeZone = NSTimeZone.localTimeZone
    }
    val enUsLocale = NSLocale(localeIdentifier = "en_US_POSIX")
    for (pattern in inputPatterns) {
        val parser = NSDateFormatter().apply {
            locale = enUsLocale
            dateFormat = pattern
        }
        val date = parser.dateFromString(trimmed)
        if (date != null) {
            return outputFormatter.stringFromDate(date)
        }
    }
    return trimmed
}
