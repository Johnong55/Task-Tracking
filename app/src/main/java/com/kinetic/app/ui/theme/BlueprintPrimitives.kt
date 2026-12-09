package com.kinetic.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Architectural blueprint dot-and-crosshair drafting canvas that anchors every KINETIC screen.
 */
@Composable
fun BlueprintGridBackdrop(
    modifier: Modifier = Modifier,
    gridSpacing: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(KineticColors.Obsidian)
    ) {
        val stepPx = gridSpacing.toPx()
        var x = 0f
        var col = 0
        while (x <= size.width) {
            drawLine(
                color = KineticColors.BlueprintGridLine.copy(alpha = if (col % 4 == 0) 0.7f else 0.35f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += stepPx
            col++
        }

        var y = 0f
        var row = 0
        while (y <= size.height) {
            drawLine(
                color = KineticColors.BlueprintGridLine.copy(alpha = if (row % 4 == 0) 0.7f else 0.35f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += stepPx
            row++
        }

        // Precision registration crosshairs on major intersections
        val crossSize = 5f
        var cx = stepPx * 4f
        while (cx < size.width) {
            var cy = stepPx * 4f
            while (cy < size.height) {
                drawLine(
                    color = KineticColors.BlueprintCrosshair,
                    start = Offset(cx - crossSize, cy),
                    end = Offset(cx + crossSize, cy),
                    strokeWidth = 1.2f
                )
                drawLine(
                    color = KineticColors.BlueprintCrosshair,
                    start = Offset(cx, cy - crossSize),
                    end = Offset(cx, cy + crossSize),
                    strokeWidth = 1.2f
                )
                cy += stepPx * 4f
            }
            cx += stepPx * 4f
        }
    }
}

/**
 * Glassmorphic machined blueprint container replacing standard flat Material cards.
 * Renders layered depth gradients, crisp 1dp structural borders, and corner engineering reticles.
 */
@Composable
fun BlueprintPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = KineticColors.BlueprintBorder,
    accentReticleColor: Color = KineticColors.AmberPrimary.copy(alpha = 0.65f),
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        KineticColors.ElevatedGlass.copy(alpha = 0.92f),
                        KineticColors.CharcoalSurface.copy(alpha = 0.96f)
                    )
                )
            )
            .border(width = 1.dp, color = borderColor, shape = shape)
            .drawBehind {
                // Subtle top specular lip
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(12.dp.toPx(), 1f),
                    end = Offset(size.width - 12.dp.toPx(), 1f),
                    strokeWidth = 1.5f
                )
                // Micro blueprint corner reticles
                val r = 6.dp.toPx()
                val inset = 5.dp.toPx()
                drawLine(accentReticleColor, Offset(inset, inset), Offset(inset + r, inset), 1.5f)
                drawLine(accentReticleColor, Offset(inset, inset), Offset(inset, inset + r), 1.5f)
                drawLine(
                    accentReticleColor,
                    Offset(size.width - inset, size.height - inset),
                    Offset(size.width - inset - r, size.height - inset),
                    1.5f
                )
                drawLine(
                    accentReticleColor,
                    Offset(size.width - inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset - r),
                    1.5f
                )
            }
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun KineticTelemetryTag(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.55f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor
        )
    }
}

@Composable
fun KineticTactileButton(
    label: String,
    accentColor: Color = KineticColors.AmberPrimary,
    modifier: Modifier = Modifier,
    leadingGlyph: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val effectiveColor = if (enabled) accentColor else KineticColors.SlateLocked
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        effectiveColor.copy(alpha = 0.24f),
                        effectiveColor.copy(alpha = 0.12f)
                    )
                )
            )
            .border(1.dp, effectiveColor.copy(alpha = 0.85f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingGlyph != null) {
            Text(
                text = leadingGlyph,
                style = MaterialTheme.typography.labelLarge,
                color = effectiveColor
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) KineticColors.TextPrimary else KineticColors.TextMuted
        )
    }
}
