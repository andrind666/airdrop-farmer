package com.airdropfarmer.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Free, public, unauthenticated CoinGecko price endpoint for optional reference prices.
 * No API key or paid service required. App remains 100% functional offline.
 */
interface PublicCryptoApi {
    @GET("api/v3/simple/price")
    suspend fun getSimplePrices(
        @Query("ids") ids: String = "ethereum,bitcoin,solana",
        @Query("vs_currencies") vsCurrencies: String = "usd"
    ): Map<String, Map<String, Double>>

    companion object {
        const val BASE_URL = "https://api.coingecko.com/"
    }
}
