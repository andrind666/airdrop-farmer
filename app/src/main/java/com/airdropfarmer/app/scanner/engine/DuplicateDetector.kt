package com.airdropfarmer.app.scanner.engine

import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery

object DuplicateDetector {

    private val NOISE_WORDS = setOf(
        "airdrop", "testnet", "mainnet", "protocol", "network", "chain",
        "campaign", "official", "rewards", "reward", "points", "season",
        "phase", "quest", "the", "crypto", "web3", "token", "claim"
    )

    private val AGGREGATOR_DOMAINS = setOf(
        "github.com", "reddit.com", "www.reddit.com", "x.com", "twitter.com",
        "t.me", "discord.com", "discord.gg", "galxe.com", "app.galxe.com", "zealy.io"
    )

    fun normalizeProjectName(rawName: String): String {
        val cleaned = rawName.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() && it !in NOISE_WORDS }
            .joinToString("")
        return cleaned.ifEmpty { rawName.lowercase().replace(Regex("[^a-z0-9]"), "") }
    }

    fun normalizeHandle(rawHandle: String?): String =
        rawHandle.orEmpty().trim().lowercase().removePrefix("@").replace(Regex("[^a-z0-9_.]"), "")

    fun buildDedupeKey(
        projectName: String,
        websiteUrl: String,
        socialHandle: String,
        campaignUrl: String
    ): String {
        val domain = UrlValidator.extractDomain(websiteUrl)
        if (domain.isNotEmpty() && domain !in AGGREGATOR_DOMAINS) {
            return "dom:$domain"
        }
        val normalizedUrl = UrlValidator.normalizeCampaignUrl(campaignUrl)
        if (normalizedUrl.isNotEmpty()) {
            return "url:$normalizedUrl"
        }
        val handle = normalizeHandle(socialHandle)
        if (handle.isNotEmpty()) {
            return "hdl:$handle"
        }
        return "name:${normalizeProjectName(projectName)}"
    }

    fun isDuplicateDiscovery(
        candidate: ScannedDiscovery,
        existing: List<ScannedDiscovery>
    ): Boolean {
        val cName = normalizeProjectName(candidate.projectName)
        val cDomain = UrlValidator.extractDomain(candidate.websiteUrl)
        val cHandle = normalizeHandle(candidate.socialHandle)
        val cUrl = UrlValidator.normalizeCampaignUrl(candidate.sourceUrl)

        return existing.any { item ->
            if (candidate.dedupeKey == item.dedupeKey) return@any true
            val eUrl = UrlValidator.normalizeCampaignUrl(item.sourceUrl)
            if (cUrl.isNotEmpty() && cUrl == eUrl) return@any true

            val eDomain = UrlValidator.extractDomain(item.websiteUrl)
            if (cDomain.isNotEmpty() && cDomain !in AGGREGATOR_DOMAINS && cDomain == eDomain) return@any true

            val eHandle = normalizeHandle(item.socialHandle)
            if (cHandle.isNotEmpty() && cHandle == eHandle && cName.isNotEmpty() && cName == normalizeProjectName(item.projectName)) {
                return@any true
            }

            cName.length >= 4 && cName == normalizeProjectName(item.projectName)
        }
    }

    fun findMatchingProject(
        discovery: ScannedDiscovery,
        projects: List<AirdropProject>
    ): AirdropProject? {
        val dName = normalizeProjectName(discovery.projectName)
        val dDomain = UrlValidator.extractDomain(discovery.websiteUrl)
        val dSourceUrl = UrlValidator.normalizeCampaignUrl(discovery.sourceUrl)

        return projects.firstOrNull { project ->
            val pName = normalizeProjectName(project.name)
            val pDomain = UrlValidator.extractDomain(project.officialUrl)
            val pUrl = UrlValidator.normalizeCampaignUrl(project.officialUrl)

            (dDomain.isNotEmpty() && dDomain !in AGGREGATOR_DOMAINS && dDomain == pDomain) ||
                (dSourceUrl.isNotEmpty() && pUrl.isNotEmpty() && dSourceUrl == pUrl) ||
                (dName.length >= 4 && dName == pName)
        }
    }
}
