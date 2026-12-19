package com.amlabstech.skim.data

data class FeedItem(
    val id: Long,
    val title: String,
    val imageUrl: String?,
    val sourceId: Long,
    val sourceName: String,
    val link: String?,
    val pubDate: Long?,
    val isRead: Boolean,
    val isSaved: Boolean,
)