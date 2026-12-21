package com.airdropfarmer.app.scanner.api

import com.squareup.moshi.Json
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

// --- GitHub Public REST API ---
data class GitHubSearchResponse(
    @Json(name = "total_count") val totalCount: Int = 0,
    val items: List<GitHubRepoItem> = emptyList()
)

data class GitHubRepoItem(
    val id: Long = 0,
    val name: String = "",
    @Json(name = "full_name") val fullName: String = "",
    val description: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    val homepage: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    val topics: List<String> = emptyList()
)

interface GitHubScannerApi {
    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("sort") sort: String = "updated",
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 15,
        @Header("Authorization") authHeader: String? = null,
        @Header("Accept") accept: String = "application/vnd.github+json"
    ): Response<GitHubSearchResponse>

    companion object {
        const val BASE_URL = "https://api.github.com/"
    }
}

// --- Reddit Public JSON Feed ---
data class RedditListingResponse(
    val data: RedditListingData? = null
)

data class RedditListingData(
    val children: List<RedditPostWrapper> = emptyList()
)

data class RedditPostWrapper(
    val data: RedditPostData? = null
)

data class RedditPostData(
    val title: String = "",
    val selftext: String = "",
    val url: String = "",
    val permalink: String = "",
    val author: String = "",
    @Json(name = "created_utc") val createdUtc: Double = 0.0
)

interface RedditScannerApi {
    @GET("r/{subreddit}/new.json")
    suspend fun fetchSubredditNew(
        @Path("subreddit") subreddit: String,
        @Query("limit") limit: Int = 15,
        @Header("User-Agent") userAgent: String = "AIAirdropFarmer/2.0 (Android)"
    ): Response<RedditListingResponse>

    companion object {
        const val BASE_URL = "https://www.reddit.com/"
    }
}

// --- Telegram Official Bot API ---
data class TelegramUpdatesResponse(
    val ok: Boolean = false,
    val result: List<TelegramUpdate> = emptyList()
)

data class TelegramUpdate(
    @Json(name = "update_id") val updateId: Long = 0,
    @Json(name = "channel_post") val channelPost: TelegramMessage? = null
)

data class TelegramMessage(
    @Json(name = "message_id") val messageId: Long = 0,
    val text: String? = null,
    val caption: String? = null,
    val date: Long = 0,
    val chat: TelegramChat? = null
)

data class TelegramChat(
    val username: String? = null,
    val title: String? = null
)

interface TelegramBotApi {
    @GET("bot{token}/getUpdates")
    suspend fun getUpdates(
        @Path("token") botToken: String,
        @Query("limit") limit: Int = 25
    ): Response<TelegramUpdatesResponse>

    companion object {
        const val BASE_URL = "https://api.telegram.org/"
    }
}

// --- Official X (Twitter) API v2 ---
data class XSearchResponse(
    val data: List<XTweetItem>? = null
)

data class XTweetItem(
    val id: String = "",
    val text: String = "",
    @Json(name = "author_id") val authorId: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

interface XOfficialApi {
    @GET("2/tweets/search/recent")
    suspend fun searchRecentTweets(
        @Header("Authorization") bearerAuth: String,
        @Query("query") query: String,
        @Query("max_results") maxResults: Int = 15,
        @Query("tweet.fields") tweetFields: String = "created_at,author_id"
    ): Response<XSearchResponse>

    companion object {
        const val BASE_URL = "https://api.twitter.com/"
    }
}

// --- Official Discord Bot REST API ---
data class DiscordMessageItem(
    val id: String = "",
    val content: String = "",
    val timestamp: String? = null,
    val author: DiscordAuthor? = null
)

data class DiscordAuthor(
    val username: String = ""
)

interface DiscordBotApi {
    @GET("api/v10/channels/{channelId}/messages")
    suspend fun getChannelMessages(
        @Header("Authorization") botAuth: String,
        @Path("channelId") channelId: String,
        @Query("limit") limit: Int = 15
    ): Response<List<DiscordMessageItem>>

    companion object {
        const val BASE_URL = "https://discord.com/"
    }
}

// --- Official Zealy Community API ---
data class ZealyQuestItem(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    val status: String? = null
)

interface ZealyOfficialApi {
    @GET("public/communities/{subdomain}/quests")
    suspend fun getCommunityQuests(
        @Header("x-api-key") apiKey: String,
        @Path("subdomain") subdomain: String
    ): Response<List<ZealyQuestItem>>

    companion object {
        const val BASE_URL = "https://api-v2.zealy.io/"
    }
}
