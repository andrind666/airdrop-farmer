package com.airdropfarmer.app.scanner.engine

import java.net.InetAddress
import java.net.URI

object UrlValidator {

    private val ALLOWED_SCHEMES = setOf("https", "http")
    private val TRACKING_PARAMS = setOf("utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "ref", "referral")

    /**
     * Validates that a URL uses http/https, has a valid host, and does NOT point to
     * loopback, private RFC1918, or link-local metadata endpoints.
     */
    fun isSafePublicUrl(rawUrl: String?, requireHttps: Boolean = false): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 2048) return false

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme !in ALLOWED_SCHEMES) return false
        if (requireHttps && scheme != "https") return false
        if (!uri.userInfo.isNullOrEmpty()) return false

        val host = uri.host?.lowercase()?.trim() ?: return false
        if (host.isEmpty() || host == "localhost" || host.endsWith(".local")) return false

        // Block raw IP loopback, private, link-local, or multicast addresses
        if (isPrivateOrLocalIpLiteral(host)) return false

        return host.contains(".")
    }

    fun extractDomain(rawUrl: String?): String {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return ""
        val host = uri.host?.lowercase()?.trim().orEmpty()
        return host.removePrefix("www.")
    }

    fun normalizeCampaignUrl(rawUrl: String?): String {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return trimmed.lowercase()
        val host = uri.host?.lowercase()?.removePrefix("www.").orEmpty()
        val path = (uri.path ?: "").trimEnd('/').lowercase()
        val filteredQuery = uri.rawQuery
            ?.split("&")
            ?.filter { pair ->
                val key = pair.substringBefore("=").lowercase()
                key.isNotEmpty() && key !in TRACKING_PARAMS
            }
            ?.sorted()
            ?.joinToString("&")
            .orEmpty()
        return buildString {
            append(host)
            append(path)
            if (filteredQuery.isNotEmpty()) {
                append("?")
                append(filteredQuery)
            }
        }
    }

    private fun isPrivateOrLocalIpLiteral(host: String): Boolean {
        val cleanHost = host.removePrefix("[").removeSuffix("]")
        val looksLikeIp = cleanHost.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$""")) || cleanHost.contains(":")
        if (!looksLikeIp) return false

        return runCatching {
            val address = InetAddress.getByName(cleanHost)
            address.isAnyLocalAddress ||
                address.isLoopbackAddress ||
                address.isLinkLocalAddress ||
                address.isSiteLocalAddress ||
                address.isMulticastAddress
        }.getOrDefault(true)
    }
}
