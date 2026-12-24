package com.example.core

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class PublicFeedEntry(
    val title: String,
    val link: String,
    val publishedDate: String,
    val sourceName: String,
)

class PublicFeedService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    /**
     * Fetches real public Google News RSS items for a niche/query without any API key.
     */
    suspend fun fetchPublicNewsTrends(query: String, limit: Int = 8): Result<List<PublicFeedEntry>> =
        withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(query.trim().ifBlank { "YouTube AI storytelling trends" }, "UTF-8")
                val url = "https://news.google.com/rss/search?q=$encoded&hl=en-US&gl=US&ceid=US:en"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 NEXUS-AI-Research/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("RSS HTTP ${response.code}"))
                    }
                    val xml = response.body?.string().orEmpty()
                    val entries = parseRssXml(xml, limit, defaultSource = "Google News Public RSS")
                    Result.success(entries)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Fetches real recent uploads from a public YouTube channel ID RSS feed.
     * Note: YouTube public RSS returns recent video titles/links/dates only — not private Analytics or subscriber counts.
     */
    suspend fun fetchYouTubeChannelFeed(channelId: String, limit: Int = 6): Result<List<PublicFeedEntry>> =
        withContext(Dispatchers.IO) {
            try {
                val cleanId = channelId.trim()
                if (!cleanId.startsWith("UC") || cleanId.length < 16) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Provide a valid public YouTube channel ID starting with UC.")
                    )
                }
                val url = "https://www.youtube.com/feeds/videos.xml?channel_id=$cleanId"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 NEXUS-AI-Channel/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("YouTube RSS HTTP ${response.code}"))
                    }
                    val xml = response.body?.string().orEmpty()
                    val entries = parseAtomXml(xml, limit)
                    Result.success(entries)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseRssXml(xml: String, limit: Int, defaultSource: String): List<PublicFeedEntry> {
        val list = mutableListOf<PublicFeedEntry>()
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        var inItem = false
        var title = ""
        var link = ""
        var pubDate = ""
        var source = defaultSource

        while (event != XmlPullParser.END_DOCUMENT && list.size < limit) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "item" -> {
                        inItem = true
                        title = ""
                        link = ""
                        pubDate = ""
                        source = defaultSource
                    }
                    "title" -> if (inItem) title = parser.nextText().trim()
                    "link" -> if (inItem) link = parser.nextText().trim()
                    "pubDate" -> if (inItem) pubDate = parser.nextText().trim()
                    "source" -> if (inItem) source = parser.nextText().trim().ifBlank { defaultSource }
                }
                XmlPullParser.END_TAG -> if (parser.name == "item" && inItem) {
                    if (title.isNotBlank()) {
                        list.add(PublicFeedEntry(title, link, pubDate, source))
                    }
                    inItem = false
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseAtomXml(xml: String, limit: Int): List<PublicFeedEntry> {
        val list = mutableListOf<PublicFeedEntry>()
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        var inEntry = false
        var title = ""
        var link = ""
        var published = ""

        while (event != XmlPullParser.END_DOCUMENT && list.size < limit) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "entry" -> {
                        inEntry = true
                        title = ""
                        link = ""
                        published = ""
                    }
                    "title" -> if (inEntry) title = parser.nextText().trim()
                    "published" -> if (inEntry) published = parser.nextText().trim()
                    "link" -> if (inEntry) {
                        val href = parser.getAttributeValue(null, "href").orEmpty()
                        if (href.isNotBlank()) link = href
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name == "entry" && inEntry) {
                    if (title.isNotBlank()) {
                        list.add(PublicFeedEntry(title, link, published, "YouTube Public Feed"))
                    }
                    inEntry = false
                }
            }
            event = parser.next()
        }
        return list
    }
}
