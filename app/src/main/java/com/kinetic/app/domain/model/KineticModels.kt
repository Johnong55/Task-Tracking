package com.kinetic.app.domain.model

import java.time.LocalDate

enum class NodeType {
    MILESTONE,
    TASK_SESSION
}

enum class NodeStatus {
    LOCKED,
    UNLOCKED,
    COMPLETED
}

enum class AmbientSoundscape(val displayName: String, val subtitle: String) {
    OFF("SILENT", "Pure focus"),
    RAIN("MONSOON", "Filtered rainfall"),
    CLOCKWORK("ESCAPEMENT", "60 BPM mechanical tick"),
    BROWN_NOISE("DEEP DRIFT", "Low-frequency brown noise")
}

enum class RelicArchetype(val label: String) {
    OCTAHEDRON_PRISM("Octahedron Prism"),
    TORUS_REACTOR("Torus Reactor"),
    HEX_CIRCUIT("Hex Circuit"),
    CHRONO_ASTROLABE("Chrono Astrolabe"),
    QUANTUM_LATTICE("Quantum Lattice"),
    SOLAR_GYRO("Solar Gyro")
}

enum class RelicTier(val label: String) {
    FORGED("FORGED"),
    TEMPERED("TEMPERED"),
    RESONANT("RESONANT"),
    APEX("APEX")
}

enum class FlywheelTier(
    val label: String,
    val minRpm: Float,
    val multiplier: Float
) {
    IDLE("STANDBY", 0f, 1.00f),
    WARMING("IGNITING", 300f, 1.25f),
    CRUISING("CRUISING", 900f, 1.60f),
    OVERDRIVE("OVERDRIVE", 1500f, 2.00f),
    RESONANCE("RESONANCE", 2050f, 2.50f)
}

enum class VelocityStatus(val label: String) {
    AHEAD("AHEAD OF PACE"),
    ON_TRACK("ON TARGET"),
    BEHIND("BELOW VELOCITY")
}

data class LearningPlan(
    val id: Long = 0L,
    val title: String,
    val targetGoal: String,
    val accentHex: Long = 0xFFF5A623L,
    val deadline: LocalDate,
    val dailyBudgetMinutes: Int,
    val createdAtEpochMillis: Long,
    val isActive: Boolean = true
)

data class MilestoneNode(
    val id: Long = 0L,
    val planId: Long,
    val parentNodeId: Long? = null,
    val prerequisiteNodeId: Long? = null,
    val title: String,
    val description: String,
    val nodeType: NodeType,
    val status: NodeStatus,
    val orderIndex: Int,
    val estimatedMinutes: Int,
    val scheduledDate: LocalDate? = null,
    val completedAtEpochMillis: Long? = null,
    val mapX: Float,
    val mapY: Float
)

data class FocusSession(
    val id: Long = 0L,
    val planId: Long,
    val nodeId: Long? = null,
    val startedAtEpochMillis: Long,
    val endedAtEpochMillis: Long,
    val plannedDurationMinutes: Int,
    val actualDurationMinutes: Int,
    val soundscape: AmbientSoundscape,
    val flywheelRpmAfter: Float,
    val multiplierApplied: Float,
    val completedFullSession: Boolean
)

data class UnlockedRelic(
    val id: Long = 0L,
    val planId: Long,
    val milestoneNodeId: Long? = null,
    val title: String,
    val inscription: String,
    val archetype: RelicArchetype,
    val rarityTier: RelicTier,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val unlockedAtEpochMillis: Long,
    val rpmAtUnlock: Int
)

data class LearningPlanBundle(
    val plan: LearningPlan,
    val nodes: List<MilestoneNode>,
    val sessions: List<FocusSession>,
    val relics: List<UnlockedRelic>
) {
    val completedNodesCount: Int
        get() = nodes.count { it.status == NodeStatus.COMPLETED }

    val progressFraction: Float
        get() = if (nodes.isEmpty()) 0f else completedNodesCount.toFloat() / nodes.size.toFloat()

    val nextUnlockedNode: MilestoneNode?
        get() = nodes
            .filter { it.status == NodeStatus.UNLOCKED }
            .minByOrNull { it.orderIndex }
}

data class FlywheelState(
    val currentRpm: Float,
    val maxRpm: Float,
    val multiplier: Float,
    val tier: FlywheelTier,
    val rpmDeltaLastSession: Float,
    val inactiveDays: Int,
    val nextDayProjectedRpmIfSkipped: Float,
    val activeDaysLast14: Int
) {
    val normalizedLoad: Float
        get() = (currentRpm / maxRpm).coerceIn(0f, 1f)
}

data class DailyHeatmapCell(
    val date: LocalDate,
    val totalMinutes: Int,
    val intensityLevel: Int // 0..4 deterministic scale
)

data class HourlyProductivityBucket(
    val hourOfDay: Int, // 0..23
    val totalMinutes: Int,
    val sessionCount: Int,
    val normalizedHeight: Float
)

data class VelocityMetrics(
    val planTitle: String,
    val remainingMinutes: Int,
    val daysUntilDeadline: Long,
    val actualDailyMinutes: Float,
    val requiredDailyMinutes: Float,
    val velocityRatio: Float, // actual / required
    val status: VelocityStatus
)

data class AnalyticsSnapshot(
    val heatmapCells: List<DailyHeatmapCell>,
    val hourlyBuckets: List<HourlyProductivityBucket>,
    val peakHour: Int,
    val totalFocusMinutesAllTime: Int,
    val totalSessionsCount: Int,
    val averageSessionMinutes: Int,
    val velocityMetrics: VelocityMetrics?
)

data class QuickSplitPreviewItem(
    val nodeId: Long,
    val nodeTitle: String,
    val estimatedMinutes: Int,
    val assignedDate: LocalDate
)
