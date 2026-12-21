package com.example

import com.airdropfarmer.app.analyst.AnalysisSubject
import com.airdropfarmer.app.analyst.FarmingRecommendationEngine
import com.airdropfarmer.app.analyst.ProjectScoringEngine
import com.airdropfarmer.app.analyst.RiskAssessmentEngine
import com.airdropfarmer.app.analyst.ScamDetectionEngine
import com.airdropfarmer.app.data.local.ConfidenceLevel
import com.airdropfarmer.app.data.local.RecommendationLevel
import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.ScoringFactorType
import com.airdropfarmer.app.data.local.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalystScoringAndRiskTest {

    @Test
    fun scoringFactorWeightsSumTo100() {
        val total = ScoringFactorType.entries.sumOf { it.weight }
        assertEquals(100, total)
        assertEquals(100, ScoringFactorType.TOTAL_WEIGHT)
    }

    @Test
    fun missingEvidenceYieldsNullOverallScoreAndUnknownFactors() {
        val bareSubject = AnalysisSubject(
            subjectKey = "discovery:1",
            projectName = "Mystery Project"
        )
        val findings = ScamDetectionEngine.inspect(bareSubject)
        val risk = RiskAssessmentEngine.assess(bareSubject, findings)
        val scoring = ProjectScoringEngine.score(bareSubject, risk.classification)
        val rec = FarmingRecommendationEngine.generate(bareSubject, scoring, risk.classification)

        assertNull(scoring.overallScore)
        assertEquals(ConfidenceLevel.UNKNOWN, scoring.confidence)
        assertEquals(RecommendationLevel.INSUFFICIENT_DATA, rec.level)
        assertTrue(scoring.factors.any { it.factorType == ScoringFactorType.DEVELOPER_ACTIVITY && it.score == null })
        assertTrue(scoring.factors.any { it.factorType == ScoringFactorType.FUNDING_INVESTORS && it.score == null })
    }

    @Test
    fun scamKeywordsTriggerDangerousRiskAndAvoidRecommendation() {
        val scamSubject = AnalysisSubject(
            subjectKey = "discovery:2",
            projectName = "Instant Claim Drop",
            description = "Connect wallet and enter your seed phrase to claim 10000% APY reward!",
            websiteUrl = "https://metamask.claim/airdrop",
            sourceUrl = "https://metamask.claim/airdrop"
        )
        val findings = ScamDetectionEngine.inspect(scamSubject)
        val risk = RiskAssessmentEngine.assess(scamSubject, findings)
        val scoring = ProjectScoringEngine.score(scamSubject, risk.classification)
        val rec = FarmingRecommendationEngine.generate(scamSubject, scoring, risk.classification)

        assertEquals(RiskClassification.DANGEROUS, risk.classification)
        assertEquals(RecommendationLevel.AVOID, rec.level)
        val secFactor = scoring.factors.first { it.factorType == ScoringFactorType.SECURITY }
        assertEquals(0, secFactor.score)
    }

    @Test
    fun domainSimilarityDetectsLookalikesAndAllowsExactOfficialDomains() {
        assertNotNull(ScamDetectionEngine.findLookalikeOfficialDomain("metamask.claim"))
        assertNotNull(ScamDetectionEngine.findLookalikeOfficialDomain("monadd.xyz"))
        assertNotNull(ScamDetectionEngine.findLookalikeOfficialDomain("uniswap-airdrop.click"))
        assertNull(ScamDetectionEngine.findLookalikeOfficialDomain("uniswap.org"))
        assertNull(ScamDetectionEngine.findLookalikeOfficialDomain("app.uniswap.org"))
    }

    @Test
    fun suspiciousUrlCheckFlagsHttpShortenersPunycodeAndUnsafeSchemes() {
        assertTrue(ScamDetectionEngine.isSuspiciousUrl("javascript:alert(1)").isNotEmpty())
        assertTrue(ScamDetectionEngine.isSuspiciousUrl("http://127.0.0.1/admin").isNotEmpty())
        assertTrue(ScamDetectionEngine.isSuspiciousUrl("http://example.org/airdrop").any { it.contains("HTTP") })
        assertTrue(ScamDetectionEngine.isSuspiciousUrl("https://bit.ly/freeclaim").any { it.contains("Shortened") })
        assertTrue(ScamDetectionEngine.isSuspiciousUrl("https://xn--80ak6aa92e.com").any { it.contains("Punycode") })
        assertTrue(ScamDetectionEngine.isSuspiciousUrl("https://metamask.claim").any { it.contains("resembles") })
        assertTrue(ScamDetectionEngine.isSuspiciousUrl("https://uniswap.org").isEmpty())
    }

    @Test
    fun strongOfficialEvidenceYieldsHighPriorityRecommendation() {
        val strongSubject = AnalysisSubject(
            subjectKey = "project:9",
            projectName = "Example Official L2",
            websiteUrl = "https://exampleprotocol.org",
            sourceUrl = "https://github.com/example/protocol",
            blockchain = "Arbitrum",
            verificationStatus = VerificationStatus.OFFICIAL_SOURCE,
            activeGitHubRepoStars = 950,
            communitySignalText = "Active developer forum discussion",
            estimatedCostUsd = 0.0,
            deadlineMillis = System.currentTimeMillis() + 30L * 86_400_000L,
            hasVerifiedContractLink = true
        )
        val findings = ScamDetectionEngine.inspect(strongSubject)
        val risk = RiskAssessmentEngine.assess(strongSubject, findings)
        val scoring = ProjectScoringEngine.score(strongSubject, risk.classification)
        val rec = FarmingRecommendationEngine.generate(strongSubject, scoring, risk.classification)

        assertEquals(RiskClassification.SAFE_SIGNAL, risk.classification)
        assertNotNull(scoring.overallScore)
        assertTrue((scoring.overallScore ?: 0) >= 70)
        assertEquals(RecommendationLevel.HIGH_PRIORITY, rec.level)
    }

    @Test
    fun unknownRiskWhenNoWarningsAndMissingWebsiteOrSource() {
        val partialSubject = AnalysisSubject(
            subjectKey = "discovery:5",
            projectName = "Partial Info Project",
            websiteUrl = "https://example.org",
            sourceUrl = ""
        )
        val risk = RiskAssessmentEngine.assess(partialSubject, emptyList())
        assertEquals(RiskClassification.UNKNOWN, risk.classification)
    }

    @Test
    fun lowAndMediumRiskClassificationsWorkDeterministically() {
        val lowRiskSubject = AnalysisSubject(
            subjectKey = "discovery:6",
            projectName = "Low Risk Site",
            websiteUrl = "https://freshproject.xyz",
            sourceUrl = "https://freshproject.xyz/docs"
        )
        val lowFindings = ScamDetectionEngine.inspect(lowRiskSubject)
        val lowRisk = RiskAssessmentEngine.assess(lowRiskSubject, lowFindings)
        assertEquals(RiskClassification.LOW_RISK, lowRisk.classification)

        val medSubject = AnalysisSubject(
            subjectKey = "discovery:7",
            projectName = "Shortened Link Campaign",
            websiteUrl = "https://bit.ly/demo-camp",
            sourceUrl = "https://bit.ly/demo-camp"
        )
        val medFindings = ScamDetectionEngine.inspect(medSubject)
        val medRisk = RiskAssessmentEngine.assess(medSubject, medFindings)
        assertEquals(RiskClassification.MEDIUM_RISK, medRisk.classification)
    }
}
