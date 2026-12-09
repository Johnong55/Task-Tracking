package com.kinetic.app.domain.engine

import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.domain.model.RelicArchetype
import com.kinetic.app.domain.model.RelicTier
import com.kinetic.app.domain.model.UnlockedRelic

/**
 * Deterministic rule-based forging engine that mints collectible geometric 3D Relics
 * when major Milestones are conquered.
 */
object RelicUnlockEngine {

    private val palettePairs = listOf(
        0xFFF5A623L to 0xFF00E5C3L, // Amber -> Cyan
        0xFF00E5C3L to 0xFF38BDF8L, // Emerald Cyan -> Electric Ice
        0xFFFFB830L to 0xFFFF6B4AL, // Solar Gold -> Ember Copper
        0xFF10B981L to 0xFFA3E635L, // Emerald -> Volt Lime
        0xFF60A5FAL to 0xFFC084FCL, // Blueprint Cobalt -> Ultraviolet
        0xFFF59E0BL to 0xFFE2E8F0L  // Machined Brass -> Titanium
    )

    fun evaluateMilestoneUnlock(
        completedNode: MilestoneNode,
        planTitle: String,
        currentRpm: Float,
        alreadyUnlockedNodeIds: Set<Long>,
        nowMillis: Long = System.currentTimeMillis()
    ): UnlockedRelic? {
        if (completedNode.nodeType != NodeType.MILESTONE) return null
        if (completedNode.id in alreadyUnlockedNodeIds) return null

        val archetypes = RelicArchetype.entries
        val seedIndex = (completedNode.orderIndex + completedNode.planId.toInt()).coerceAtLeast(0)
        val archetype = archetypes[seedIndex % archetypes.size]
        val (primaryHex, secondaryHex) = palettePairs[seedIndex % palettePairs.size]

        val tier = when {
            currentRpm >= 1950f -> RelicTier.APEX
            currentRpm >= 1300f -> RelicTier.RESONANT
            currentRpm >= 650f -> RelicTier.TEMPERED
            else -> RelicTier.FORGED
        }

        val inscription = "MILESTONE #${completedNode.orderIndex + 1} · $planTitle · ${currentRpm.toInt()} RPM"

        return UnlockedRelic(
            planId = completedNode.planId,
            milestoneNodeId = completedNode.id,
            title = completedNode.title.uppercase(),
            inscription = inscription,
            archetype = archetype,
            rarityTier = tier,
            primaryColorHex = primaryHex,
            secondaryColorHex = secondaryHex,
            unlockedAtEpochMillis = nowMillis,
            rpmAtUnlock = currentRpm.toInt()
        )
    }
}
