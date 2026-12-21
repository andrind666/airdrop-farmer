package com.airdropfarmer.app.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.airdropfarmer.app.data.local.AirdropFarmerDatabase
import com.airdropfarmer.app.data.local.dao.AIProviderConfigDao
import com.airdropfarmer.app.data.local.dao.AirdropProjectDao
import com.airdropfarmer.app.data.local.dao.AirdropRewardDao
import com.airdropfarmer.app.data.local.dao.AnalystRecommendationDao
import com.airdropfarmer.app.data.local.dao.CheckInHistoryDao
import com.airdropfarmer.app.data.local.dao.CheckInScheduleDao
import com.airdropfarmer.app.data.local.dao.FarmingExpenseDao
import com.airdropfarmer.app.data.local.dao.FarmingTaskDao
import com.airdropfarmer.app.data.local.dao.ProjectAnalysisDao
import com.airdropfarmer.app.data.local.dao.ProjectEvidenceDao
import com.airdropfarmer.app.data.local.dao.ProjectScoreDao
import com.airdropfarmer.app.data.local.dao.RiskFindingDao
import com.airdropfarmer.app.data.local.dao.ScannedDiscoveryDao
import com.airdropfarmer.app.data.local.dao.ScannerSourceDao
import com.airdropfarmer.app.data.local.dao.WalletMetadataDao
import com.airdropfarmer.app.data.remote.PublicCryptoApi
import com.airdropfarmer.app.scanner.api.DiscordBotApi
import com.airdropfarmer.app.scanner.api.GitHubScannerApi
import com.airdropfarmer.app.scanner.api.RedditScannerApi
import com.airdropfarmer.app.scanner.api.TelegramBotApi
import com.airdropfarmer.app.scanner.api.XOfficialApi
import com.airdropfarmer.app.scanner.api.ZealyOfficialApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AirdropFarmerDatabase =
        Room.databaseBuilder(
            context,
            AirdropFarmerDatabase::class.java,
            AirdropFarmerDatabase.DATABASE_NAME
        )
            .addMigrations(
                AirdropFarmerDatabase.MIGRATION_1_2,
                AirdropFarmerDatabase.MIGRATION_2_3
            )
            .build()

    @Provides fun provideProjectDao(db: AirdropFarmerDatabase): AirdropProjectDao = db.airdropProjectDao()
    @Provides fun provideTaskDao(db: AirdropFarmerDatabase): FarmingTaskDao = db.farmingTaskDao()
    @Provides fun provideScheduleDao(db: AirdropFarmerDatabase): CheckInScheduleDao = db.checkInScheduleDao()
    @Provides fun provideHistoryDao(db: AirdropFarmerDatabase): CheckInHistoryDao = db.checkInHistoryDao()
    @Provides fun provideRewardDao(db: AirdropFarmerDatabase): AirdropRewardDao = db.airdropRewardDao()
    @Provides fun provideExpenseDao(db: AirdropFarmerDatabase): FarmingExpenseDao = db.farmingExpenseDao()
    @Provides fun provideWalletDao(db: AirdropFarmerDatabase): WalletMetadataDao = db.walletMetadataDao()
    @Provides fun provideScannerSourceDao(db: AirdropFarmerDatabase): ScannerSourceDao = db.scannerSourceDao()
    @Provides fun provideScannedDiscoveryDao(db: AirdropFarmerDatabase): ScannedDiscoveryDao = db.scannedDiscoveryDao()
    @Provides fun provideProjectAnalysisDao(db: AirdropFarmerDatabase): ProjectAnalysisDao = db.projectAnalysisDao()
    @Provides fun provideProjectEvidenceDao(db: AirdropFarmerDatabase): ProjectEvidenceDao = db.projectEvidenceDao()
    @Provides fun provideRiskFindingDao(db: AirdropFarmerDatabase): RiskFindingDao = db.riskFindingDao()
    @Provides fun provideProjectScoreDao(db: AirdropFarmerDatabase): ProjectScoreDao = db.projectScoreDao()
    @Provides fun provideAnalystRecommendationDao(db: AirdropFarmerDatabase): AnalystRecommendationDao = db.analystRecommendationDao()
    @Provides fun provideAIProviderConfigDao(db: AirdropFarmerDatabase): AIProviderConfigDao = db.aiProviderConfigDao()

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        // Use NONE/BASIC without headers so bearer/bot tokens are NEVER logged
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE
        })
        .build()

    private fun buildRetrofit(baseUrl: String, client: OkHttpClient, moshi: Moshi): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit =
        buildRetrofit(PublicCryptoApi.BASE_URL, okHttpClient, moshi)

    @Provides @Singleton
    fun providePublicCryptoApi(retrofit: Retrofit): PublicCryptoApi =
        retrofit.create(PublicCryptoApi::class.java)

    @Provides @Singleton
    fun provideGitHubScannerApi(client: OkHttpClient, moshi: Moshi): GitHubScannerApi =
        buildRetrofit(GitHubScannerApi.BASE_URL, client, moshi).create(GitHubScannerApi::class.java)

    @Provides @Singleton
    fun provideRedditScannerApi(client: OkHttpClient, moshi: Moshi): RedditScannerApi =
        buildRetrofit(RedditScannerApi.BASE_URL, client, moshi).create(RedditScannerApi::class.java)

    @Provides @Singleton
    fun provideTelegramBotApi(client: OkHttpClient, moshi: Moshi): TelegramBotApi =
        buildRetrofit(TelegramBotApi.BASE_URL, client, moshi).create(TelegramBotApi::class.java)

    @Provides @Singleton
    fun provideXOfficialApi(client: OkHttpClient, moshi: Moshi): XOfficialApi =
        buildRetrofit(XOfficialApi.BASE_URL, client, moshi).create(XOfficialApi::class.java)

    @Provides @Singleton
    fun provideDiscordBotApi(client: OkHttpClient, moshi: Moshi): DiscordBotApi =
        buildRetrofit(DiscordBotApi.BASE_URL, client, moshi).create(DiscordBotApi::class.java)

    @Provides @Singleton
    fun provideZealyOfficialApi(client: OkHttpClient, moshi: Moshi): ZealyOfficialApi =
        buildRetrofit(ZealyOfficialApi.BASE_URL, client, moshi).create(ZealyOfficialApi::class.java)
}
