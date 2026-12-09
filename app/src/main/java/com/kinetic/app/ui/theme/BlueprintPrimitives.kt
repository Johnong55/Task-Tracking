package com.kinetic.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Calm solid matte backdrop — eliminates distracting gridlines and visual noise.
 */
@Composable
fun BlueprintGridBackdrop(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KineticColors.Obsidian)
    )
}

/**
 * Clean neutral matte card surface with crisp 1dp border and generous breathing room.
 */
@Composable
fun BlueprintPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = KineticColors.BlueprintBorder,
    backgroundColor: Color = KineticColors.CharcoalSurface,
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Subtle neutral status pill.
 */
@Composable
fun KineticTelemetryTag(
    text: String,
    accentColor: Color = KineticColors.TextSecondary,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(accentColor.copy(alpha = 0.13f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor
        )
    }
}

/**
 * High-contrast neutral primary CTA button (ivory fill, dark ink) or quiet secondary outline button.
 */
@Composable
fun KineticTactileButton(
    label: String,
    primary: Boolean = true,
    accentColor: Color = KineticColors.PrimaryIvory,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        !enabled -> KineticColors.SlateLockedFill
        primary -> accentColor
        else -> KineticColors.ElevatedGlass
    }
    val borderColor = when {
        !enabled -> KineticColors.BlueprintBorder
        primary -> Color.Transparent
        else -> KineticColors.BlueprintBorder
    }
    val textColor = when {
        !enabled -> KineticColors.TextMuted
        primary -> KineticColors.Obsidian
        else -> KineticColors.TextPrimary
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = textColor
        )
    }
}

/**
 * Clean 2-way or N-way segmented tab switch (e.g., List / Map, Ring / Hourglass).
 */
@Composable
fun KineticSegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val containerShape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(containerShape)
            .background(KineticColors.CharcoalSurface)
            .border(1.dp, KineticColors.BlueprintBorder, containerShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { idx, title ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) KineticColors.ElevatedGlass else Color.Transparent)
                    .clickable { onSelected(idx) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) KineticColors.TextPrimary else KineticColors.TextMuted
                )
            }
        }
    }
}
