package com.amlabstech.skim.data

import com.prof18.rssparser.RssParser
import kotlinx.coroutines.flow.Flow

class SourceRepository(
    private val sourceDao: SourceDao,
    private val rssParser: RssParser = RssParser(),
) {
    fun observeSources(): Flow<List<SourceEntity>> = sourceDao.observeAll()

    suspend fun addSource(name: String, url: String) {
        val xml = runCatching { fetchUrlText(url) }.getOrDefault("")
        sourceDao.insert(SourceEntity(name = name, url = url, xml = xml))
    }

    suspend fun updateSource(source: SourceEntity, name: String, url: String) {
        val xml = if (url != source.url) {
            runCatching { fetchUrlText(url) }.getOrDefault("")
        } else {
            source.xml
        }
        sourceDao.update(id = source.id, name = name, url = url, xml = xml)
    }

    suspend fun deleteSources(ids: Set<Long>) {
        if (ids.isNotEmpty()) {
            sourceDao.deleteByIds(ids.toList())
        }
    }

    suspend fun refreshAllSources() {
        val sources = sourceDao.getAll()
        for (source in sources) {
            runCatching { fetchUrlText(source.url) }
                .onSuccess { xml ->
                    if (xml.isNotBlank()) {
                        sourceDao.updateXml(source.id, xml)
                    }
                }
        }
    }

    suspend fun parseFeedItems(sources: List<SourceEntity>): List<FeedItem> {
        val items = mutableListOf<FeedItem>()
        for (source in sources) {
            if (source.xml.isBlank()) continue
            val channel = runCatching { rssParser.parse(source.xml) }.getOrNull() ?: continue
            channel.items.forEachIndexed { index, item ->
                val title = item.title?.trim().orEmpty()
                if (title.isNotEmpty()) {
                    items += FeedItem(
                        id = "${source.id}:${item.guid ?: item.link ?: "$index:$title"}",
                        title = title,
                        imageUrl = item.image ?: channel.image?.url,
                        sourceId = source.id,
                        sourceName = source.name,
                        link = item.link,
                        pubDate = formatPubDate(item.pubDate),
                        author = item.author?.trim()?.takeIf { it.isNotEmpty() },
                    )
                }
            }
        }
        return items
    }

    suspend fun parseSourceIcons(sources: List<SourceEntity>): Map<Long, String> {
        val icons = mutableMapOf<Long, String>()
        for (source in sources) {
            if (source.xml.isBlank()) continue
            val iconUrl = runCatching { rssParser.parse(source.xml) }
                .getOrNull()
                ?.image
                ?.url
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            if (iconUrl != null) {
                icons[source.id] = iconUrl
            }
        }
        return icons
    }
}
