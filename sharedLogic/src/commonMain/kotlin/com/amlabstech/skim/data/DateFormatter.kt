package com.amlabstech.skim.data

/** Parses an RSS/Atom date string into epoch milliseconds, or null if it can't be parsed. */
expect fun parsePubDate(raw: String?): Long?

/** Formats epoch milliseconds for display in the device's local time zone. */
expect fun formatTimestamp(millis: Long?): String?

/** Returns the current wall-clock time in epoch milliseconds. */
expect fun currentTimeMillis(): Long