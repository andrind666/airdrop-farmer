package com.airdropfarmer.app.analyst

import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enriches AnalysisSubject using ONLY real, publicly accessible metadata (e.g., GitHub repo stats).
 * Never invents investors, funding, partnerships, developer identities, or token allocations.
 */
@Singleton
class ProjectIntelligenceEngine @Inject constructor(
    private val okHttpClient: OkHttpClient
) {

    fun fromProject(project: AirdropProject, taskCount: Int, completedTasks: Int): AnalysisSubject =
        AnalysisSubject(
            subjectKey = "project:${project.id}",
            projectId = project.id,
            projectName = project.name,
            description = project.notes,
            websiteUrl = project.officialUrl,
            sourceUrl = project.officialUrl,
            blockchain = project.blockchain,
            category = project.category,
            infoSource = project.infoSource,
            estimatedCostUsd = if (project.estimatedCostUsd > 0.0) project.estimatedCostUsd else null,
            deadlineMillis = project.deadlineMillis,
            lastUpdatedMillis = project.updatedAtMillis,
            taskCount = taskCount,
            completedTaskCount = completedTasks
        )

    fun fromDiscovery(discovery: ScannedDiscovery): AnalysisSubject =
        AnalysisSubject(
            subjectKey = "discovery:${discovery.id}",
            projectId = discovery.addedToFarmingProjectId,
            discoveryId = discovery.id,
            projectName = discovery.projectName,
            description = discovery.description,
            websiteUrl = discovery.websiteUrl,
            sourceUrl = discovery.sourceUrl,
            socialHandle = discovery.socialHandle,
            sourcePlatform = discovery.sourcePlatform,
            verificationStatus = discovery.verificationStatus,
            blockchain = discovery.blockchain,
            category = discovery.campaignType.label,
            infoSource = discovery.sourcePlatform.displayName,
            estimatedCostUsd = discovery.estimatedCostUsd,
            deadlineMillis = discovery.deadlineMillis,
            lastUpdatedMillis = discovery.discoveryDateMillis,
            communitySignalText = if (discovery.sourcePlatform.name == "REDDIT" || discovery.sourcePlatform.name == "TELEGRAM") {
                "Discovered on ${discovery.sourcePlatform.displayName} via keyword match (${discovery.matchedKeywordsCsv})."
            } else null
        )

    suspend fun enrichFromPublicGitHubIfApplicable(subject: AnalysisSubject): AnalysisSubject =
        withContext(Dispatchers.IO) {
            val match = GITHUB_REPO_REGEX.find(subject.sourceUrl) ?: GITHUB_REPO_REGEX.find(subject.websiteUrl)
                ?: return@withContext subject
            val owner = match.groupValues[1]
            val repo = match.groupValues[2].removeSuffix(".git")
            val apiUrl = "https://api.github.com/repos/$owner/$repo"

            runCatching {
                val request = Request.Builder()
                    .url(apiUrl)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "AIAirdropFarmer/3.0")
                    .get()
                    .build()
                okHttpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext subject
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val stars = json.optInt("stargazers_count", -1).takeIf { it >= 0 }
                    val issues = json.optInt("open_issues_count", -1).takeIf { it >= 0 }
                    val homepage = json.optString("homepage").trim()
                    subject.copy(
                        activeGitHubRepoStars = stars,
                        activeGitHubOpenIssues = issues,
                        websiteUrl = subject.websiteUrl.ifBlank { homepage }
                    )
                }
            }.getOrDefault(subject)
        }

    companion object {
        private val GITHUB_REPO_REGEX = Regex("""https?://github\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)""")
    }
}
