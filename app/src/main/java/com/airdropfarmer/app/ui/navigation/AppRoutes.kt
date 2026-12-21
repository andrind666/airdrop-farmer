package com.airdropfarmer.app.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable data object Dashboard : AppRoute
    @Serializable data object Hunter : AppRoute
    @Serializable data object Tasks : AppRoute
    @Serializable data object Tracker : AppRoute
    @Serializable data object More : AppRoute
    @Serializable data object Scanner : AppRoute
    @Serializable data object SourceManager : AppRoute
    @Serializable data object Analyst : AppRoute
    @Serializable data class AnalysisDetail(val analysisId: Long) : AppRoute
    @Serializable data object ProjectComparison : AppRoute
    @Serializable data object AIProviderSettings : AppRoute
}
