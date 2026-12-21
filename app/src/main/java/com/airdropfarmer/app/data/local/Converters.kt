package com.airdropfarmer.app.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun fromCampaignStatus(value: CampaignStatus): String = value.name
    @TypeConverter fun toCampaignStatus(value: String): CampaignStatus =
        runCatching { CampaignStatus.valueOf(value) }.getOrDefault(CampaignStatus.DISCOVERED)

    @TypeConverter fun fromRiskStatus(value: RiskStatus): String = value.name
    @TypeConverter fun toRiskStatus(value: String): RiskStatus =
        runCatching { RiskStatus.valueOf(value) }.getOrDefault(RiskStatus.UNVERIFIED)

    @TypeConverter fun fromTaskMethod(value: TaskMethod): String = value.name
    @TypeConverter fun toTaskMethod(value: String): TaskMethod =
        runCatching { TaskMethod.valueOf(value) }.getOrDefault(TaskMethod.MANUAL)

    @TypeConverter fun fromTaskStatus(value: TaskStatus): String = value.name
    @TypeConverter fun toTaskStatus(value: String): TaskStatus =
        runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.PENDING)

    @TypeConverter fun fromScheduleFrequency(value: ScheduleFrequency): String = value.name
    @TypeConverter fun toScheduleFrequency(value: String): ScheduleFrequency =
        runCatching { ScheduleFrequency.valueOf(value) }.getOrDefault(ScheduleFrequency.DAILY)

    @TypeConverter fun fromEligibilityStatus(value: EligibilityStatus): String = value.name
    @TypeConverter fun toEligibilityStatus(value: String): EligibilityStatus =
        runCatching { EligibilityStatus.valueOf(value) }.getOrDefault(EligibilityStatus.UNKNOWN)

    @TypeConverter fun fromClaimStatus(value: ClaimStatus): String = value.name
    @TypeConverter fun toClaimStatus(value: String): ClaimStatus =
        runCatching { ClaimStatus.valueOf(value) }.getOrDefault(ClaimStatus.UNCLAIMED)

    @TypeConverter fun fromExpenseCategory(value: ExpenseCategory): String = value.name
    @TypeConverter fun toExpenseCategory(value: String): ExpenseCategory =
        runCatching { ExpenseCategory.valueOf(value) }.getOrDefault(ExpenseCategory.OTHER)

    @TypeConverter fun fromWalletType(value: WalletType): String = value.name
    @TypeConverter fun toWalletType(value: String): WalletType =
        runCatching { WalletType.valueOf(value) }.getOrDefault(WalletType.WATCH_ONLY)

    @TypeConverter fun fromSourcePlatform(value: SourcePlatform): String = value.name
    @TypeConverter fun toSourcePlatform(value: String): SourcePlatform =
        runCatching { SourcePlatform.valueOf(value) }.getOrDefault(SourcePlatform.WEBSITE)

    @TypeConverter fun fromSourceConnectionStatus(value: SourceConnectionStatus): String = value.name
    @TypeConverter fun toSourceConnectionStatus(value: String): SourceConnectionStatus =
        runCatching { SourceConnectionStatus.valueOf(value) }.getOrDefault(SourceConnectionStatus.NOT_CONFIGURED)

    @TypeConverter fun fromCampaignType(value: CampaignType): String = value.name
    @TypeConverter fun toCampaignType(value: String): CampaignType =
        runCatching { CampaignType.valueOf(value) }.getOrDefault(CampaignType.UNCLASSIFIED)

    @TypeConverter fun fromVerificationStatus(value: VerificationStatus): String = value.name
    @TypeConverter fun toVerificationStatus(value: String): VerificationStatus =
        runCatching { VerificationStatus.valueOf(value) }.getOrDefault(VerificationStatus.UNVERIFIED)

    @TypeConverter fun fromRiskClassification(value: RiskClassification): String = value.name
    @TypeConverter fun toRiskClassification(value: String): RiskClassification =
        runCatching { RiskClassification.valueOf(value) }.getOrDefault(RiskClassification.UNKNOWN)

    @TypeConverter fun fromRecommendationLevel(value: RecommendationLevel): String = value.name
    @TypeConverter fun toRecommendationLevel(value: String): RecommendationLevel =
        runCatching { RecommendationLevel.valueOf(value) }.getOrDefault(RecommendationLevel.INSUFFICIENT_DATA)

    @TypeConverter fun fromConfidenceLevel(value: ConfidenceLevel): String = value.name
    @TypeConverter fun toConfidenceLevel(value: String): ConfidenceLevel =
        runCatching { ConfidenceLevel.valueOf(value) }.getOrDefault(ConfidenceLevel.UNKNOWN)

    @TypeConverter fun fromEvidenceFreshness(value: EvidenceFreshness): String = value.name
    @TypeConverter fun toEvidenceFreshness(value: String): EvidenceFreshness =
        runCatching { EvidenceFreshness.valueOf(value) }.getOrDefault(EvidenceFreshness.UNKNOWN)

    @TypeConverter fun fromScoringFactorType(value: ScoringFactorType): String = value.name
    @TypeConverter fun toScoringFactorType(value: String): ScoringFactorType =
        runCatching { ScoringFactorType.valueOf(value) }.getOrDefault(ScoringFactorType.PROJECT_REPUTATION)

    @TypeConverter fun fromAIProviderType(value: AIProviderType): String = value.name
    @TypeConverter fun toAIProviderType(value: String): AIProviderType =
        runCatching { AIProviderType.valueOf(value) }.getOrDefault(AIProviderType.LOCAL_RULES)

    @TypeConverter fun fromProviderStatus(value: ProviderStatus): String = value.name
    @TypeConverter fun toProviderStatus(value: String): ProviderStatus =
        runCatching { ProviderStatus.valueOf(value) }.getOrDefault(ProviderStatus.NOT_CONFIGURED)
}
