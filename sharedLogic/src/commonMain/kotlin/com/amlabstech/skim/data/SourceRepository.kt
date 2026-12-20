package com.amlabstech.skim.data

import com.prof18.rssparser.RssParser
import kotlinx.coroutines.flow.Flow

/** Android's periodic background work can't run more often than every 15 minutes. */
const val MIN_REFRESH_INTERVAL_MINUTES = 15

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
                refreshIntervalMinutes = refreshIntervalMinutes.coerceAtLeast(MIN_REFRESH_INTERVAL_MINUTES),
            ),
        )
        syncSource(
            sourceId = id,
            sourceName = name,
            url = url,
            isInitialFetch = true,
            notifyNewArticles = false,
        )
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
            refreshIntervalMinutes = refreshIntervalMinutes.coerceAtLeast(MIN_REFRESH_INTERVAL_MINUTES),
        )
        if (url != source.url) {
            feedItemDao.deleteBySource(source.id)
            sourceDao.updateIcon(source.id, null)
            syncSource(
                sourceId = source.id,
                sourceName = name,
                url = url,
                isInitialFetch = true,
                notifyNewArticles = false,
            )
        }
    }

    suspend fun deleteSources(ids: Set<Long>) {
        if (ids.isNotEmpty()) {
            sourceDao.deleteByIds(ids.toList())
        }
    }

    suspend fun refreshSource(source: SourceEntity, notifyNewArticles: Boolean = true) {
        syncSource(
            sourceId = source.id,
            sourceName = source.name,
            url = source.url,
            isInitialFetch = source.lastRefreshedAt == null,
            notifyNewArticles = notifyNewArticles,
        )
    }

    suspend fun refreshAllSources(notifyNewArticles: Boolean = true) {
        for (source in sourceDao.getAll()) {
            syncSource(
                sourceId = source.id,
                sourceName = source.name,
                url = source.url,
                isInitialFetch = source.lastRefreshedAt == null,
                notifyNewArticles = notifyNewArticles,
            )
        }
    }

    suspend fun refreshDueSources(
        nowMillis: Long = currentTimeMillis(),
        notifyNewArticles: Boolean = true,
    ): Int {
        var refreshedCount = 0
        for (source in sourceDao.getAll()) {
            val lastRefreshedAt = source.lastRefreshedAt
            val intervalMs = source.refreshIntervalMinutes.coerceAtLeast(MIN_REFRESH_INTERVAL_MINUTES) * 60_000L
            if (lastRefreshedAt == null || (nowMillis - lastRefreshedAt) >= intervalMs) {
                val fetched = syncSource(
                    sourceId = source.id,
                    sourceName = source.name,
                    url = source.url,
                    isInitialFetch = lastRefreshedAt == null,
                    notifyNewArticles = notifyNewArticles,
                )
                if (fetched) {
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
            val intervalMs = source.refreshIntervalMinutes.coerceAtLeast(MIN_REFRESH_INTERVAL_MINUTES) * 60_000L
            (lastRefreshedAt + intervalMs).coerceAtLeast(nowMillis)
        }
    }

    private suspend fun syncSource(
        sourceId: Long,
        sourceName: String,
        url: String,
        isInitialFetch: Boolean,
        notifyNewArticles: Boolean,
    ): Boolean {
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
                    isRead = isInitialFetch,
                )
            }
        }
        // Oldest first, so newer items get higher ids and sort first.
        val orderedEntities = entities.asReversed()
        val insertedRowIds = feedItemDao.insertAll(orderedEntities)
        sourceDao.updateLastRefreshedAt(sourceId, currentTimeMillis())

        if (!isInitialFetch && notifyNewArticles) {
            orderedEntities.forEachIndexed { index, item ->
                val rowId = insertedRowIds.getOrNull(index) ?: -1L
                if (!item.isRead && rowId != -1L) {
                    notifyNewArticle(
                        sourceName = sourceName,
                        title = item.title,
                        imageUrl = item.imageUrl,
                        itemId = rowId,
                        link = item.link,
                    )
                }
            }
        }
        return true
    }
}