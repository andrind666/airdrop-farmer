package com.airdropfarmer.app.scanner.adapter

import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.scanner.engine.UrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches user-configured public HTTPS RSS/Atom feeds (e.g., official protocol blogs).
 * Strictly rejects non-HTTPS, localhost, and private IP addresses.
 */
@Singleton
class WebsiteSourceAdapter @Inject constructor(
    private val okHttpClient: OkHttpClient
) : AirdropSourceAdapter {

    override val platform: SourcePlatform = SourcePlatform.WEBSITE

    override fun evaluateConnectionStatus(config: ScannerSourceConfig, hasToken: Boolean): SourceConnectionStatus {
        val urls = parseFeedUrls(config.targetsCsv)
        return if (urls.isEmpty()) SourceConnectionStatus.NOT_CONFIGURED else config.connectionStatus
    }

    override suspend fun fetchLatestPosts(
        config: ScannerSourceConfig,
        keywords: List<String>
    ): AdapterScanResult = withContext(Dispatchers.IO) {
        val feedUrls = parseFeedUrls(config.targetsCsv)
        if (feedUrls.isEmpty()) {
            return@withContext AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.NOT_CONFIGURED,
                errorMessage = "Add one or more official HTTPS RSS/Atom feed URLs in Sources."
            )
        }

        val posts = mutableListOf<RawScannedPost>()
        var lastError: String? = null

        for (url in feedUrls.take(5)) {
            if (!UrlValidator.isSafePublicUrl(url, requireHttps = true)) {
                lastError = "Blocked unsafe URL: $url"
                continue
            }
            val result = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "AIAirdropFarmer/2.0 (Android RSS Reader)")
                    .get()
                    .build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (resp.code == 429) {
                        return@withContext AdapterScanResult(
                            platform = platform,
                            status = SourceConnectionStatus.RATE_LIMITED,
                            posts = posts,
                            errorMessage = "Feed rate limit reached (HTTP 429).",
                            rateLimitResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                                resp.header("Retry-After"), null
                            )
                        )
                    }
                    if (!resp.isSuccessful) {
                        lastError = "${UrlValidator.extractDomain(url)} HTTP ${resp.code}"
                        return@runCatching
                    }
                    val bodyBytes = resp.body?.bytes() ?: return@runCatching
                    val xml = String(bodyBytes.take(MAX_FEED_BYTES).toByteArray(), Charsets.UTF_8)
                    posts.addAll(parseRssOrAtom(xml, url))
                }
            }
            if (result.isFailure) {
                lastError = result.exceptionOrNull()?.localizedMessage ?: "Feed read failed"
            }
        }

        if (posts.isEmpty() && lastError != null) {
            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.ERROR,
                errorMessage = lastError
            )
        } else {
            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.CONNECTED,
                posts = posts
            )
        }
    }

    private fun parseFeedUrls(csv: String): List<String> =
        csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    private fun parseRssOrAtom(xml: String, feedUrl: String): List<RawScannedPost> {
        val out = mutableListOf<RawScannedPost>()
        runCatching {
            val factory = XmlPullParserFactory.newInstance().apply {
                isNamespaceAware = false
                setFeature("http://xmlpull.org/v1/doc/features.html#process-docdecl", false)
            }
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var insideItem = false
            var currentTag = ""
            var title = ""
            var desc = ""
            var link = ""

            while (eventType != XmlPullParser.END_DOCUMENT && out.size < 20) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.lowercase()
                        currentTag = tag
                        if (tag == "item" || tag == "entry") {
                            insideItem = true
                            title = ""; desc = ""; link = ""
                        } else if (insideItem && tag == "link") {
                            parser.getAttributeValue(null, "href")?.let { href ->
                                if (link.isBlank()) link = href
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideItem) {
                            when (currentTag) {
                                "title" -> title += parser.text
                                "description", "summary", "content" -> desc += parser.text
                                "link" -> link += parser.text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.lowercase()
                        if (tag == "item" || tag == "entry") {
                            val cleanUrl = link.trim()
                            val cleanTitle = stripHtml(title)
                            val cleanDesc = stripHtml(desc).take(400)
                            if (cleanTitle.isNotEmpty() && UrlValidator.isSafePublicUrl(cleanUrl)) {
                                out.add(
                                    RawScannedPost(
                                        title = cleanTitle,
                                        description = cleanDesc.ifBlank { "RSS item from ${UrlValidator.extractDomain(feedUrl)}" },
                                        sourceUrl = cleanUrl,
                                        websiteUrl = cleanUrl
                                    )
                                )
                            }
                            insideItem = false
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        }
        return out
    }

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()

    companion object {
        private const val MAX_FEED_BYTES = 512 * 1024
    }
}
