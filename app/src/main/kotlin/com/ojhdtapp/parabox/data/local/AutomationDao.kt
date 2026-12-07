package com.ojhdtapp.parabox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ojhdtapp.parabox.data.local.entity.AutomationLogEntity
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationDao {
    // --- Rules ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AutomationRuleEntity)

    @Query("SELECT * FROM automation_rule_entity ORDER BY createdAt DESC, ruleId ASC")
    fun observeAllRules(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rule_entity WHERE enabled = 1 ORDER BY createdAt ASC, ruleId ASC")
    suspend fun getEnabledRules(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_rule_entity WHERE ruleId = :ruleId LIMIT 1")
    suspend fun getRuleById(ruleId: String): AutomationRuleEntity?

    @Query("UPDATE automation_rule_entity SET enabled = :enabled, updatedAt = :updatedAt WHERE ruleId = :ruleId")
    suspend fun setRuleEnabled(ruleId: String, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM automation_rule_entity WHERE ruleId = :ruleId")
    suspend fun deleteRule(ruleId: String)

    // --- Execution Logs ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: AutomationLogEntity)

    @Query("SELECT * FROM automation_log_entity ORDER BY triggeredAt DESC, logId ASC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 200): Flow<List<AutomationLogEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM automation_log_entity WHERE ruleId = :ruleId AND messageId = :messageId AND elementIndex = :elementIndex)")
    suspend fun existsLogForRuleAndElement(ruleId: String, messageId: Long, elementIndex: Int): Boolean

    @Query(
        """
        UPDATE automation_log_entity
        SET status = :status,
            downloadTaskId = COALESCE(:downloadTaskId, downloadTaskId),
            uploadTaskId = COALESCE(:uploadTaskId, uploadTaskId),
            detailMessage = :detailMessage,
            finishedAt = :finishedAt
        WHERE logId = :logId
        """
    )
    suspend fun updateLogResult(
        logId: String,
        status: Int,
        downloadTaskId: String? = null,
        uploadTaskId: String? = null,
        detailMessage: String? = null,
        finishedAt: Long? = System.currentTimeMillis(),
    )

    @Query("DELETE FROM automation_log_entity")
    suspend fun clearAllLogs()

    @Query(
        """
        DELETE FROM automation_log_entity
        WHERE logId NOT IN (
            SELECT logId FROM automation_log_entity ORDER BY triggeredAt DESC LIMIT :keepCount
        )
        """
    )
    suspend fun trimOldLogs(keepCount: Int = 500)
}
