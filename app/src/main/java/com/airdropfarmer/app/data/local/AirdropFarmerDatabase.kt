package com.airdropfarmer.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
import com.airdropfarmer.app.data.local.entity.AIProviderConfiguration
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.AirdropReward
import com.airdropfarmer.app.data.local.entity.AnalystRecommendation
import com.airdropfarmer.app.data.local.entity.CheckInHistory
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.data.local.entity.FarmingExpense
import com.airdropfarmer.app.data.local.entity.FarmingTask
import com.airdropfarmer.app.data.local.entity.ProjectAnalysis
import com.airdropfarmer.app.data.local.entity.ProjectEvidence
import com.airdropfarmer.app.data.local.entity.ProjectScore
import com.airdropfarmer.app.data.local.entity.RiskFinding
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.local.entity.WalletMetadata

@Database(
    entities = [
        AirdropProject::class,
        FarmingTask::class,
        CheckInSchedule::class,
        CheckInHistory::class,
        AirdropReward::class,
        FarmingExpense::class,
        WalletMetadata::class,
        ScannerSourceConfig::class,
        ScannedDiscovery::class,
        ProjectAnalysis::class,
        ProjectEvidence::class,
        RiskFinding::class,
        ProjectScore::class,
        AnalystRecommendation::class,
        AIProviderConfiguration::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AirdropFarmerDatabase : RoomDatabase() {
    abstract fun airdropProjectDao(): AirdropProjectDao
    abstract fun farmingTaskDao(): FarmingTaskDao
    abstract fun checkInScheduleDao(): CheckInScheduleDao
    abstract fun checkInHistoryDao(): CheckInHistoryDao
    abstract fun airdropRewardDao(): AirdropRewardDao
    abstract fun farmingExpenseDao(): FarmingExpenseDao
    abstract fun walletMetadataDao(): WalletMetadataDao
    abstract fun scannerSourceDao(): ScannerSourceDao
    abstract fun scannedDiscoveryDao(): ScannedDiscoveryDao
    abstract fun projectAnalysisDao(): ProjectAnalysisDao
    abstract fun projectEvidenceDao(): ProjectEvidenceDao
    abstract fun riskFindingDao(): RiskFindingDao
    abstract fun projectScoreDao(): ProjectScoreDao
    abstract fun analystRecommendationDao(): AnalystRecommendationDao
    abstract fun aiProviderConfigDao(): AIProviderConfigDao

    companion object {
        const val DATABASE_NAME = "airdrop_farmer_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scanner_sources` (
                        `platform` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `targetsCsv` TEXT NOT NULL,
                        `connectionStatus` TEXT NOT NULL,
                        `lastScanMillis` INTEGER,
                        `lastSuccessMillis` INTEGER,
                        `lastErrorMessage` TEXT,
                        `rateLimitResetMillis` INTEGER,
                        `itemsFoundLastScan` INTEGER NOT NULL,
                        PRIMARY KEY(`platform`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scanned_discoveries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `projectName` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `websiteUrl` TEXT NOT NULL,
                        `blockchain` TEXT NOT NULL,
                        `campaignType` TEXT NOT NULL,
                        `sourcePlatform` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `socialHandle` TEXT NOT NULL,
                        `discoveryDateMillis` INTEGER NOT NULL,
                        `deadlineMillis` INTEGER,
                        `estimatedCostUsd` REAL,
                        `verificationStatus` TEXT NOT NULL,
                        `riskStatus` TEXT NOT NULL,
                        `matchedKeywordsCsv` TEXT NOT NULL,
                        `dedupeKey` TEXT NOT NULL,
                        `isNew` INTEGER NOT NULL,
                        `addedToFarmingProjectId` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_scanned_discoveries_dedupeKey` ON `scanned_discoveries` (`dedupeKey`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `project_analyses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subjectKey` TEXT NOT NULL,
                        `projectId` INTEGER,
                        `discoveryId` INTEGER,
                        `projectName` TEXT NOT NULL,
                        `websiteUrl` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `blockchain` TEXT NOT NULL,
                        `overallScore` INTEGER,
                        `maxScoredWeight` INTEGER NOT NULL,
                        `riskClassification` TEXT NOT NULL,
                        `recommendationLevel` TEXT NOT NULL,
                        `confidenceLevel` TEXT NOT NULL,
                        `dataFreshness` TEXT NOT NULL,
                        `providerUsed` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `missingInfoCsv` TEXT NOT NULL,
                        `estimatedCostUsd` REAL,
                        `deadlineMillis` INTEGER,
                        `taskDifficulty` TEXT NOT NULL,
                        `analyzedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_analyses_subjectKey` ON `project_analyses` (`subjectKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_analyses_analyzedAtMillis` ON `project_analyses` (`analyzedAtMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `project_evidence` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `analysisId` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `claim` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `isVerifiedFact` INTEGER NOT NULL,
                        `freshness` TEXT NOT NULL,
                        `collectedAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`analysisId`) REFERENCES `project_analyses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_evidence_analysisId` ON `project_evidence` (`analysisId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `risk_findings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `analysisId` INTEGER NOT NULL,
                        `ruleCode` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `evidence` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        FOREIGN KEY(`analysisId`) REFERENCES `project_analyses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_risk_findings_analysisId` ON `risk_findings` (`analysisId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `project_scores` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `analysisId` INTEGER NOT NULL,
                        `factorType` TEXT NOT NULL,
                        `score` INTEGER,
                        `weight` Int NOT NULL,
                        `confidence` TEXT NOT NULL,
                        `evidenceSummary` TEXT NOT NULL,
                        `explanation` TEXT NOT NULL,
                        FOREIGN KEY(`analysisId`) REFERENCES `project_analyses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.replace("`weight` Int NOT NULL", "`weight` INTEGER NOT NULL").trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_scores_analysisId` ON `project_scores` (`analysisId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `analyst_recommendations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `analysisId` INTEGER NOT NULL,
                        `level` TEXT NOT NULL,
                        `rationale` TEXT NOT NULL,
                        `suggestedNextStep` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`analysisId`) REFERENCES `project_analyses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_analyst_recommendations_analysisId` ON `analyst_recommendations` (`analysisId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_provider_configs` (
                        `providerType` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `isPreferred` INTEGER NOT NULL,
                        `modelName` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `quotaResetMillis` INTEGER,
                        `requestsToday` INTEGER NOT NULL,
                        `lastUsedMillis` INTEGER,
                        `lastError` TEXT,
                        PRIMARY KEY(`providerType`)
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
