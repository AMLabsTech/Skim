package com.amlabstech.skim.data

data class FeedItem(
    val id: String,
    val title: String,
    val imageUrl: String?,
    val sourceId: Long,
    val sourceName: String,
    val link: String?,
    val pubDate: String?,
    val author: String?,
)
