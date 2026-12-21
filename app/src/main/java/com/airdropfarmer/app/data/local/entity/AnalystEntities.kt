package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.ConfidenceLevel
import com.airdropfarmer.app.data.local.EvidenceFreshness
import com.airdropfarmer.app.data.local.ProviderStatus
import com.airdropfarmer.app.data.local.RecommendationLevel
import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.ScoringFactorType
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "project_analyses",
    indices = [Index("subjectKey"), Index("analyzedAtMillis")]
)
data class ProjectAnalysis(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectKey: String,
    val projectId: Long? = null,
    val discoveryId: Long? = null,
    val projectName: String,
    val websiteUrl: String = "",
    val sourceUrl: String = "",
    val blockchain: String = "Unknown",
    val overallScore: Int? = null, // null when insufficient evidence
    val maxScoredWeight: Int = 0,
    val riskClassification: RiskClassification = RiskClassification.UNKNOWN,
    val recommendationLevel: RecommendationLevel = RecommendationLevel.INSUFFICIENT_DATA,
    val confidenceLevel: ConfidenceLevel = ConfidenceLevel.UNKNOWN,
    val dataFreshness: EvidenceFreshness = EvidenceFreshness.UNKNOWN,
    val providerUsed: AIProviderType = AIProviderType.LOCAL_RULES,
    val summary: String = "",
    val missingInfoCsv: String = "",
    val estimatedCostUsd: Double? = null,
    val deadlineMillis: Long? = null,
    val taskDifficulty: String = "Unknown",
    val analyzedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "project_evidence",
    foreignKeys = [
        ForeignKey(
            entity = ProjectAnalysis::class,
            parentColumns = ["id"],
            childColumns = ["analysisId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("analysisId")]
)
data class ProjectEvidence(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val analysisId: Long,
    val category: String,
    val claim: String,
    val sourceUrl: String = "",
    val isVerifiedFact: Boolean = false,
    val freshness: EvidenceFreshness = EvidenceFreshness.UNKNOWN,
    val collectedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "risk_findings",
    foreignKeys = [
        ForeignKey(
            entity = ProjectAnalysis::class,
            parentColumns = ["id"],
            childColumns = ["analysisId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("analysisId")]
)
data class RiskFinding(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val analysisId: Long,
    val ruleCode: String,
    val title: String,
    val severity: RiskClassification,
    val reason: String,
    val evidence: String,
    val sourceUrl: String = ""
)

@Serializable
@Entity(
    tableName = "project_scores",
    foreignKeys = [
        ForeignKey(
            entity = ProjectAnalysis::class,
            parentColumns = ["id"],
            childColumns = ["analysisId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("analysisId")]
)
data class ProjectScore(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val analysisId: Long,
    val factorType: ScoringFactorType,
    val score: Int? = null, // null when evidence is insufficient (UNKNOWN)
    val weight: Int,
    val confidence: ConfidenceLevel,
    val evidenceSummary: String,
    val explanation: String
)

@Serializable
@Entity(
    tableName = "analyst_recommendations",
    foreignKeys = [
        ForeignKey(
            entity = ProjectAnalysis::class,
            parentColumns = ["id"],
            childColumns = ["analysisId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("analysisId")]
)
data class AnalystRecommendation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val analysisId: Long,
    val level: RecommendationLevel,
    val rationale: String,
    val suggestedNextStep: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Stores non-secret AI provider configuration and quota telemetry.
 * Secret API keys are NEVER stored here; they live exclusively in SecureCredentialStore (Android Keystore).
 */
@Serializable
@Entity(tableName = "ai_provider_configs")
data class AIProviderConfiguration(
    @PrimaryKey val providerType: AIProviderType,
    val isEnabled: Boolean = false,
    val isPreferred: Boolean = false,
    val modelName: String = "",
    val status: ProviderStatus = ProviderStatus.NOT_CONFIGURED,
    val quotaResetMillis: Long? = null,
    val requestsToday: Int = 0,
    val lastUsedMillis: Long? = null,
    val lastError: String? = null
)
