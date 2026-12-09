package com.kinetic.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.kinetic.app.domain.model.AmbientSoundscape
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.domain.model.RelicArchetype
import com.kinetic.app.domain.model.RelicTier

/**
 * Top-level curriculum blueprint containing target goal, deadline, and daily study budget.
 */
@Entity(tableName = "learning_plans")
data class LearningPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    @ColumnInfo(name = "target_goal")
    val targetGoal: String,
    @ColumnInfo(name = "accent_hex")
    val accentHex: Long,
    @ColumnInfo(name = "deadline_epoch_day")
    val deadlineEpochDay: Long,
    @ColumnInfo(name = "daily_budget_minutes")
    val dailyBudgetMinutes: Int,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean
)

/**
 * Node inside a 2D Spatial Constellation / Circuit Roadmap.
 * Supports both major [NodeType.MILESTONE] hubs and daily [NodeType.TASK_SESSION] sub-nodes,
 * connected via [prerequisiteNodeId] edges for Bézier pulse animations.
 */
@Entity(
    tableName = "milestone_nodes",
    foreignKeys = [
        ForeignKey(
            entity = LearningPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MilestoneNodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_node_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = MilestoneNodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["prerequisite_node_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["plan_id"]),
        Index(value = ["parent_node_id"]),
        Index(value = ["prerequisite_node_id"])
    ]
)
data class MilestoneNodeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "plan_id")
    val planId: Long,
    @ColumnInfo(name = "parent_node_id")
    val parentNodeId: Long? = null,
    @ColumnInfo(name = "prerequisite_node_id")
    val prerequisiteNodeId: Long? = null,
    val title: String,
    val description: String,
    @ColumnInfo(name = "node_type")
    val nodeType: NodeType,
    val status: NodeStatus,
    @ColumnInfo(name = "order_index")
    val orderIndex: Int,
    @ColumnInfo(name = "estimated_minutes")
    val estimatedMinutes: Int,
    @ColumnInfo(name = "scheduled_date_epoch_day")
    val scheduledDateEpochDay: Long? = null,
    @ColumnInfo(name = "completed_at_epoch_millis")
    val completedAtEpochMillis: Long? = null,
    @ColumnInfo(name = "map_x")
    val mapX: Float,
    @ColumnInfo(name = "map_y")
    val mapY: Float
)

/**
 * Completed or partial deep-focus study session powering the Momentum Flywheel,
 * activity heatmap, and peak circadian hour analytics.
 */
@Entity(
    tableName = "focus_sessions",
    foreignKeys = [
        ForeignKey(
            entity = LearningPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MilestoneNodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["node_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["plan_id"]),
        Index(value = ["node_id"]),
        Index(value = ["started_at_epoch_millis"])
    ]
)
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "plan_id")
    val planId: Long,
    @ColumnInfo(name = "node_id")
    val nodeId: Long? = null,
    @ColumnInfo(name = "started_at_epoch_millis")
    val startedAtEpochMillis: Long,
    @ColumnInfo(name = "ended_at_epoch_millis")
    val endedAtEpochMillis: Long,
    @ColumnInfo(name = "planned_duration_minutes")
    val plannedDurationMinutes: Int,
    @ColumnInfo(name = "actual_duration_minutes")
    val actualDurationMinutes: Int,
    val soundscape: AmbientSoundscape,
    @ColumnInfo(name = "flywheel_rpm_after")
    val flywheelRpmAfter: Float,
    @ColumnInfo(name = "multiplier_applied")
    val multiplierApplied: Float,
    @ColumnInfo(name = "completed_full_session")
    val completedFullSession: Boolean
)

/**
 * Collectible geometric 3D artifact forged when conquering a major Milestone node.
 */
@Entity(
    tableName = "unlocked_relics",
    foreignKeys = [
        ForeignKey(
            entity = LearningPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MilestoneNodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["milestone_node_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["plan_id"]),
        Index(value = ["milestone_node_id"])
    ]
)
data class UnlockedRelicEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "plan_id")
    val planId: Long,
    @ColumnInfo(name = "milestone_node_id")
    val milestoneNodeId: Long? = null,
    val title: String,
    val inscription: String,
    val archetype: RelicArchetype,
    @ColumnInfo(name = "rarity_tier")
    val rarityTier: RelicTier,
    @ColumnInfo(name = "primary_color_hex")
    val primaryColorHex: Long,
    @ColumnInfo(name = "secondary_color_hex")
    val secondaryColorHex: Long,
    @ColumnInfo(name = "unlocked_at_epoch_millis")
    val unlockedAtEpochMillis: Long,
    @ColumnInfo(name = "rpm_at_unlock")
    val rpmAtUnlock: Int
)

/**
 * One-to-many Room relation aggregating a LearningPlan with its spatial nodes,
 * focus session history, and forged 3D relics.
 */
data class LearningPlanWithDetails(
    @Embedded
    val plan: LearningPlanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "plan_id"
    )
    val nodes: List<MilestoneNodeEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "plan_id"
    )
    val sessions: List<FocusSessionEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "plan_id"
    )
    val relics: List<UnlockedRelicEntity>
)

/**
 * One-to-many Room relation linking a MilestoneNode with every FocusSession logged against it.
 */
data class MilestoneWithSessions(
    @Embedded
    val node: MilestoneNodeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "node_id"
    )
    val sessions: List<FocusSessionEntity>
)
