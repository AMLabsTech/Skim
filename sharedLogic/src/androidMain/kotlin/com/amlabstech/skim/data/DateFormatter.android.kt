package com.amlabstech.skim.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val inputPatterns = listOf(
    "EEE, dd MMM yyyy HH:mm:ss Z",
    "EEE, dd MMM yyyy HH:mm:ss z",
    "EEE, d MMM yyyy HH:mm:ss Z",
    "EEE, d MMM yyyy HH:mm:ss z",
    "dd MMM yyyy HH:mm:ss Z",
    "yyyy-MM-dd'T'HH:mm:ssXXX",
    "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
    "yyyy-MM-dd'T'HH:mm:ss'Z'",
    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
    "yyyy-MM-dd HH:mm:ss",
    "yyyy-MM-dd",
)

actual fun formatTimestamp(millis: Long?): String? {
    if (millis == null) return null
    return SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault()).format(Date(millis))
}

actual fun parsePubDate(raw: String?): Long? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    for (pattern in inputPatterns) {
        val parser = SimpleDateFormat(pattern, Locale.US).apply {
            isLenient = true
            if (pattern.endsWith("'Z'")) {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }
        val parsed = runCatching { parser.parse(trimmed) }.getOrNull()
        if (parsed != null) {
            return parsed.time
        }
    }
    return null
}

actual fun currentTimeMillis(): Long = System.currentTimeMillis()