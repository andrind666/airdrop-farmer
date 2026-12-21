package com.airdropfarmer.app.analyst

import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.entity.RiskFinding
import com.airdropfarmer.app.scanner.engine.UrlValidator
import kotlin.math.abs
import kotlin.math.min

/**
 * Rule-based local scam, phishing, lookalike-domain, and suspicious text detector.
 *
 * IMPORTANT: Zero findings does NOT mean a project is guaranteed safe.
 * Always distinguishes verified warnings from unverified/unknown risk states.
 */
object ScamDetectionEngine {

    private val OFFICIAL_BENCHMARK_DOMAINS = listOf(
        "ethereum.org", "arbitrum.io", "optimism.io", "base.org", "linea.build",
        "scroll.io", "zksync.io", "starknet.io", "solana.com", "monad.xyz",
        "berachain.com", "hyperfoundation.org", "galxe.com", "zealy.io",
        "metamask.io", "uniswap.org", "aave.com", "eigenlayer.xyz", "layerzero.network"
    )

    private val SUSPICIOUS_TLDS = setOf(
        ".xyz", ".top", ".click", ".vip", ".live", ".gift", ".bonus",
        ".claim", ".zip", ".mov", ".loan", ".gq", ".tk", ".ml", ".cf"
    )

    private val URL_SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "rb.gy", "is.gd", "cutt.ly", "shorturl.at"
    )

    private val SEED_OR_KEY_PATTERNS = listOf(
        "seed phrase", "recovery phrase", "12-word", "24-word", "mnemonic",
        "private key", "enter your key", "import wallet phrase", "validate wallet phrase"
    )

    private val DRAINER_OR_APPROVAL_PATTERNS = listOf(
        "unlimited approval", "setapprovalforall", "permit2 drain", "wallet drainer",
        "claim instantly connect", "sign blind message", "urgent connect wallet",
        "send eth to claim", "send sol to claim", "send gas first"
    )

    private val UNREALISTIC_REWARD_PATTERNS = listOf(
        "guaranteed 100x", "guaranteed profit", "double your eth", "double your btc",
        "10000% apy", "instant free $", "risk-free airdrop", "free money now"
    )

    private val FAKE_CLAIM_OR_CONTRACT_PATTERNS = listOf(
        "claim expired soon hurry", "fake token claim", "honeypot", "rug pull",
        "unverified contract", "proxy upgradeable admin mint", "mint unlimited"
    )

    private val FAKE_SOCIAL_PATTERNS = listOf(
        "official support dm", "dm admin to claim", "giveaway bot", "verify account via dm"
    )

    fun inspect(subject: AnalysisSubject): List<RiskFinding> {
        val findings = mutableListOf<RiskFinding>()
        val combinedText = "${subject.projectName} ${subject.description} ${subject.fundingNote.orEmpty()} ${subject.communitySignalText.orEmpty()}".lowercase()
        val urlsToCheck = listOf(subject.websiteUrl, subject.sourceUrl).filter { it.isNotBlank() }.distinct()

        // 1. Seed phrase / private key requests (DANGEROUS)
        SEED_OR_KEY_PATTERNS.firstOrNull { combinedText.contains(it) }?.let { hit ->
            findings += RiskFinding(
                analysisId = 0,
                ruleCode = "SEC_SECRET_REQUEST",
                title = "Requests Wallet Secret / Seed Phrase",
                severity = RiskClassification.DANGEROUS,
                reason = "Legitimate airdrop campaigns NEVER ask for seed phrases, mnemonics, or private keys.",
                evidence = "Matched phrase: \"$hit\"",
                sourceUrl = subject.sourceUrl
            )
        }

        // 2. Drainer / suspicious signature / unlimited approval cues (DANGEROUS)
        DRAINER_OR_APPROVAL_PATTERNS.firstOrNull { combinedText.contains(it) }?.let { hit ->
            findings += RiskFinding(
                analysisId = 0,
                ruleCode = "SEC_DRAINER_APPROVAL",
                title = "Suspicious Signature or Approval Cue",
                severity = RiskClassification.DANGEROUS,
                reason = "Text suggests blind signing, sending funds upfront, or risky unlimited token approvals.",
                evidence = "Matched phrase: \"$hit\"",
                sourceUrl = subject.sourceUrl
            )
        }

        // 3. Unrealistic reward promises (HIGH_RISK)
        UNREALISTIC_REWARD_PATTERNS.firstOrNull { combinedText.contains(it) }?.let { hit ->
            findings += RiskFinding(
                analysisId = 0,
                ruleCode = "SEC_UNREALISTIC_REWARD",
                title = "Unrealistic Reward Promise",
                severity = RiskClassification.HIGH_RISK,
                reason = "Promises of guaranteed returns or doubled funds are strong indicators of scams.",
                evidence = "Matched phrase: \"$hit\"",
                sourceUrl = subject.sourceUrl
            )
        }

        // 4. Malicious contract / fake token claim indicators (HIGH_RISK)
        FAKE_CLAIM_OR_CONTRACT_PATTERNS.firstOrNull { combinedText.contains(it) }?.let { hit ->
            findings += RiskFinding(
                analysisId = 0,
                ruleCode = "SEC_CONTRACT_CLAIM",
                title = "Suspicious Contract or Claim Indicator",
                severity = RiskClassification.HIGH_RISK,
                reason = "Signals unverified contract controls, honeypot risk, or urgent fake claim phrasing.",
                evidence = "Matched phrase: \"$hit\"",
                sourceUrl = subject.sourceUrl
            )
        }

        // 5. Fake social account / DM scams (HIGH_RISK)
        FAKE_SOCIAL_PATTERNS.firstOrNull { combinedText.contains(it) }?.let { hit ->
            findings += RiskFinding(
                analysisId = 0,
                ruleCode = "SEC_FAKE_SOCIAL",
                title = "Fake Social Support / Impersonation Cue",
                severity = RiskClassification.HIGH_RISK,
                reason = "Official protocols never verify claims through private DM bots or impersonator accounts.",
                evidence = "Matched phrase: \"$hit\"",
                sourceUrl = subject.sourceUrl
            )
        }

        // 6. URL inspection: scheme, safety, shorteners, punycode, suspicious TLDs, domain similarity
        urlsToCheck.forEach { rawUrl ->
            if (!UrlValidator.isSafePublicUrl(rawUrl)) {
                findings += RiskFinding(
                    analysisId = 0,
                    ruleCode = "URL_UNSAFE",
                    title = "Unsafe or Blocked URL Format",
                    severity = RiskClassification.DANGEROUS,
                    reason = "URL uses a disallowed scheme or targets a private/local address.",
                    evidence = "URL: ${rawUrl.take(100)}",
                    sourceUrl = rawUrl
                )
                return@forEach
            }

            if (rawUrl.lowercase().startsWith("http://")) {
                findings += RiskFinding(
                    analysisId = 0,
                    ruleCode = "URL_INSECURE_HTTP",
                    title = "Non-HTTPS Connection",
                    severity = RiskClassification.MEDIUM_RISK,
                    reason = "Unencrypted HTTP links can be tampered with and are uncommon for verified crypto portals.",
                    evidence = "Insecure URL: ${rawUrl.take(100)}",
                    sourceUrl = rawUrl
                )
            }

            val domain = UrlValidator.extractDomain(rawUrl)
            if (domain.startsWith("xn--") || domain.contains(".xn--")) {
                findings += RiskFinding(
                    analysisId = 0,
                    ruleCode = "URL_PUNYCODE",
                    title = "Punycode / Homograph Domain Risk",
                    severity = RiskClassification.HIGH_RISK,
                    reason = "Internationalized punycode domains are often used to visually imitate legitimate brands.",
                    evidence = "Domain: $domain",
                    sourceUrl = rawUrl
                )
            }

            if (domain in URL_SHORTENERS) {
                findings += RiskFinding(
                    analysisId = 0,
                    ruleCode = "URL_SHORTENER",
                    title = "Masked Shortened URL",
                    severity = RiskClassification.MEDIUM_RISK,
                    reason = "URL shorteners hide the final destination domain and can conceal phishing pages.",
                    evidence = "Shortener host: $domain",
                    sourceUrl = rawUrl
                )
            }

            val matchedTld = SUSPICIOUS_TLDS.firstOrNull { domain.endsWith(it) && domain !in OFFICIAL_BENCHMARK_DOMAINS }
            if (matchedTld != null) {
                findings += RiskFinding(
                    analysisId = 0,
                    ruleCode = "URL_SUSPICIOUS_TLD",
                    title = "Higher-Risk Domain TLD ($matchedTld)",
                    severity = RiskClassification.LOW_RISK,
                    reason = "This TLD appears frequently in throwaway phishing sites. Cross-check against official social announcements.",
                    evidence = "Domain: $domain",
                    sourceUrl = rawUrl
                )
            }

            // Lookalike similarity check against known official domains
            val lookalike = findLookalikeOfficialDomain(domain)
            if (lookalike != null) {
                findings += RiskFinding(
                    analysisId = 0,
                    ruleCode = "URL_LOOKALIKE_DOMAIN",
                    title = "Possible Lookalike Phishing Domain",
                    severity = RiskClassification.HIGH_RISK,
                    reason = "Domain '$domain' closely resembles official domain '$lookalike' without matching it exactly.",
                    evidence = "Similarity match against $lookalike",
                    sourceUrl = rawUrl
                )
            }
        }

        // 7. Missing website check
        if (subject.websiteUrl.isBlank()) {
            findings += RiskFinding(
                analysisId = 0,
                ruleCode = "INFO_MISSING_WEBSITE",
                title = "No Official Website Recorded",
                severity = RiskClassification.MEDIUM_RISK,
                reason = "Lack of an official HTTPS website makes independent verification difficult.",
                evidence = "Website field is empty",
                sourceUrl = subject.sourceUrl
            )
        }

        return findings.distinctBy { "${it.ruleCode}:${it.evidence}" }
    }

    /**
     * Returns an official benchmark domain if [domain] is suspiciously similar (edit distance 1..2
     * on the base domain label or contains the official brand with phishing suffixes) while NOT being exact.
     */
    fun findLookalikeOfficialDomain(rawDomain: String): String? {
        val domain = rawDomain.lowercase().removePrefix("www.")
        if (domain.isEmpty() || domain in OFFICIAL_BENCHMARK_DOMAINS) return null
        val targetBase = domain.substringBefore(".")
        if (targetBase.length < 4) return null

        for (official in OFFICIAL_BENCHMARK_DOMAINS) {
            if (domain.endsWith(".$official")) return null // legitimate subdomain
            val officialBase = official.substringBefore(".")
            if (targetBase == officialBase) {
                // Same brand name on a different TLD (e.g., metamask.claim vs metamask.io)
                return official
            }
            val dist = levenshteinDistance(targetBase, officialBase)
            if (dist in 1..2 && abs(targetBase.length - officialBase.length) <= 2) {
                return official
            }
            if (targetBase.contains(officialBase) && (
                    targetBase.contains("claim") || targetBase.contains("airdrop") ||
                        targetBase.contains("drop") || targetBase.contains("bonus") ||
                        targetBase.contains("wallet") || targetBase.contains("verify")
                    )
            ) {
                return official
            }
        }
        return null
    }

    fun isSuspiciousUrl(rawUrl: String): List<String> {
        val warnings = mutableListOf<String>()
        if (!UrlValidator.isSafePublicUrl(rawUrl)) {
            warnings += "Blocked unsafe URL scheme or local network address."
            return warnings
        }
        if (rawUrl.lowercase().startsWith("http://")) {
            warnings += "Connection is not encrypted (HTTP instead of HTTPS)."
        }
        val domain = UrlValidator.extractDomain(rawUrl)
        if (domain.startsWith("xn--") || domain.contains(".xn--")) {
            warnings += "Punycode domain detected — possible homograph phishing."
        }
        if (domain in URL_SHORTENERS) {
            warnings += "Shortened URL conceals final destination."
        }
        findLookalikeOfficialDomain(domain)?.let {
            warnings += "Domain '$domain' closely resembles official '$it'."
        }
        return warnings
    }

    fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }
}
