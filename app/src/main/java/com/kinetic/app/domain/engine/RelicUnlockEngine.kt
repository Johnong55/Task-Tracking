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
        0xFFC8A97EL to 0xFFD4D2CCL, // Brushed Brass -> Titanium
        0xFF7FA38BL to 0xFFB8C0BAL, // Muted Sage -> Silver
        0xFFA8A29EL to 0xFFE5E4DF, // Warm Stone -> Ivory
        0xFF8C9EB0L to 0xFFC5CDD5L, // Slate Steel -> Frost
        0xFFB59F84L to 0xFF8E8D8AL, // Sand -> Graphite
        0xFFC4B7A6L to 0xFF9EA8A0L  // Linen -> Soft Sage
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

        val inscription = "$planTitle · Milestone ${completedNode.orderIndex + 1}"

        return UnlockedRelic(
            planId = completedNode.planId,
            milestoneNodeId = completedNode.id,
            title = completedNode.title,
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
