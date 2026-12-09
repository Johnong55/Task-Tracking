package com.kinetic.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val KineticDarkScheme = darkColorScheme(
    primary = KineticColors.AmberPrimary,
    onPrimary = KineticColors.Obsidian,
    primaryContainer = KineticColors.AmberGlow,
    onPrimaryContainer = KineticColors.AmberBright,
    secondary = KineticColors.CyanCompleted,
    onSecondary = KineticColors.Obsidian,
    secondaryContainer = KineticColors.CyanGlow,
    onSecondaryContainer = KineticColors.CyanCompleted,
    tertiary = KineticColors.CobaltInfo,
    background = KineticColors.Obsidian,
    onBackground = KineticColors.TextPrimary,
    surface = KineticColors.CharcoalSurface,
    onSurface = KineticColors.TextPrimary,
    surfaceVariant = KineticColors.ElevatedGlass,
    onSurfaceVariant = KineticColors.TextSecondary,
    outline = KineticColors.BlueprintBorder,
    outlineVariant = KineticColors.BlueprintGridLine,
    error = KineticColors.CrimsonWarn
)

@Composable
fun KineticTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KineticDarkScheme,
        typography = KineticTypography,
        content = content
    )
}
