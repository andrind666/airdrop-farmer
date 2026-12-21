package com.airdropfarmer.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.airdropfarmer.app.data.local.EligibilityStatus
import com.airdropfarmer.app.data.local.TaskStatus
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.preferences.UserSettings
import com.airdropfarmer.app.data.repository.AirdropRepository
import com.airdropfarmer.app.ui.components.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val totalDiscovered: Int = 0,
    val totalFollowed: Int = 0,
    val activeFarming: Int = 0,
    val completedTasks: Int = 0,
    val pendingTasks: Int = 0,
    val eligibleProjects: Int = 0,
    val totalRewardUsd: Double = 0.0,
    val totalExpenseUsd: Double = 0.0,
    val netProfitUsd: Double = 0.0,
    val profitCurve: List<Pair<String, Float>> = emptyList(),
    val upcomingCheckIns: List<CheckInSchedule> = emptyList(),
    val projectNames: Map<Long, String> = emptyMap(),
    val activeProjects: List<AirdropProject> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val referencePrices: Map<String, Double> = emptyMap(),
    val isRefreshingPrices: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: AirdropRepository,
    preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    private val pricesFlow = MutableStateFlow<Map<String, Double>>(emptyMap())
    private val refreshingFlow = MutableStateFlow(false)

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.projects,
        repository.tasks,
        repository.schedules,
        repository.rewards,
        repository.expenses
    ) { projects, tasks, schedules, rewards, expenses ->
        val totalReward = rewards.sumOf { it.estimatedUsdValue }
        val totalExpense = expenses.sumOf { it.amountUsd }

        // Build chronological cumulative net profit curve
        val events = buildList {
            rewards.filter { it.estimatedUsdValue > 0.0 }.forEach {
                add(it.recordedAtMillis to it.estimatedUsdValue)
            }
            expenses.forEach {
                add(it.spentAtMillis to -it.amountUsd)
            }
        }.sortedBy { it.first }

        var running = 0.0
        val curve = events.map { (ts, delta) ->
            running += delta
            Formatters.shortDate(ts).take(6) to running.toFloat()
        }

        DashboardUiState(
            totalDiscovered = projects.size,
            totalFollowed = projects.count { it.isFollowed },
            activeFarming = projects.count { it.isActiveFarming },
            completedTasks = tasks.count { it.status == TaskStatus.COMPLETED },
            pendingTasks = tasks.count { it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS },
            eligibleProjects = rewards.count { it.eligibilityStatus == EligibilityStatus.ELIGIBLE },
            totalRewardUsd = totalReward,
            totalExpenseUsd = totalExpense,
            netProfitUsd = totalReward - totalExpense,
            profitCurve = curve,
            upcomingCheckIns = schedules.filter { it.isEnabled }.sortedBy { it.nextDueMillis }.take(3),
            projectNames = projects.associate { it.id to it.name },
            activeProjects = projects.filter { it.isActiveFarming }.sortedByDescending { it.progressPercent }.take(4)
        )
    }.combine(preferencesRepository.settingsFlow) { state, settings ->
        state.copy(settings = settings)
    }.combine(pricesFlow) { state, prices ->
        state.copy(referencePrices = prices)
    }.combine(refreshingFlow) { state, refreshing ->
        state.copy(isRefreshingPrices = refreshing)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    fun refreshReferencePrices() {
        if (refreshingFlow.value) return
        viewModelScope.launch {
            refreshingFlow.value = true
            repository.fetchReferencePricesUsd()
                .onSuccess { pricesFlow.value = it }
            refreshingFlow.value = false
        }
    }

    fun completeQuickCheckIn(schedule: CheckInSchedule) {
        viewModelScope.launch {
            repository.completeCheckIn(schedule, "Quick check-in from Dashboard")
        }
    }
}
