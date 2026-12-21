package com.airdropfarmer.app.data.local

import kotlinx.serialization.Serializable

@Serializable
enum class SourcePlatform(val displayName: String, val requiresApiToken: Boolean, val tokenHint: String) {
    GITHUB("GitHub", false, "Optional GitHub PAT for higher rate limit"),
    REDDIT("Reddit", false, "Optional OAuth token (public JSON works without key)"),
    WEBSITE("Website / RSS", false, "No API key needed for public HTTPS RSS/Atom feeds"),
    TELEGRAM("Telegram", true, "Official Telegram Bot Token (BotFather)"),
    X_TWITTER("X (Twitter)", true, "Official X API v2 Bearer Token"),
    DISCORD("Discord", true, "Official Discord Bot Token"),
    GALXE("Galxe", false, "Optional Galxe Access Token"),
    ZEALY("Zealy", true, "Official Zealy Community API Key")
}

@Serializable
enum class SourceConnectionStatus(val label: String) {
    NOT_CONFIGURED("Not Configured"),
    IDLE("Ready"),
    SCANNING("Scanning"),
    CONNECTED("Connected"),
    RATE_LIMITED("Rate Limited"),
    ERROR("Error")
}

@Serializable
enum class CampaignType(val label: String) {
    TESTNET("Testnet"),
    MAINNET("Mainnet"),
    RETROACTIVE("Retroactive"),
    POINTS_FARMING("Points Farming"),
    SOCIAL_CAMPAIGN("Social Campaign"),
    NFT_CAMPAIGN("NFT Campaign"),
    TOKEN_CLAIM("Token Claim"),
    UNCLASSIFIED("General")
}

@Serializable
enum class VerificationStatus(val label: String) {
    OFFICIAL_SOURCE("Official Source"),
    COMMUNITY_SIGNAL("Community Signal"),
    DEVELOPER_REPO("Developer Repo"),
    UNVERIFIED("Unverified")
}
