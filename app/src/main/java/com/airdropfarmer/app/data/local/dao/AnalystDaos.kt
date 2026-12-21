package com.airdropfarmer.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.entity.AIProviderConfiguration
import com.airdropfarmer.app.data.local.entity.AnalystRecommendation
import com.airdropfarmer.app.data.local.entity.ProjectAnalysis
import com.airdropfarmer.app.data.local.entity.ProjectEvidence
import com.airdropfarmer.app.data.local.entity.ProjectScore
import com.airdropfarmer.app.data.local.entity.RiskFinding
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectAnalysisDao {
    @Query("SELECT * FROM project_analyses ORDER BY analyzedAtMillis DESC")
    fun observeAll(): Flow<List<ProjectAnalysis>>

    @Query("SELECT * FROM project_analyses WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ProjectAnalysis?>

    @Query("SELECT * FROM project_analyses WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProjectAnalysis?

    @Query("SELECT * FROM project_analyses WHERE subjectKey = :subjectKey ORDER BY analyzedAtMillis DESC")
    fun observeHistoryBySubject(subjectKey: String): Flow<List<ProjectAnalysis>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(analysis: ProjectAnalysis): Long

    @Delete
    suspend fun delete(analysis: ProjectAnalysis)
}

@Dao
interface ProjectEvidenceDao {
    @Query("SELECT * FROM project_evidence WHERE analysisId = :analysisId ORDER BY isVerifiedFact DESC, id ASC")
    fun observeByAnalysis(analysisId: Long): Flow<List<ProjectEvidence>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ProjectEvidence>)
}

@Dao
interface RiskFindingDao {
    @Query("SELECT * FROM risk_findings WHERE analysisId = :analysisId ORDER BY id ASC")
    fun observeByAnalysis(analysisId: Long): Flow<List<RiskFinding>>

    @Query("SELECT * FROM risk_findings ORDER BY id DESC")
    fun observeAll(): Flow<List<RiskFinding>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RiskFinding>)
}

@Dao
interface ProjectScoreDao {
    @Query("SELECT * FROM project_scores WHERE analysisId = :analysisId ORDER BY id ASC")
    fun observeByAnalysis(analysisId: Long): Flow<List<ProjectScore>>

    @Query("SELECT * FROM project_scores")
    fun observeAll(): Flow<List<ProjectScore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ProjectScore>)
}

@Dao
interface AnalystRecommendationDao {
    @Query("SELECT * FROM analyst_recommendations WHERE analysisId = :analysisId LIMIT 1")
    fun observeByAnalysis(analysisId: Long): Flow<AnalystRecommendation?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rec: AnalystRecommendation): Long
}

@Dao
interface AIProviderConfigDao {
    @Query("SELECT * FROM ai_provider_configs ORDER BY providerType ASC")
    fun observeAll(): Flow<List<AIProviderConfiguration>>

    @Query("SELECT * FROM ai_provider_configs WHERE providerType = :type LIMIT 1")
    suspend fun getByType(type: AIProviderType): AIProviderConfiguration?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(configs: List<AIProviderConfiguration>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: AIProviderConfiguration)

    @Update
    suspend fun update(config: AIProviderConfiguration)
}
