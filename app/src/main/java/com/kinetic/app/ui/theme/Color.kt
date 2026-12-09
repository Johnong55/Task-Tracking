package com.kinetic.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Quiet, neutral matte palette inspired by Braun industrial design, paper & graphite.
 * Zero neon glows, zero harsh cyberpunk saturation.
 */
object KineticColors {
    // Neutral Matte Charcoal & Stone Surfaces
    val Obsidian = Color(0xFF121213)          // App canvas background
    val CharcoalSurface = Color(0xFF1B1B1D)   // Primary card surface
    val ElevatedGlass = Color(0xFF242427)     // Elevated surface / active tile
    val GlassHighlight = Color(0xFF2D2D31)    // Subtle pressed / hover state

    // Clean Hairline Dividers
    val BlueprintBorder = Color(0xFF2C2C30)
    val BlueprintGridLine = Color(0xFF1E1E21)
    val BlueprintCrosshair = Color(0xFF3A3A40)

    // Restrained Neutral & Earthy Accents
    val PrimaryIvory = Color(0xFFECEAE4)      // Primary crisp button / active indicator
    val AmberPrimary = Color(0xFFC8A97E)      // Muted warm sand / brushed brass (focus accent)
    val AmberBright = Color(0xFFDCC39E)       // Soft sand highlight
    val AmberGlow = Color(0x1FC8A97E)

    val CyanCompleted = Color(0xFF7FA38B)     // Calm desaturated sage green (completed)
    val EmeraldCompleted = Color(0xFF6A8E76)  // Deeper sage
    val CyanGlow = Color(0x1F7FA38B)

    // Neutral Ink & Disabled Tones
    val SlateLocked = Color(0xFF45454B)
    val SlateLockedFill = Color(0xFF202023)
    val TextPrimary = Color(0xFFF2F1EE)       // Warm off-white ink
    val TextSecondary = Color(0xFFA0A0A6)     // Calm medium gray
    val TextMuted = Color(0xFF6B6B72)         // Subtle caption gray

    // Understated Semantic Status
    val CrimsonWarn = Color(0xFFC4786E)       // Muted terracotta
    val CobaltInfo = Color(0xFF8C9EB0)        // Muted steel slate
}
