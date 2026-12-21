package com.airdropfarmer.app.scanner.engine

import com.airdropfarmer.app.data.local.CampaignType
import com.airdropfarmer.app.data.local.RiskStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.VerificationStatus
import com.airdropfarmer.app.data.preferences.UserSettings

data class DetectionResult(
    val isRelevant: Boolean,
    val matchedKeywords: List<String>,
    val campaignType: CampaignType,
    val inferredBlockchain: String,
    val riskStatus: RiskStatus,
    val verificationStatus: VerificationStatus
)

object AirdropDetectionEngine {

    private val HIGH_RISK_SIGNALS = listOf(
        "seed phrase",
        "private key",
        "send eth to claim",
        "send sol to claim",
        "guaranteed 100x",
        "double your",
        "urgent connect wallet",
        "wallet drainer",
        "free money now"
    )

    private val CHAIN_KEYWORDS: List<Pair<String, List<String>>> = listOf(
        "Ethereum" to listOf("ethereum", " eth ", "erc-20", "erc20"),
        "Solana" to listOf("solana", " spl "),
        "Arbitrum" to listOf("arbitrum"),
        "Optimism" to listOf("optimism", "superchain"),
        "Base" to listOf("base chain", "on base", "base mainnet", "base testnet", "base ecosystem"),
        "Monad" to listOf("monad"),
        "Berachain" to listOf("berachain", "bera "),
        "Scroll" to listOf("scroll"),
        "Linea" to listOf("linea"),
        "Sui" to listOf("sui network", " sui "),
        "Aptos" to listOf("aptos"),
        "Hyperliquid" to listOf("hyperliquid"),
        "Starknet" to listOf("starknet"),
        "zkSync" to listOf("zksync"),
        "Polygon" to listOf("polygon", "zkevm"),
        "Avalanche" to listOf("avalanche", "avax"),
        "Cosmos" to listOf("cosmos", "ibc"),
        "BNB Chain" to listOf("bnb chain", "bsc ", "binance smart chain"),
        "Eclipse" to listOf("eclipse")
    )

    fun detectKeywords(
        text: String,
        keywords: List<String> = UserSettings.DEFAULT_KEYWORDS
    ): List<String> {
        val normalized = " ${text.lowercase().replace(Regex("[\\r\\n\\t]+"), " ")} "
        return keywords
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() && normalized.contains(it) }
            .distinct()
    }

    fun classifyCampaignType(text: String, matchedKeywords: List<String>): CampaignType {
        val combined = "${text.lowercase()} ${matchedKeywords.joinToString(" ")}"
        return when {
            combined.contains("retroactive") -> CampaignType.RETROACTIVE
            combined.contains("points farming") || combined.contains("points program") || combined.contains("xp campaign") -> CampaignType.POINTS_FARMING
            combined.contains("token claim") || combined.contains("claim live") || combined.contains("claim portal") || combined.contains("claim airdrop") -> CampaignType.TOKEN_CLAIM
            combined.contains("nft") || combined.contains("mint pass") || combined.contains("oat ") -> CampaignType.NFT_CAMPAIGN
            combined.contains("quest") || combined.contains("galxe") || combined.contains("zealy") || combined.contains("social campaign") -> CampaignType.SOCIAL_CAMPAIGN
            combined.contains("testnet") || combined.contains("faucet") || combined.contains("devnet") -> CampaignType.TESTNET
            combined.contains("mainnet") -> CampaignType.MAINNET
            else -> CampaignType.UNCLASSIFIED
        }
    }

    fun inferBlockchain(text: String): String {
        val padded = " ${text.lowercase()} "
        return CHAIN_KEYWORDS.firstOrNull { (_, terms) ->
            terms.any { padded.contains(it) }
        }?.first ?: "Unknown"
    }

    fun assessRisk(text: String, websiteUrl: String): RiskStatus {
        val lower = text.lowercase()
        if (HIGH_RISK_SIGNALS.any { lower.contains(it) }) return RiskStatus.HIGH
        if (websiteUrl.isNotBlank() && UrlValidator.isSafePublicUrl(websiteUrl, requireHttps = true)) {
            return RiskStatus.LOW
        }
        return RiskStatus.UNVERIFIED
    }

    fun inferVerification(platform: SourcePlatform, websiteUrl: String): VerificationStatus = when (platform) {
        SourcePlatform.GITHUB -> VerificationStatus.DEVELOPER_REPO
        SourcePlatform.WEBSITE, SourcePlatform.TELEGRAM, SourcePlatform.X_TWITTER, SourcePlatform.DISCORD ->
            if (UrlValidator.isSafePublicUrl(websiteUrl, requireHttps = true)) {
                VerificationStatus.OFFICIAL_SOURCE
            } else VerificationStatus.COMMUNITY_SIGNAL
        SourcePlatform.REDDIT, SourcePlatform.GALXE, SourcePlatform.ZEALY -> VerificationStatus.COMMUNITY_SIGNAL
    }

    fun analyze(
        title: String,
        description: String,
        platform: SourcePlatform,
        websiteUrl: String,
        keywords: List<String> = UserSettings.DEFAULT_KEYWORDS
    ): DetectionResult {
        val fullText = "$title $description"
        val matched = detectKeywords(fullText, keywords)
        return DetectionResult(
            isRelevant = matched.isNotEmpty(),
            matchedKeywords = matched,
            campaignType = classifyCampaignType(fullText, matched),
            inferredBlockchain = inferBlockchain(fullText),
            riskStatus = assessRisk(fullText, websiteUrl),
            verificationStatus = inferVerification(platform, websiteUrl)
        )
    }
}
