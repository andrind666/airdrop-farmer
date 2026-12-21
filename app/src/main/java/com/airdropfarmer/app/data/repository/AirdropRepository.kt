package com.airdropfarmer.app.data.repository

import com.airdropfarmer.app.data.local.SeedData
import com.airdropfarmer.app.data.local.dao.AirdropProjectDao
import com.airdropfarmer.app.data.local.dao.AirdropRewardDao
import com.airdropfarmer.app.data.local.dao.CheckInHistoryDao
import com.airdropfarmer.app.data.local.dao.CheckInScheduleDao
import com.airdropfarmer.app.data.local.dao.FarmingExpenseDao
import com.airdropfarmer.app.data.local.dao.FarmingTaskDao
import com.airdropfarmer.app.data.local.dao.WalletMetadataDao
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.AirdropReward
import com.airdropfarmer.app.data.local.entity.CheckInHistory
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.data.local.entity.FarmingExpense
import com.airdropfarmer.app.data.local.entity.FarmingTask
import com.airdropfarmer.app.data.local.entity.WalletMetadata
import com.airdropfarmer.app.data.remote.PublicCryptoApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class LocalExportSnapshot(
    val exportedAtMillis: Long,
    val projects: List<AirdropProject>,
    val tasks: List<FarmingTask>,
    val schedules: List<CheckInSchedule>,
    val history: List<CheckInHistory>,
    val rewards: List<AirdropReward>,
    val expenses: List<FarmingExpense>,
    val wallets: List<WalletMetadata>
)

@Singleton
class AirdropRepository @Inject constructor(
    private val projectDao: AirdropProjectDao,
    private val taskDao: FarmingTaskDao,
    private val scheduleDao: CheckInScheduleDao,
    private val historyDao: CheckInHistoryDao,
    private val rewardDao: AirdropRewardDao,
    private val expenseDao: FarmingExpenseDao,
    private val walletDao: WalletMetadataDao,
    private val publicCryptoApi: PublicCryptoApi
) {
    val projects: Flow<List<AirdropProject>> = projectDao.observeAll()
    val tasks: Flow<List<FarmingTask>> = taskDao.observeAll()
    val schedules: Flow<List<CheckInSchedule>> = scheduleDao.observeAll()
    val history: Flow<List<CheckInHistory>> = historyDao.observeAll()
    val rewards: Flow<List<AirdropReward>> = rewardDao.observeAll()
    val expenses: Flow<List<FarmingExpense>> = expenseDao.observeAll()
    val wallets: Flow<List<WalletMetadata>> = walletDao.observeAll()

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun ensureSeededIfEmpty() {
        if (projectDao.count() == 0) {
            seedStarterData()
        }
    }

    suspend fun seedStarterData() {
        val now = System.currentTimeMillis()
        val projectIds = projectDao.insertAll(SeedData.sampleProjects(now))
        taskDao.insertAll(SeedData.sampleTasks(projectIds, now))
        scheduleDao.insertAll(SeedData.sampleSchedules(projectIds, now))
        val insertedSchedules = scheduleDao.observeAll().first()
        historyDao.insertAll(SeedData.sampleHistory(insertedSchedules.map { it.id }, projectIds, now))
        rewardDao.insertAll(SeedData.sampleRewards(projectIds, now))
        expenseDao.insertAll(SeedData.sampleExpenses(projectIds, now))
        walletDao.insertAll(SeedData.sampleWallets(now))
    }

    // Projects
    suspend fun saveProject(project: AirdropProject): Long =
        projectDao.insert(project.copy(updatedAtMillis = System.currentTimeMillis()))

    suspend fun updateProject(project: AirdropProject) =
        projectDao.update(project.copy(updatedAtMillis = System.currentTimeMillis()))

    suspend fun deleteProject(project: AirdropProject) = projectDao.delete(project)

    // Tasks
    suspend fun saveTask(task: FarmingTask): Long = taskDao.insert(task)
    suspend fun updateTask(task: FarmingTask) = taskDao.update(task)
    suspend fun deleteTask(task: FarmingTask) = taskDao.delete(task)

    // Check-in Schedules & History
    suspend fun saveSchedule(schedule: CheckInSchedule): Long = scheduleDao.insert(schedule)
    suspend fun updateSchedule(schedule: CheckInSchedule) = scheduleDao.update(schedule)
    suspend fun deleteSchedule(schedule: CheckInSchedule) = scheduleDao.delete(schedule)

    suspend fun completeCheckIn(schedule: CheckInSchedule, note: String = "") {
        val now = System.currentTimeMillis()
        val intervalMs = schedule.customIntervalHours.coerceAtLeast(1L) * 3_600_000L
        historyDao.insert(
            CheckInHistory(
                scheduleId = schedule.id,
                projectId = schedule.projectId,
                completedAtMillis = now,
                note = note.ifBlank { "Check-in completed manually" }
            )
        )
        scheduleDao.update(
            schedule.copy(
                lastCompletedMillis = now,
                nextDueMillis = now + intervalMs,
                streakCount = schedule.streakCount + 1
            )
        )
    }

    // Rewards
    suspend fun saveReward(reward: AirdropReward): Long = rewardDao.insert(reward)
    suspend fun updateReward(reward: AirdropReward) = rewardDao.update(reward)
    suspend fun deleteReward(reward: AirdropReward) = rewardDao.delete(reward)

    // Expenses
    suspend fun saveExpense(expense: FarmingExpense): Long = expenseDao.insert(expense)
    suspend fun updateExpense(expense: FarmingExpense) = expenseDao.update(expense)
    suspend fun deleteExpense(expense: FarmingExpense) = expenseDao.delete(expense)

    // Wallet Metadata (strictly non-secret public metadata only)
    suspend fun saveWallet(wallet: WalletMetadata): Long = walletDao.insert(wallet)
    suspend fun deleteWallet(wallet: WalletMetadata) = walletDao.delete(wallet)

    // Optional live reference market prices (gracefully fails offline)
    suspend fun fetchReferencePricesUsd(): Result<Map<String, Double>> = runCatching {
        val response = publicCryptoApi.getSimplePrices()
        buildMap {
            response["bitcoin"]?.get("usd")?.let { put("BTC", it) }
            response["ethereum"]?.get("usd")?.let { put("ETH", it) }
            response["solana"]?.get("usd")?.let { put("SOL", it) }
        }
    }

    // Local JSON export (no secrets ever stored)
    suspend fun exportSnapshotJson(): String {
        val snapshot = LocalExportSnapshot(
            exportedAtMillis = System.currentTimeMillis(),
            projects = projectDao.observeAll().first(),
            tasks = taskDao.observeAll().first(),
            schedules = scheduleDao.observeAll().first(),
            history = historyDao.observeAll().first(),
            rewards = rewardDao.observeAll().first(),
            expenses = expenseDao.observeAll().first(),
            wallets = walletDao.observeAll().first()
        )
        return json.encodeToString(snapshot)
    }

    suspend fun clearAllLocalData() {
        historyDao.deleteAll()
        scheduleDao.deleteAll()
        taskDao.deleteAll()
        rewardDao.deleteAll()
        expenseDao.deleteAll()
        walletDao.deleteAll()
        projectDao.deleteAll()
    }
}
