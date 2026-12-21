package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.scanner.adapter.AdapterHttpHelper
import com.airdropfarmer.app.scanner.adapter.DiscordSourceAdapter
import com.airdropfarmer.app.scanner.adapter.GitHubSourceAdapter
import com.airdropfarmer.app.scanner.adapter.RedditSourceAdapter
import com.airdropfarmer.app.scanner.adapter.TelegramSourceAdapter
import com.airdropfarmer.app.scanner.adapter.XSourceAdapter
import com.airdropfarmer.app.scanner.adapter.ZealySourceAdapter
import com.airdropfarmer.app.scanner.api.DiscordBotApi
import com.airdropfarmer.app.scanner.api.GitHubScannerApi
import com.airdropfarmer.app.scanner.api.GitHubSearchResponse
import com.airdropfarmer.app.scanner.api.RedditListingResponse
import com.airdropfarmer.app.scanner.api.RedditScannerApi
import com.airdropfarmer.app.scanner.api.TelegramBotApi
import com.airdropfarmer.app.scanner.api.TelegramUpdatesResponse
import com.airdropfarmer.app.scanner.api.XOfficialApi
import com.airdropfarmer.app.scanner.api.XSearchResponse
import com.airdropfarmer.app.scanner.api.ZealyOfficialApi
import kotlinx.coroutines.test.runTest
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScannerAdaptersTest {

    private fun emptyStore(): SecureCredentialStore {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        return SecureCredentialStore(ctx)
    }

    @Test
    fun `unconfigured token-based adapters return NOT_CONFIGURED without mock data`() = runTest {
        val store = emptyStore()

        val tg = TelegramSourceAdapter(
            api = object : TelegramBotApi {
                override suspend fun getUpdates(botToken: String, limit: Int): Response<TelegramUpdatesResponse> =
                    error("Should not call network when unconfigured")
            },
            credentialStore = store
        )
        val tgRes = tg.fetchLatestPosts(ScannerSourceConfig(SourcePlatform.TELEGRAM, isEnabled = true), emptyList())
        assertEquals(SourceConnectionStatus.NOT_CONFIGURED, tgRes.status)
        assertTrue(tgRes.posts.isEmpty())

        val x = XSourceAdapter(
            api = object : XOfficialApi {
                override suspend fun searchRecentTweets(bearerAuth: String, query: String, maxResults: Int, tweetFields: String): Response<XSearchResponse> =
                    error("Should not call network when unconfigured")
            },
            credentialStore = store
        )
        val xRes = x.fetchLatestPosts(ScannerSourceConfig(SourcePlatform.X_TWITTER, isEnabled = true), emptyList())
        assertEquals(SourceConnectionStatus.NOT_CONFIGURED, xRes.status)
        assertTrue(xRes.posts.isEmpty())

        val discord = DiscordSourceAdapter(
            api = object : DiscordBotApi {
                override suspend fun getChannelMessages(botAuth: String, channelId: String, limit: Int) =
                    error("Should not call network when unconfigured")
            },
            credentialStore = store
        )
        val dRes = discord.fetchLatestPosts(ScannerSourceConfig(SourcePlatform.DISCORD, isEnabled = true), emptyList())
        assertEquals(SourceConnectionStatus.NOT_CONFIGURED, dRes.status)
        assertTrue(dRes.posts.isEmpty())

        val zealy = ZealySourceAdapter(
            api = object : ZealyOfficialApi {
                override suspend fun getCommunityQuests(apiKey: String, subdomain: String) =
                    error("Should not call network when unconfigured")
            },
            credentialStore = store
        )
        val zRes = zealy.fetchLatestPosts(ScannerSourceConfig(SourcePlatform.ZEALY, isEnabled = true), emptyList())
        assertEquals(SourceConnectionStatus.NOT_CONFIGURED, zRes.status)
        assertTrue(zRes.posts.isEmpty())
    }

    @Test
    fun `github adapter handles rate limit 403 with remaining 0`() = runTest {
        val resetEpoch = (System.currentTimeMillis() / 1000L) + 600L
        val fakeApi = object : GitHubScannerApi {
            override suspend fun searchRepositories(
                query: String, sort: String, order: String, perPage: Int, authHeader: String?, accept: String
            ): Response<GitHubSearchResponse> {
                val raw = okhttp3.Response.Builder()
                    .request(okhttp3.Request.Builder().url("https://api.github.com/search/repositories").build())
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(403)
                    .message("Forbidden")
                    .headers(Headers.headersOf("X-RateLimit-Remaining", "0", "X-RateLimit-Reset", resetEpoch.toString()))
                    .build()
                return Response.error("{}".toResponseBody("application/json".toMediaType()), raw)
            }
        }
        val adapter = GitHubSourceAdapter(fakeApi, emptyStore())
        val result = adapter.fetchLatestPosts(ScannerSourceConfig(SourcePlatform.GITHUB, isEnabled = true), listOf("airdrop"))
        assertEquals(SourceConnectionStatus.RATE_LIMITED, result.status)
        assertNotNull(result.rateLimitResetMillis)
        assertTrue(result.posts.isEmpty())
    }

    @Test
    fun `reddit adapter handles network exception and HTTP 429 cleanly`() = runTest {
        val failingApi = object : RedditScannerApi {
            override suspend fun fetchSubredditNew(subreddit: String, limit: Int, userAgent: String): Response<RedditListingResponse> {
                throw IOException("Network unreachable")
            }
        }
        val failingAdapter = RedditSourceAdapter(failingApi)
        val errRes = failingAdapter.fetchLatestPosts(ScannerSourceConfig(SourcePlatform.REDDIT, isEnabled = true), emptyList())
        assertEquals(SourceConnectionStatus.ERROR, errRes.status)
        assertTrue(errRes.errorMessage?.contains("Network unreachable") == true)

        val limitedApi = object : RedditScannerApi {
            override suspend fun fetchSubredditNew(subreddit: String, limit: Int, userAgent: String): Response<RedditListingResponse> =
                Response.error(429, "{}".toResponseBody("application/json".toMediaType()))
        }
        val limitedAdapter = RedditSourceAdapter(limitedApi)
        val limitRes = limitedAdapter.fetchLatestPosts(ScannerSourceConfig(SourcePlatform.REDDIT, isEnabled = true), emptyList())
        assertEquals(SourceConnectionStatus.RATE_LIMITED, limitRes.status)
    }

    @Test
    fun `rate limit header parser computes future reset timestamp`() {
        val fromRetryAfter = AdapterHttpHelper.parseRateLimitResetMillis("120", null)!!
        assertTrue(fromRetryAfter > System.currentTimeMillis() + 100_000L)

        val futureEpochSec = (System.currentTimeMillis() / 1000L) + 300L
        val fromReset = AdapterHttpHelper.parseRateLimitResetMillis(null, futureEpochSec.toString())!!
        assertEquals(futureEpochSec * 1000L, fromReset)
    }
}
