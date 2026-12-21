package com.example

import com.airdropfarmer.app.data.local.CampaignStatus
import com.airdropfarmer.app.data.local.CampaignType
import com.airdropfarmer.app.data.local.RiskStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery
import com.airdropfarmer.app.scanner.engine.AirdropDetectionEngine
import com.airdropfarmer.app.scanner.engine.DuplicateDetector
import com.airdropfarmer.app.scanner.engine.UrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannerEngineTest {

    // --- Keyword Detection ---
    @Test
    fun `detectKeywords matches all phase 2 keywords case-insensitively`() {
        val sampleText = """
            Major Airdrop! Join our TESTNET and upcoming Mainnet for Token Rewards,
            Points Farming, Retroactive Rewards, Snapshot, Claim portal, Early Access,
            Community Rewards, Incentives, and Quest Campaign.
        """.trimIndent()

        val matched = AirdropDetectionEngine.detectKeywords(sampleText)
        assertEquals(12, matched.size)
        assertTrue(matched.contains("airdrop"))
        assertTrue(matched.contains("retroactive rewards"))
        assertTrue(matched.contains("quest campaign"))
    }

    @Test
    fun `detectKeywords returns empty for unrelated text`() {
        val matched = AirdropDetectionEngine.detectKeywords("Local weather forecast shows sunny skies tomorrow.")
        assertTrue(matched.isEmpty())
    }

    // --- Project Classification & Risk ---
    @Test
    fun `classification identifies all required campaign types`() {
        assertEquals(
            CampaignType.RETROACTIVE,
            AirdropDetectionEngine.classifyCampaignType("Retroactive rewards announced", listOf("retroactive rewards"))
        )
        assertEquals(
            CampaignType.POINTS_FARMING,
            AirdropDetectionEngine.classifyCampaignType("Season 2 points farming live", listOf("points farming"))
        )
        assertEquals(
            CampaignType.TOKEN_CLAIM,
            AirdropDetectionEngine.classifyCampaignType("Token claim portal is live now", listOf("claim"))
        )
        assertEquals(
            CampaignType.NFT_CAMPAIGN,
            AirdropDetectionEngine.classifyCampaignType("Mint pass NFT campaign", listOf("airdrop"))
        )
        assertEquals(
            CampaignType.SOCIAL_CAMPAIGN,
            AirdropDetectionEngine.classifyCampaignType("New Galxe quest campaign", listOf("quest campaign"))
        )
        assertEquals(
            CampaignType.TESTNET,
            AirdropDetectionEngine.classifyCampaignType("Incentivized testnet faucet open", listOf("testnet"))
        )
        assertEquals(
            CampaignType.MAINNET,
            AirdropDetectionEngine.classifyCampaignType("Mainnet bridge rewards live", listOf("mainnet"))
        )
    }

    @Test
    fun `risk assessment flags phishing phrases as HIGH`() {
        val analysis = AirdropDetectionEngine.analyze(
            title = "Urgent Claim",
            description = "Enter your seed phrase to claim guaranteed 100x airdrop!",
            platform = SourcePlatform.TELEGRAM,
            websiteUrl = "https://example.org"
        )
        assertEquals(RiskStatus.HIGH, analysis.riskStatus)
        assertTrue(analysis.isRelevant)
    }

    // --- Duplicate Detection ---
    @Test
    fun `duplicate detector normalizes names domains handles and urls`() {
        assertEquals(
            DuplicateDetector.normalizeProjectName("Monad Testnet Official Campaign!"),
            DuplicateDetector.normalizeProjectName("Monad Network Airdrop")
        )

        val existing = listOf(
            ScannedDiscovery(
                id = 1,
                projectName = "Linea Surge",
                description = "LXP points farming",
                websiteUrl = "https://www.linea.build/surge?utm_source=x",
                sourcePlatform = SourcePlatform.X_TWITTER,
                sourceUrl = "https://x.com/linea/status/123?utm_campaign=launch",
                socialHandle = "@LineaBuild",
                dedupeKey = DuplicateDetector.buildDedupeKey(
                    "Linea Surge", "https://www.linea.build/surge", "@LineaBuild", "https://x.com/linea/status/123"
                )
            )
        )

        val duplicateByDomain = ScannedDiscovery(
            projectName = "Different Title",
            description = "Duplicate domain campaign",
            websiteUrl = "https://linea.build/points",
            sourcePlatform = SourcePlatform.REDDIT,
            sourceUrl = "https://www.reddit.com/r/CryptoAirdrops/abc",
            socialHandle = "someone",
            dedupeKey = DuplicateDetector.buildDedupeKey(
                "Different Title", "https://linea.build/points", "someone", "https://www.reddit.com/r/CryptoAirdrops/abc"
            )
        )
        assertTrue(DuplicateDetector.isDuplicateDiscovery(duplicateByDomain, existing))

        val duplicateByUrl = ScannedDiscovery(
            projectName = "Another Title",
            description = "Same campaign url with tracking params",
            websiteUrl = "",
            sourcePlatform = SourcePlatform.X_TWITTER,
            sourceUrl = "https://x.com/linea/status/123/?ref=abc&utm_medium=social",
            socialHandle = "other",
            dedupeKey = "url:other"
        )
        assertTrue(DuplicateDetector.isDuplicateDiscovery(duplicateByUrl, existing))

        val unique = ScannedDiscovery(
            projectName = "Eclipse Mainnet",
            description = "SVM L2 launch",
            websiteUrl = "https://www.eclipse.xyz",
            sourcePlatform = SourcePlatform.GITHUB,
            sourceUrl = "https://github.com/Eclipse-Laboratories-Inc/eclipse",
            socialHandle = "Eclipse",
            dedupeKey = DuplicateDetector.buildDedupeKey(
                "Eclipse Mainnet", "https://www.eclipse.xyz", "Eclipse", "https://github.com/Eclipse-Laboratories-Inc/eclipse"
            )
        )
        assertFalse(DuplicateDetector.isDuplicateDiscovery(unique, existing))
    }

    @Test
    fun `findMatchingProject prevents duplicate insertion into Phase 1 Hunter`() {
        val phase1Projects = listOf(
            AirdropProject(
                id = 42L,
                name = "Monad Testnet",
                blockchain = "Monad",
                category = "Layer 1",
                campaignStatus = CampaignStatus.ACTIVE,
                officialUrl = "https://www.monad.xyz"
            )
        )
        val discovery = ScannedDiscovery(
            projectName = "Monad Official Testnet Campaign",
            description = "Faucet live",
            websiteUrl = "https://monad.xyz/testnet",
            sourcePlatform = SourcePlatform.GITHUB,
            sourceUrl = "https://github.com/monad-xyz/docs",
            dedupeKey = "dom:monad.xyz"
        )
        val match = DuplicateDetector.findMatchingProject(discovery, phase1Projects)
        assertNotNull(match)
        assertEquals(42L, match?.id)

        val unrelated = discovery.copy(
            projectName = "Totally New Protocol",
            websiteUrl = "https://newproto.io",
            sourceUrl = "https://github.com/newproto/core",
            dedupeKey = "dom:newproto.io"
        )
        assertNull(DuplicateDetector.findMatchingProject(unrelated, phase1Projects))
    }

    // --- URL Validation ---
    @Test
    fun `url validator blocks unsafe schemes and private network addresses`() {
        assertTrue(UrlValidator.isSafePublicUrl("https://api.github.com/repos", requireHttps = true))
        assertTrue(UrlValidator.isSafePublicUrl("https://www.monad.xyz/blog"))
        assertFalse(UrlValidator.isSafePublicUrl("http://insecure.example.com", requireHttps = true))
        assertFalse(UrlValidator.isSafePublicUrl("javascript:alert(1)"))
        assertFalse(UrlValidator.isSafePublicUrl("data:text/html,<script>alert(1)</script>"))
        assertFalse(UrlValidator.isSafePublicUrl("file:///etc/passwd"))
        assertFalse(UrlValidator.isSafePublicUrl("https://localhost/feed.xml"))
        assertFalse(UrlValidator.isSafePublicUrl("http://127.0.0.1:8080/api"))
        assertFalse(UrlValidator.isSafePublicUrl("http://169.254.169.254/latest/meta-data"))
        assertFalse(UrlValidator.isSafePublicUrl("http://192.168.1.1/admin"))
        assertFalse(UrlValidator.isSafePublicUrl("http://10.0.0.1/internal"))
    }
}
