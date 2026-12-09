package com.kinetic.app.data.local

import com.kinetic.app.data.local.entity.FocusSessionEntity
import com.kinetic.app.data.local.entity.LearningPlanEntity
import com.kinetic.app.data.local.entity.MilestoneNodeEntity
import com.kinetic.app.data.local.entity.UnlockedRelicEntity
import com.kinetic.app.domain.model.AmbientSoundscape
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.domain.model.RelicArchetype
import com.kinetic.app.domain.model.RelicTier
import java.time.LocalDate
import java.time.ZoneId

/**
 * Deterministic initial blueprint seed so KINETIC opens with a rich spatial constellation,
 * active Momentum Flywheel history, populated heatmap, and forged 3D relics.
 */
object KineticSeedData {

    suspend fun populate(db: KineticDatabase) {
        val planDao = db.learningPlanDao()
        if (planDao.countPlans() > 0) return

        val nodeDao = db.milestoneNodeDao()
        val sessionDao = db.focusSessionDao()
        val relicDao = db.unlockedRelicDao()

        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()

        // Plan 1: Active Flagship Curriculum
        val planId = planDao.insertPlan(
            LearningPlanEntity(
                title = "ANDROID SYSTEMS ARCHITECTURE",
                targetGoal = "Master Kotlin Concurrency, Compose Internals & Offline-First Architecture",
                accentHex = 0xFFF5A623L,
                deadlineEpochDay = today.plusDays(24).toEpochDay(),
                dailyBudgetMinutes = 75,
                createdAtEpochMillis = nowMillis - 18L * 86_400_000L,
                isActive = true
            )
        )

        // Spatial Constellation Graph (10 interconnected nodes with branching sub-tasks)
        val n1 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                title = "Coroutines Core",
                description = "Structured concurrency, Dispatchers, Job hierarchies, and cancellation semantics.",
                nodeType = NodeType.MILESTONE,
                status = NodeStatus.COMPLETED,
                orderIndex = 0,
                estimatedMinutes = 45,
                scheduledDateEpochDay = today.minusDays(12).toEpochDay(),
                completedAtEpochMillis = nowMillis - 12L * 86_400_000L,
                mapX = 160f,
                mapY = 260f
            )
        )

        val n2 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                parentNodeId = n1,
                prerequisiteNodeId = n1,
                title = "Cold Flow Operators",
                description = "Build deterministic stream pipelines with flatMapLatest, combine, and conflate.",
                nodeType = NodeType.TASK_SESSION,
                status = NodeStatus.COMPLETED,
                orderIndex = 1,
                estimatedMinutes = 35,
                scheduledDateEpochDay = today.minusDays(9).toEpochDay(),
                completedAtEpochMillis = nowMillis - 9L * 86_400_000L,
                mapX = 390f,
                mapY = 140f
            )
        )

        val n3 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                parentNodeId = n1,
                prerequisiteNodeId = n1,
                title = "StateFlow & SharedFlow",
                description = "Hot state containers, replay caches, and lifecycle-aware UI collection.",
                nodeType = NodeType.TASK_SESSION,
                status = NodeStatus.COMPLETED,
                orderIndex = 2,
                estimatedMinutes = 30,
                scheduledDateEpochDay = today.minusDays(7).toEpochDay(),
                completedAtEpochMillis = nowMillis - 7L * 86_400_000L,
                mapX = 390f,
                mapY = 385f
            )
        )

        val n4 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                prerequisiteNodeId = n2,
                title = "Compose Runtime & Canvas",
                description = "Snapshot state system, custom Layout phases, and 120Hz frame-independent Canvas drawing.",
                nodeType = NodeType.MILESTONE,
                status = NodeStatus.COMPLETED,
                orderIndex = 3,
                estimatedMinutes = 60,
                scheduledDateEpochDay = today.minusDays(3).toEpochDay(),
                completedAtEpochMillis = nowMillis - 3L * 86_400_000L,
                mapX = 650f,
                mapY = 250f
            )
        )

        val n5 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                parentNodeId = n4,
                prerequisiteNodeId = n4,
                title = "Pointer Input & Gestures",
                description = "Multi-touch transform math, velocity trackers, and tactile haptic detents.",
                nodeType = NodeType.TASK_SESSION,
                status = NodeStatus.UNLOCKED,
                orderIndex = 4,
                estimatedMinutes = 45,
                scheduledDateEpochDay = today.toEpochDay(),
                mapX = 910f,
                mapY = 135f
            )
        )

        val n6 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                parentNodeId = n4,
                prerequisiteNodeId = n4,
                title = "Room Relations & Indexes",
                description = "Foreign key cascades, transactional queries, and offline-first schema migrations.",
                nodeType = NodeType.TASK_SESSION,
                status = NodeStatus.UNLOCKED,
                orderIndex = 5,
                estimatedMinutes = 40,
                scheduledDateEpochDay = today.plusDays(1).toEpochDay(),
                mapX = 910f,
                mapY = 390f
            )
        )

        val n7 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                prerequisiteNodeId = n5,
                title = "Hardware Sensors & Audio",
                description = "Low-pass gyroscope filtering, VibrationEffect envelopes, and SoundPool pipelines.",
                nodeType = NodeType.MILESTONE,
                status = NodeStatus.LOCKED,
                orderIndex = 6,
                estimatedMinutes = 60,
                scheduledDateEpochDay = today.plusDays(4).toEpochDay(),
                mapX = 1180f,
                mapY = 250f
            )
        )

        val n8 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                parentNodeId = n7,
                prerequisiteNodeId = n7,
                title = "Glance App Widgets",
                description = "Reactive home-screen telemetry surfaces and single-tap deep links.",
                nodeType = NodeType.TASK_SESSION,
                status = NodeStatus.LOCKED,
                orderIndex = 7,
                estimatedMinutes = 35,
                scheduledDateEpochDay = today.plusDays(7).toEpochDay(),
                mapX = 1430f,
                mapY = 155f
            )
        )

        val n9 = nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                parentNodeId = n7,
                prerequisiteNodeId = n6,
                title = "Baseline Profiles & Perf",
                description = "Macrobenchmark startup profiling and zero-jank frame pacing.",
                nodeType = NodeType.TASK_SESSION,
                status = NodeStatus.LOCKED,
                orderIndex = 8,
                estimatedMinutes = 45,
                scheduledDateEpochDay = today.plusDays(9).toEpochDay(),
                mapX = 1430f,
                mapY = 375f
            )
        )

        nodeDao.insertNode(
            MilestoneNodeEntity(
                planId = planId,
                prerequisiteNodeId = n8,
                title = "Capstone Release Audit",
                description = "Full deterministic verification, R8 shrinking, and architecture sign-off.",
                nodeType = NodeType.MILESTONE,
                status = NodeStatus.LOCKED,
                orderIndex = 9,
                estimatedMinutes = 90,
                scheduledDateEpochDay = today.plusDays(14).toEpochDay(),
                mapX = 1710f,
                mapY = 260f
            )
        )

        // Realistic historical focus sessions across recent 3 weeks for rich Flywheel & Analytics
        data class SeedSessionSpec(
            val daysAgo: Long,
            val hourOfDay: Int,
            val minutes: Int,
            val nodeId: Long,
            val soundscape: AmbientSoundscape
        )

        val specs = listOf(
            SeedSessionSpec(26, 9, 45, n1, AmbientSoundscape.BROWN_NOISE),
            SeedSessionSpec(24, 20, 30, n1, AmbientSoundscape.RAIN),
            SeedSessionSpec(21, 8, 50, n1, AmbientSoundscape.CLOCKWORK),
            SeedSessionSpec(19, 9, 45, n1, AmbientSoundscape.BROWN_NOISE),
            SeedSessionSpec(16, 21, 35, n2, AmbientSoundscape.RAIN),
            SeedSessionSpec(15, 9, 60, n2, AmbientSoundscape.CLOCKWORK),
            SeedSessionSpec(13, 10, 40, n2, AmbientSoundscape.BROWN_NOISE),
            SeedSessionSpec(12, 9, 45, n1, AmbientSoundscape.CLOCKWORK),
            SeedSessionSpec(10, 20, 50, n3, AmbientSoundscape.RAIN),
            SeedSessionSpec(9, 8, 35, n2, AmbientSoundscape.BROWN_NOISE),
            SeedSessionSpec(7, 9, 55, n3, AmbientSoundscape.CLOCKWORK),
            SeedSessionSpec(6, 21, 45, n4, AmbientSoundscape.RAIN),
            SeedSessionSpec(4, 9, 60, n4, AmbientSoundscape.BROWN_NOISE),
            SeedSessionSpec(3, 10, 75, n4, AmbientSoundscape.CLOCKWORK),
            SeedSessionSpec(2, 9, 45, n5, AmbientSoundscape.RAIN),
            SeedSessionSpec(1, 20, 50, n5, AmbientSoundscape.BROWN_NOISE),
            SeedSessionSpec(0, 9, 45, n5, AmbientSoundscape.CLOCKWORK)
        )

        val sessionEntities = specs.mapIndexed { idx, spec ->
            val startMillis = today.minusDays(spec.daysAgo)
                .atTime(spec.hourOfDay, 15)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
            val endMillis = startMillis + spec.minutes * 60_000L
            FocusSessionEntity(
                planId = planId,
                nodeId = spec.nodeId,
                startedAtEpochMillis = startMillis,
                endedAtEpochMillis = endMillis,
                plannedDurationMinutes = spec.minutes,
                actualDurationMinutes = spec.minutes,
                soundscape = spec.soundscape,
                flywheelRpmAfter = (420f + idx * 75f).coerceAtMost(1950f),
                multiplierApplied = (1.15f + idx * 0.06f).coerceAtMost(2.20f),
                completedFullSession = true
            )
        }
        sessionDao.insertSessions(sessionEntities)

        // Two forged 3D Relics from completed Milestones so user can tilt them right away
        relicDao.insertRelics(
            listOf(
                UnlockedRelicEntity(
                    planId = planId,
                    milestoneNodeId = n1,
                    title = "COROUTINES CORE",
                    inscription = "MILESTONE #1 · ANDROID SYSTEMS ARCHITECTURE · 1180 RPM",
                    archetype = RelicArchetype.OCTAHEDRON_PRISM,
                    rarityTier = RelicTier.TEMPERED,
                    primaryColorHex = 0xFFF5A623L,
                    secondaryColorHex = 0xFF00E5C3L,
                    unlockedAtEpochMillis = nowMillis - 12L * 86_400_000L,
                    rpmAtUnlock = 1180
                ),
                UnlockedRelicEntity(
                    planId = planId,
                    milestoneNodeId = n4,
                    title = "COMPOSE RUNTIME & CANVAS",
                    inscription = "MILESTONE #4 · ANDROID SYSTEMS ARCHITECTURE · 1640 RPM",
                    archetype = RelicArchetype.CHRONO_ASTROLABE,
                    rarityTier = RelicTier.RESONANT,
                    primaryColorHex = 0xFF00E5C3L,
                    secondaryColorHex = 0xFF38BDF8L,
                    unlockedAtEpochMillis = nowMillis - 3L * 86_400_000L,
                    rpmAtUnlock = 1640
                )
            )
        )
    }
}
