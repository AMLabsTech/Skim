package com.amlabstech.skim.data

import com.prof18.rssparser.RssParser
import kotlinx.coroutines.flow.Flow

class SourceRepository(
    private val sourceDao: SourceDao,
    private val feedItemDao: FeedItemDao,
    private val rssParser: RssParser = RssParser(),
) {
    fun observeSources(): Flow<List<SourceEntity>> = sourceDao.observeAll()

    fun observeFeedItems(): Flow<List<FeedItem>> = feedItemDao.observeAll()

    suspend fun markRead(itemId: Long) = feedItemDao.markRead(itemId)

    suspend fun setRead(itemIds: Set<Long>, read: Boolean) {
        if (itemIds.isNotEmpty()) {
            feedItemDao.setReadByIds(itemIds.toList(), read)
        }
    }

    suspend fun setSaved(itemId: Long, saved: Boolean) = feedItemDao.setSaved(itemId, saved)

    suspend fun addSource(name: String, url: String, refreshIntervalMinutes: Int = 30) {
        val id = sourceDao.insert(
            SourceEntity(
                name = name,
                url = url,
                refreshIntervalMinutes = refreshIntervalMinutes.coerceAtLeast(1),
            ),
        )
        syncSource(id, url)
    }

    suspend fun updateSource(
        source: SourceEntity,
        name: String,
        url: String,
        refreshIntervalMinutes: Int = source.refreshIntervalMinutes,
    ) {
        sourceDao.update(
            id = source.id,
            name = name,
            url = url,
            refreshIntervalMinutes = refreshIntervalMinutes.coerceAtLeast(1),
        )
        if (url != source.url) {
            feedItemDao.deleteBySource(source.id)
            sourceDao.updateIcon(source.id, null)
            syncSource(source.id, url)
        }
    }

    suspend fun deleteSources(ids: Set<Long>) {
        if (ids.isNotEmpty()) {
            sourceDao.deleteByIds(ids.toList())
        }
    }

    suspend fun refreshSource(source: SourceEntity) {
        syncSource(source.id, source.url)
    }

    suspend fun refreshAllSources() {
        for (source in sourceDao.getAll()) {
            syncSource(source.id, source.url)
        }
    }

    suspend fun refreshDueSources(nowMillis: Long = currentTimeMillis()): Int {
        var refreshedCount = 0
        for (source in sourceDao.getAll()) {
            val lastRefreshedAt = source.lastRefreshedAt
            val intervalMs = source.refreshIntervalMinutes.coerceAtLeast(1) * 60_000L
            if (lastRefreshedAt == null || (nowMillis - lastRefreshedAt) >= intervalMs) {
                if (syncSource(source.id, source.url)) {
                    refreshedCount++
                }
            }
        }
        return refreshedCount
    }

    suspend fun nextRefreshTimeMillis(nowMillis: Long = currentTimeMillis()): Long? {
        val sources = sourceDao.getAll()
        if (sources.isEmpty()) return null
        return sources.minOf { source ->
            val lastRefreshedAt = source.lastRefreshedAt ?: return@minOf nowMillis
            val intervalMs = source.refreshIntervalMinutes.coerceAtLeast(1) * 60_000L
            (lastRefreshedAt + intervalMs).coerceAtLeast(nowMillis)
        }
    }

    private suspend fun syncSource(sourceId: Long, url: String): Boolean {
        val xml = runCatching { fetchUrlText(url) }.getOrNull()?.takeIf { it.isNotBlank() } ?: return false
        val channel = runCatching { rssParser.parse(xml) }.getOrNull() ?: return false
        sourceDao.updateIcon(sourceId, channel.image?.url?.trim()?.takeIf { it.isNotEmpty() })
        val entities = channel.items.mapNotNull { item ->
            val title = item.title?.trim().orEmpty()
            if (title.isEmpty()) {
                null
            } else {
                FeedItemEntity(
                    sourceId = sourceId,
                    guid = item.guid ?: item.link ?: title,
                    title = title,
                    imageUrl = item.image ?: channel.image?.url,
                    pubDate = parsePubDate(item.pubDate),
                    link = item.link,
                )
            }
        }
        // Oldest first, so newer items get higher ids and sort first.
        feedItemDao.insertAll(entities.asReversed())
        sourceDao.updateLastRefreshedAt(sourceId, currentTimeMillis())
        return true
    }
}