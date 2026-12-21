package com.airdropfarmer.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.airdropfarmer.app.data.local.EligibilityStatus
import com.airdropfarmer.app.data.local.ExpenseCategory
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.AirdropReward
import com.airdropfarmer.app.data.local.entity.FarmingExpense
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.preferences.UserSettings
import com.airdropfarmer.app.data.repository.AirdropRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrackerUiState(
    val projects: List<AirdropProject> = emptyList(),
    val projectNames: Map<Long, String> = emptyMap(),
    val rewards: List<AirdropReward> = emptyList(),
    val expenses: List<FarmingExpense> = emptyList(),
    val totalRewardUsd: Double = 0.0,
    val totalExpenseUsd: Double = 0.0,
    val netProfitUsd: Double = 0.0,
    val eligibleCount: Int = 0,
    val gasTotal: Double = 0.0,
    val bridgeTotal: Double = 0.0,
    val swapTotal: Double = 0.0,
    val otherTotal: Double = 0.0,
    val settings: UserSettings = UserSettings()
)

@HiltViewModel
class TrackerViewModel @Inject constructor(
    private val repository: AirdropRepository,
    preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<TrackerUiState> = combine(
        repository.projects,
        repository.rewards,
        repository.expenses,
        preferencesRepository.settingsFlow
    ) { projects, rewards, expenses, settings ->
        val totalReward = rewards.sumOf { it.estimatedUsdValue }
        val totalExpense = expenses.sumOf { it.amountUsd }
        TrackerUiState(
            projects = projects,
            projectNames = projects.associate { it.id to it.name },
            rewards = rewards,
            expenses = expenses,
            totalRewardUsd = totalReward,
            totalExpenseUsd = totalExpense,
            netProfitUsd = totalReward - totalExpense,
            eligibleCount = rewards.count { it.eligibilityStatus == EligibilityStatus.ELIGIBLE },
            gasTotal = expenses.filter { it.category == ExpenseCategory.GAS }.sumOf { it.amountUsd },
            bridgeTotal = expenses.filter { it.category == ExpenseCategory.BRIDGE }.sumOf { it.amountUsd },
            swapTotal = expenses.filter { it.category == ExpenseCategory.SWAP }.sumOf { it.amountUsd },
            otherTotal = expenses.filter { it.category == ExpenseCategory.OTHER }.sumOf { it.amountUsd },
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrackerUiState()
    )

    fun saveReward(reward: AirdropReward) {
        viewModelScope.launch { repository.saveReward(reward) }
    }

    fun deleteReward(reward: AirdropReward) {
        viewModelScope.launch { repository.deleteReward(reward) }
    }

    fun saveExpense(expense: FarmingExpense) {
        viewModelScope.launch { repository.saveExpense(expense) }
    }

    fun deleteExpense(expense: FarmingExpense) {
        viewModelScope.launch { repository.deleteExpense(expense) }
    }
}
