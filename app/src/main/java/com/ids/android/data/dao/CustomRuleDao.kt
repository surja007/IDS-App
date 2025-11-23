package com.ids.android.data.dao

import androidx.room.*
import com.ids.android.data.entities.CustomRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomRuleDao {
    @Query("SELECT * FROM custom_rules ORDER BY createdAt DESC")
    fun getAllRules(): Flow<List<CustomRuleEntity>>
    
    @Query("SELECT * FROM custom_rules WHERE enabled = 1 ORDER BY createdAt DESC")
    fun getEnabledRules(): Flow<List<CustomRuleEntity>>
    
    @Query("SELECT * FROM custom_rules WHERE id = :ruleId")
    suspend fun getRule(ruleId: String): CustomRuleEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: CustomRuleEntity)
    
    @Update
    suspend fun updateRule(rule: CustomRuleEntity)
    
    @Delete
    suspend fun deleteRule(rule: CustomRuleEntity)
    
    @Query("UPDATE custom_rules SET enabled = :enabled WHERE id = :ruleId")
    suspend fun setRuleEnabled(ruleId: String, enabled: Boolean)
    
    @Query("UPDATE custom_rules SET matchCount = matchCount + 1 WHERE id = :ruleId")
    suspend fun incrementMatchCount(ruleId: String)
    
    @Query("DELETE FROM custom_rules")
    suspend fun deleteAllRules()
}
