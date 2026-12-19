package com.amlabstech.skim.data

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

private val inputPatterns = listOf(
    "EEE, dd MMM yyyy HH:mm:ss Z",
    "EEE, dd MMM yyyy HH:mm:ss z",
    "EEE, d MMM yyyy HH:mm:ss Z",
    "yyyy-MM-dd'T'HH:mm:ssXXX",
    "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
    "yyyy-MM-dd'T'HH:mm:ssZ",
    "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
    "yyyy-MM-dd HH:mm:ss",
    "yyyy-MM-dd",
)

actual fun formatTimestamp(millis: Long?): String? {
    if (millis == null) return null
    val outputFormatter = NSDateFormatter().apply {
        dateFormat = "HH:mm dd/MM/yyyy"
        timeZone = NSTimeZone.localTimeZone
    }
    return outputFormatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(millis / 1000.0))
}

actual fun parsePubDate(raw: String?): Long? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val enUsLocale = NSLocale(localeIdentifier = "en_US_POSIX")
    for (pattern in inputPatterns) {
        val parser = NSDateFormatter().apply {
            locale = enUsLocale
            dateFormat = pattern
        }
        val date = parser.dateFromString(trimmed)
        if (date != null) {
            return (date.timeIntervalSince1970 * 1000).toLong()
        }
    }
    return null
}

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()