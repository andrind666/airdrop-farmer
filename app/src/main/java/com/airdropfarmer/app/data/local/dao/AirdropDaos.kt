package com.airdropfarmer.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.AirdropReward
import com.airdropfarmer.app.data.local.entity.CheckInHistory
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.data.local.entity.FarmingExpense
import com.airdropfarmer.app.data.local.entity.FarmingTask
import com.airdropfarmer.app.data.local.entity.WalletMetadata
import kotlinx.coroutines.flow.Flow

@Dao
interface AirdropProjectDao {
    @Query("SELECT * FROM airdrop_projects ORDER BY isFollowed DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<AirdropProject>>

    @Query("SELECT * FROM airdrop_projects WHERE id = :id")
    suspend fun getById(id: Long): AirdropProject?

    @Query("SELECT COUNT(*) FROM airdrop_projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: AirdropProject): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(projects: List<AirdropProject>): List<Long>

    @Update
    suspend fun update(project: AirdropProject)

    @Delete
    suspend fun delete(project: AirdropProject)

    @Query("DELETE FROM airdrop_projects")
    suspend fun deleteAll()
}

@Dao
interface FarmingTaskDao {
    @Query("SELECT * FROM farming_tasks ORDER BY status ASC, deadlineMillis ASC, id DESC")
    fun observeAll(): Flow<List<FarmingTask>>

    @Query("SELECT * FROM farming_tasks WHERE projectId = :projectId ORDER BY status ASC, id DESC")
    fun observeByProject(projectId: Long): Flow<List<FarmingTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: FarmingTask): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<FarmingTask>)

    @Update
    suspend fun update(task: FarmingTask)

    @Delete
    suspend fun delete(task: FarmingTask)

    @Query("DELETE FROM farming_tasks")
    suspend fun deleteAll()
}

@Dao
interface CheckInScheduleDao {
    @Query("SELECT * FROM check_in_schedules ORDER BY isEnabled DESC, nextDueMillis ASC")
    fun observeAll(): Flow<List<CheckInSchedule>>

    @Query("SELECT * FROM check_in_schedules WHERE id = :id")
    suspend fun getById(id: Long): CheckInSchedule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: CheckInSchedule): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(schedules: List<CheckInSchedule>)

    @Update
    suspend fun update(schedule: CheckInSchedule)

    @Delete
    suspend fun delete(schedule: CheckInSchedule)

    @Query("DELETE FROM check_in_schedules")
    suspend fun deleteAll()
}

@Dao
interface CheckInHistoryDao {
    @Query("SELECT * FROM check_in_history ORDER BY completedAtMillis DESC")
    fun observeAll(): Flow<List<CheckInHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CheckInHistory): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<CheckInHistory>)

    @Query("DELETE FROM check_in_history")
    suspend fun deleteAll()
}

@Dao
interface AirdropRewardDao {
    @Query("SELECT * FROM airdrop_rewards ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<AirdropReward>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reward: AirdropReward): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rewards: List<AirdropReward>)

    @Update
    suspend fun update(reward: AirdropReward)

    @Delete
    suspend fun delete(reward: AirdropReward)

    @Query("DELETE FROM airdrop_rewards")
    suspend fun deleteAll()
}

@Dao
interface FarmingExpenseDao {
    @Query("SELECT * FROM farming_expenses ORDER BY spentAtMillis DESC")
    fun observeAll(): Flow<List<FarmingExpense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: FarmingExpense): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<FarmingExpense>)

    @Update
    suspend fun update(expense: FarmingExpense)

    @Delete
    suspend fun delete(expense: FarmingExpense)

    @Query("DELETE FROM farming_expenses")
    suspend fun deleteAll()
}

@Dao
interface WalletMetadataDao {
    @Query("SELECT * FROM wallet_metadata ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<WalletMetadata>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(wallet: WalletMetadata): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(wallets: List<WalletMetadata>)

    @Update
    suspend fun update(wallet: WalletMetadata)

    @Delete
    suspend fun delete(wallet: WalletMetadata)

    @Query("DELETE FROM wallet_metadata")
    suspend fun deleteAll()
}
