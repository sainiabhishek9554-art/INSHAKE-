package com.example.data.api

import com.example.data.model.NewsArticle
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

// ==================== SAURAV TECH NEWS API MODELS ====================
data class SauravNewsResponse(
    val status: String? = null,
    val totalResults: Int? = null,
    val articles: List<SauravArticle>? = null
)

data class SauravArticle(
    val author: String? = null,
    val title: String? = null,
    val description: String? = null,
    val url: String? = null,
    val urlToImage: String? = null,
    val publishedAt: String? = null,
    val content: String? = null,
    val source: SauravSource? = null
)

data class SauravSource(
    val id: String? = null,
    val name: String? = null
)

// ==================== RSS2JSON NEWS API MODELS ====================
data class Rss2JsonResponse(
    val status: String? = null,
    val items: List<RssItem>? = null
)

data class RssItem(
    val title: String? = null,
    val pubDate: String? = null,
    val link: String? = null,
    val author: String? = null,
    val description: String? = null,
    val content: String? = null
)

// ==================== RETROFIT SERVICE INTERFACES ====================
interface SauravNewsApiService {
    @GET("top-headlines/category/{category}/{countryCode}.json")
    suspend fun getTopHeadlines(
        @Path("category") category: String = "general",
        @Path("countryCode") countryCode: String
    ): SauravNewsResponse
}

interface Rss2JsonApiService {
    @GET("v1/api.json")
    suspend fun getFeed(
        @Query("rss_url") rssUrl: String
    ): Rss2JsonResponse
}

// ==================== NEWS NETWORK CLIENT & REPOSITORY ====================
object NewsApiClient {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    val sauravService: SauravNewsApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://saurav.tech/NewsAPI/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SauravNewsApiService::class.java)
    }

    val rssService: Rss2JsonApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.rss2json.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(Rss2JsonApiService::class.java)
    }

    private val countryCodeMap = mapOf(
        "india" to "in",
        "united states" to "us",
        "usa" to "us",
        "us" to "us",
        "united kingdom" to "gb",
        "uk" to "gb",
        "great britain" to "gb",
        "germany" to "de",
        "japan" to "jp",
        "canada" to "ca",
        "australia" to "au",
        "france" to "fr",
        "china" to "cn",
        "russia" to "ru",
        "saudi arabia" to "sa",
        "singapore" to "sg",
        "south korea" to "kr",
        "brazil" to "br",
        "italy" to "it",
        "spain" to "es",
        "netherlands" to "nl",
        "switzerland" to "ch",
        "sweden" to "se",
        "norway" to "no",
        "south africa" to "za",
        "egypt" to "eg",
        "nigeria" to "ng",
        "turkey" to "tr",
        "united arab emirates" to "ae",
        "uae" to "ae"
    )

    suspend fun fetchRealTimeNews(country: String): List<NewsArticle> {
        return fetchLiveGlobalNews(country = country, category = "Top news", searchQuery = "")
    }

    suspend fun fetchLiveGlobalNews(
        country: String = "Global",
        category: String = "Top news",
        searchQuery: String = ""
    ): List<NewsArticle> {
        val trimmedQuery = searchQuery.trim()
        val normalizedCountry = country.trim()
        val catLower = category.lowercase().trim()

        // 1. Build Google News RSS URL
        val googleNewsRssUrl = when {
            trimmedQuery.isNotBlank() -> {
                val encoded = URLEncoder.encode(trimmedQuery, "UTF-8")
                "https://news.google.com/rss/search?q=$encoded&hl=en-US&gl=US&ceid=US:en"
            }
            catLower == "global" || catLower == "world" -> {
                "https://news.google.com/rss/headlines/section/topic/WORLD?hl=en-US&gl=US&ceid=US:en"
            }
            catLower == "india" -> {
                "https://news.google.com/rss/search?q=India+breaking+news&hl=en-IN&gl=IN&ceid=IN:en"
            }
            catLower == "sports" -> {
                "https://news.google.com/rss/headlines/section/topic/SPORTS?hl=en-US&gl=US&ceid=US:en"
            }
            catLower == "adventure" -> {
                "https://news.google.com/rss/search?q=adventure+travel+expedition+mountain+outdoor&hl=en-US&gl=US&ceid=US:en"
            }
            catLower == "technology" || catLower == "tech" -> {
                "https://news.google.com/rss/headlines/section/topic/TECHNOLOGY?hl=en-US&gl=US&ceid=US:en"
            }
            catLower == "business" || catLower == "business science" -> {
                "https://news.google.com/rss/headlines/section/topic/BUSINESS?hl=en-US&gl=US&ceid=US:en"
            }
            catLower == "science" -> {
                "https://news.google.com/rss/headlines/section/topic/SCIENCE?hl=en-US&gl=US&ceid=US:en"
            }
            catLower == "health" -> {
                "https://news.google.com/rss/headlines/section/topic/HEALTH?hl=en-US&gl=US&ceid=US:en"
            }
            catLower == "entertainment" -> {
                "https://news.google.com/rss/headlines/section/topic/ENTERTAINMENT?hl=en-US&gl=US&ceid=US:en"
            }
            catLower.contains("space") || catLower.contains("defense") -> {
                "https://news.google.com/rss/search?q=space+exploration+defense+cyber&hl=en-US&gl=US&ceid=US:en"
            }
            else -> {
                // Top news / default country headlines
                if (normalizedCountry.equals("India", ignoreCase = true)) {
                    "https://news.google.com/rss?hl=en-IN&gl=IN&ceid=IN:en"
                } else if (!normalizedCountry.equals("Global", ignoreCase = true)) {
                    val encoded = URLEncoder.encode("$normalizedCountry news breaking", "UTF-8")
                    "https://news.google.com/rss/search?q=$encoded&hl=en-US&gl=US&ceid=US:en"
                } else {
                    "https://news.google.com/rss?hl=en-US&gl=US&ceid=US:en"
                }
            }
        }

        // Method A: Direct OkHttp XML parse of Google News RSS Feed (Fastest & direct live)
        try {
            val req = Request.Builder()
                .url(googleNewsRssUrl)
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .build()

            val resp = okHttpClient.newCall(req).execute()
            if (resp.isSuccessful) {
                val xmlStr = resp.body?.string() ?: ""
                if (xmlStr.contains("<item>")) {
                    val articles = parseGoogleNewsRssXml(xmlStr, category, country)
                    if (articles.isNotEmpty()) {
                        return articles.take(20)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Method B: Fallback to RSS2JSON Service
        try {
            val rssResponse = rssService.getFeed(googleNewsRssUrl)
            val items = rssResponse.items?.filter { !it.title.isNullOrBlank() }
            if (!items.isNullOrEmpty()) {
                return items.take(20).map { item ->
                    val rawTitle = cleanHtml(item.title ?: "World News Headline")
                    val parts = rawTitle.split(" - ")
                    val title = if (parts.size > 1) parts.dropLast(1).joinToString(" - ") else rawTitle
                    val sourceName = if (parts.size > 1) parts.last() else "Google News Network"
                    val summary = cleanHtml(item.description ?: item.content ?: title)
                    val formattedTime = parseTimeAgo(item.pubDate)

                    NewsArticle(
                        title = title,
                        source = sourceName,
                        category = category,
                        country = country,
                        timeAgo = formattedTime,
                        summary = if (summary.length > 220) summary.take(220) + "..." else summary,
                        url = item.link ?: "https://news.google.com",
                        fullContent = if (summary.isNotBlank()) summary else title,
                        author = item.author?.takeIf { it.isNotBlank() } ?: sourceName,
                        publishedDate = "Live • $formattedTime"
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Method C: Fallback to Saurav Tech API for general categories
        try {
            val countryCode = countryCodeMap[normalizedCountry.lowercase()] ?: "in"
            val response = sauravService.getTopHeadlines(countryCode = countryCode)
            val articles = response.articles?.filter { !it.title.isNullOrBlank() }
            if (!articles.isNullOrEmpty()) {
                return articles.take(15).map { article ->
                    val cleanTitle = cleanHtml(article.title ?: "Breaking Headline")
                    val sourceName = article.source?.name.takeIf { !it.isNullOrBlank() }
                        ?: extractDomain(article.url) ?: "Live News Network"
                    val summary = cleanHtml(article.description ?: article.content ?: cleanTitle)
                    val formattedTime = parseTimeAgo(article.publishedAt)

                    NewsArticle(
                        title = cleanTitle,
                        source = sourceName,
                        category = category,
                        country = country,
                        timeAgo = formattedTime,
                        summary = if (summary.length > 220) summary.take(220) + "..." else summary,
                        url = article.url ?: "https://news.google.com",
                        fullContent = cleanHtml(article.content ?: summary),
                        author = article.author?.takeIf { it.isNotBlank() } ?: sourceName,
                        publishedDate = "Live • $formattedTime"
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return emptyList()
    }

    private fun parseGoogleNewsRssXml(xmlString: String, category: String, country: String): List<NewsArticle> {
        val articles = mutableListOf<NewsArticle>()
        try {
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xmlString))

            var eventType = parser.eventType
            var insideItem = false
            var currentTitle = ""
            var currentLink = ""
            var currentPubDate = ""
            var currentSource = ""
            var currentDescription = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val tagName = parser.name
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (tagName.equals("item", ignoreCase = true)) {
                            insideItem = true
                            currentTitle = ""
                            currentLink = ""
                            currentPubDate = ""
                            currentSource = ""
                            currentDescription = ""
                        } else if (insideItem) {
                            when (tagName.lowercase()) {
                                "title" -> currentTitle = parser.nextText()
                                "link" -> currentLink = parser.nextText()
                                "pubdate" -> currentPubDate = parser.nextText()
                                "source" -> currentSource = parser.nextText()
                                "description" -> currentDescription = parser.nextText()
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (tagName.equals("item", ignoreCase = true) && insideItem) {
                            insideItem = false
                            if (currentTitle.isNotBlank()) {
                                val rawTitle = cleanHtml(currentTitle)
                                val parts = rawTitle.split(" - ")
                                val cleanTitle = if (parts.size > 1) parts.dropLast(1).joinToString(" - ") else rawTitle
                                val sourceName = if (currentSource.isNotBlank()) currentSource else if (parts.size > 1) parts.last() else "Google News Network"
                                val cleanDesc = cleanHtml(currentDescription)
                                val summaryText = if (cleanDesc.isNotBlank() && cleanDesc != rawTitle) cleanDesc else cleanTitle
                                val timeAgoFormatted = parseTimeAgo(currentPubDate)

                                articles.add(
                                    NewsArticle(
                                        title = cleanTitle,
                                        source = sourceName,
                                        category = category,
                                        country = country,
                                        timeAgo = timeAgoFormatted,
                                        summary = if (summaryText.length > 220) summaryText.take(220) + "..." else summaryText,
                                        url = currentLink.ifBlank { "https://news.google.com" },
                                        fullContent = if (cleanDesc.length > 40) cleanDesc else "$cleanTitle — Live briefing reported by $sourceName.",
                                        author = sourceName,
                                        publishedDate = "Live • $timeAgoFormatted"
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return articles
    }

    private fun cleanHtml(html: String): String {
        return html.replace(Regex("<.*?>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
    }

    private fun extractDomain(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            val host = java.net.URI(url).host
            host?.removePrefix("www.")?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        } catch (e: Exception) {
            null
        }
    }

    private fun parseTimeAgo(dateStr: String?): String {
        if (dateStr.isNullOrBlank()) return "Just now"
        return try {
            val formats = listOf(
                SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US),
                SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US),
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") },
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            )

            var parsedDate: Date? = null
            for (fmt in formats) {
                try {
                    parsedDate = fmt.parse(dateStr)
                    if (parsedDate != null) break
                } catch (ignored: Exception) {}
            }

            if (parsedDate != null) {
                val diffMs = System.currentTimeMillis() - parsedDate.time
                val minutes = diffMs / (1000 * 60)
                val hours = minutes / 60
                val days = hours / 24

                when {
                    minutes < 1 -> "Just now"
                    minutes < 60 -> "${minutes}m ago"
                    hours < 24 -> "${hours}h ago"
                    else -> "${days}d ago"
                }
            } else {
                "Today"
            }
        } catch (e: Exception) {
            "Today"
        }
    }
}

