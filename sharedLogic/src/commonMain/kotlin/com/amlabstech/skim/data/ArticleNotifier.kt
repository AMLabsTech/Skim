package com.amlabstech.skim.data

/** Posts a local notification for a newly fetched unread article. */
expect suspend fun notifyNewArticle(
    sourceName: String,
    title: String,
    imageUrl: String? = null,
    itemId: Long = 0L,
    link: String? = null,
)