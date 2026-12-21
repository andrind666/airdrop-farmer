package com.airdropfarmer.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.airdropfarmer.app.data.local.CampaignStatus
import com.airdropfarmer.app.data.local.RiskStatus
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.preferences.UserSettings
import com.airdropfarmer.app.data.repository.AirdropRepository
import com.airdropfarmer.app.worker.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HunterFilterState(
    val query: String = "",
    val blockchain: String? = null,
    val riskStatus: RiskStatus? = null,
    val campaignStatus: CampaignStatus? = null,
    val followedOnly: Boolean = false
)

data class HunterUiState(
    val projects: List<AirdropProject> = emptyList(),
    val allBlockchains: List<String> = emptyList(),
    val filter: HunterFilterState = HunterFilterState(),
    val settings: UserSettings = UserSettings()
)

@HiltViewModel
class HunterViewModel @Inject constructor(
    private val repository: AirdropRepository,
    preferencesRepository: AppPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val filterFlow = MutableStateFlow(HunterFilterState())

    val uiState: StateFlow<HunterUiState> = combine(
        repository.projects,
        filterFlow,
        preferencesRepository.settingsFlow
    ) { allProjects, filter, settings ->
        val blockchains = allProjects.map { it.blockchain }.distinct().sorted()
        val filtered = allProjects.filter { project ->
            val q = filter.query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                project.name.lowercase().contains(q) ||
                project.blockchain.lowercase().contains(q) ||
                project.category.lowercase().contains(q) ||
                project.infoSource.lowercase().contains(q)
            val matchesChain = filter.blockchain == null || project.blockchain == filter.blockchain
            val matchesRisk = filter.riskStatus == null || project.riskStatus == filter.riskStatus
            val matchesStatus = filter.campaignStatus == null || project.campaignStatus == filter.campaignStatus
            val matchesFollowed = !filter.followedOnly || project.isFollowed
            matchesQuery && matchesChain && matchesRisk && matchesStatus && matchesFollowed
        }
        HunterUiState(
            projects = filtered,
            allBlockchains = blockchains,
            filter = filter,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HunterUiState()
    )

    fun setQuery(query: String) {
        filterFlow.value = filterFlow.value.copy(query = query)
    }

    fun toggleBlockchain(chain: String?) {
        filterFlow.value = filterFlow.value.copy(
            blockchain = if (filterFlow.value.blockchain == chain) null else chain
        )
    }

    fun toggleRisk(risk: RiskStatus?) {
        filterFlow.value = filterFlow.value.copy(
            riskStatus = if (filterFlow.value.riskStatus == risk) null else risk
        )
    }

    fun toggleStatus(status: CampaignStatus?) {
        filterFlow.value = filterFlow.value.copy(
            campaignStatus = if (filterFlow.value.campaignStatus == status) null else status
        )
    }

    fun toggleFollowedOnly() {
        filterFlow.value = filterFlow.value.copy(followedOnly = !filterFlow.value.followedOnly)
    }

    fun clearFilters() {
        filterFlow.value = HunterFilterState()
    }

    fun saveProject(project: AirdropProject) {
        viewModelScope.launch {
            val savedId = repository.saveProject(project)
            val deadline = project.deadlineMillis
            if (deadline != null && deadline > System.currentTimeMillis()) {
                reminderScheduler.scheduleDeadlineAlert(savedId, project.name, deadline, 24)
            }
        }
    }

    fun updateProject(project: AirdropProject) {
        viewModelScope.launch {
            repository.updateProject(project)
            val deadline = project.deadlineMillis
            if (deadline != null && deadline > System.currentTimeMillis()) {
                reminderScheduler.scheduleDeadlineAlert(project.id, project.name, deadline, 24)
            }
        }
    }

    fun deleteProject(project: AirdropProject) {
        viewModelScope.launch { repository.deleteProject(project) }
    }

    fun toggleFollowed(project: AirdropProject) {
        viewModelScope.launch {
            repository.updateProject(project.copy(isFollowed = !project.isFollowed))
        }
    }

    fun toggleActiveFarming(project: AirdropProject) {
        viewModelScope.launch {
            val next = !project.isActiveFarming
            repository.updateProject(
                project.copy(
                    isActiveFarming = next,
                    isFollowed = if (next) true else project.isFollowed,
                    campaignStatus = if (next && project.campaignStatus == CampaignStatus.DISCOVERED) {
                        CampaignStatus.ACTIVE
                    } else project.campaignStatus
                )
            )
        }
    }
}
