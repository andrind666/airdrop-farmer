package com.airdropfarmer.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface ScannerSourceDao {
    @Query("SELECT * FROM scanner_sources ORDER BY platform ASC")
    fun observeAll(): Flow<List<ScannerSourceConfig>>

    @Query("SELECT * FROM scanner_sources WHERE platform = :platform LIMIT 1")
    suspend fun getByPlatform(platform: SourcePlatform): ScannerSourceConfig?

    @Query("SELECT COUNT(*) FROM scanner_sources")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(source: ScannerSourceConfig)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(sources: List<ScannerSourceConfig>)

    @Update
    suspend fun update(source: ScannerSourceConfig)
}

@Dao
interface ScannedDiscoveryDao {
    @Query("SELECT * FROM scanned_discoveries ORDER BY discoveryDateMillis DESC")
    fun observeAll(): Flow<List<ScannedDiscovery>>

    @Query("SELECT * FROM scanned_discoveries")
    suspend fun getAllOnce(): List<ScannedDiscovery>

    @Query("SELECT * FROM scanned_discoveries WHERE dedupeKey = :dedupeKey LIMIT 1")
    suspend fun getByDedupeKey(dedupeKey: String): ScannedDiscovery?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(discovery: ScannedDiscovery): Long

    @Update
    suspend fun update(discovery: ScannedDiscovery)

    @Delete
    suspend fun delete(discovery: ScannedDiscovery)

    @Query("UPDATE scanned_discoveries SET isNew = 0 WHERE id = :id")
    suspend fun markSeen(id: Long)

    @Query("UPDATE scanned_discoveries SET addedToFarmingProjectId = :projectId, isNew = 0 WHERE id = :discoveryId")
    suspend fun markAddedToFarming(discoveryId: Long, projectId: Long)

    @Query("DELETE FROM scanned_discoveries")
    suspend fun deleteAll()
}
