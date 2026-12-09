package com.kinetic.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.kinetic.app.data.local.entity.FocusSessionEntity
import com.kinetic.app.data.local.entity.LearningPlanEntity
import com.kinetic.app.data.local.entity.LearningPlanWithDetails
import com.kinetic.app.data.local.entity.MilestoneNodeEntity
import com.kinetic.app.data.local.entity.MilestoneWithSessions
import com.kinetic.app.data.local.entity.UnlockedRelicEntity
import com.kinetic.app.domain.model.NodeStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface LearningPlanDao {
    @Transaction
    @Query("SELECT * FROM learning_plans ORDER BY is_active DESC, created_at_epoch_millis DESC")
    fun observeAllPlansWithDetails(): Flow<List<LearningPlanWithDetails>>

    @Transaction
    @Query("SELECT * FROM learning_plans WHERE id = :planId")
    fun observePlanWithDetails(planId: Long): Flow<LearningPlanWithDetails?>

    @Transaction
    @Query("SELECT * FROM learning_plans ORDER BY is_active DESC, created_at_epoch_millis DESC")
    suspend fun getAllPlansWithDetails(): List<LearningPlanWithDetails>

    @Query("SELECT COUNT(*) FROM learning_plans")
    suspend fun countPlans(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: LearningPlanEntity): Long

    @Query("UPDATE learning_plans SET is_active = CASE WHEN id = :planId THEN 1 ELSE 0 END")
    suspend fun setActivePlan(planId: Long)
}

@Dao
interface MilestoneNodeDao {
    @Query("SELECT * FROM milestone_nodes WHERE id = :nodeId")
    suspend fun getNodeById(nodeId: Long): MilestoneNodeEntity?

    @Query("SELECT * FROM milestone_nodes WHERE plan_id = :planId ORDER BY order_index ASC")
    suspend fun getNodesForPlan(planId: Long): List<MilestoneNodeEntity>

    @Transaction
    @Query("SELECT * FROM milestone_nodes WHERE id = :nodeId")
    suspend fun getNodeWithSessions(nodeId: Long): MilestoneWithSessions?

    @Query("SELECT * FROM milestone_nodes WHERE prerequisite_node_id = :prerequisiteId")
    suspend fun getDependentNodes(prerequisiteId: Long): List<MilestoneNodeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNode(node: MilestoneNodeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNodes(nodes: List<MilestoneNodeEntity>): List<Long>

    @Update
    suspend fun updateNode(node: MilestoneNodeEntity)

    @Query("UPDATE milestone_nodes SET status = :status, completed_at_epoch_millis = :completedAt WHERE id = :nodeId")
    suspend fun updateNodeStatus(nodeId: Long, status: NodeStatus, completedAt: Long?)

    @Query("UPDATE milestone_nodes SET scheduled_date_epoch_day = :epochDay WHERE id = :nodeId")
    suspend fun updateScheduledDate(nodeId: Long, epochDay: Long)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY started_at_epoch_millis DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY started_at_epoch_millis DESC")
    suspend fun getAllSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<FocusSessionEntity>)
}

@Dao
interface UnlockedRelicDao {
    @Query("SELECT * FROM unlocked_relics ORDER BY unlocked_at_epoch_millis DESC")
    fun observeAllRelics(): Flow<List<UnlockedRelicEntity>>

    @Query("SELECT milestone_node_id FROM unlocked_relics WHERE milestone_node_id IS NOT NULL")
    suspend fun getUnlockedMilestoneIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelic(relic: UnlockedRelicEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelics(relics: List<UnlockedRelicEntity>)
}
