package com.amlabstech.skim.data

/** Parses an RSS/Atom date string into epoch milliseconds, or null if it can't be parsed. */
expect fun parsePubDate(raw: String?): Long?

/** Formats epoch milliseconds for display in the device's local time zone. */
expect fun formatTimestamp(millis: Long?): String?

/** Returns the current wall-clock time in epoch milliseconds. */
expect fun currentTimeMillis(): Long

/** Formats epoch milliseconds relative to [nowMillis] for posts within 2 days, otherwise as a date. */
fun formatRelativeTimestamp(millis: Long?, nowMillis: Long = currentTimeMillis()): String? {
    if (millis == null) return null
    val diffMs = nowMillis - millis
    val twoDaysMs = 2L * 24 * 60 * 60 * 1000
    if (diffMs < 0 || diffMs >= twoDaysMs) {
        return formatTimestamp(millis)
    }
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        else -> "${days}d ago"
    }
}