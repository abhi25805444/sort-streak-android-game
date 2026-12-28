package com.example.game.ui.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.model.Flower
import com.example.ui.theme.GoldGlow
import kotlin.math.PI
import kotlin.math.sin

/**
 * Renders the animated Level 1 tutorial gloved pointing hand + ghost sub-chain loop:
 * Loops every 1.8s:
 * - 0.00..0.18: presses on exact source flower (pulsing white ring around that flower)
 * - 0.18..0.72: glides smoothly along a gentle arc to destination slot carrying alpha=0.75 ghost chain
 * - 0.72..0.86: pauses briefly over target slot
 * - 0.86..1.00: fades out smoothly to repeat
 */
fun DrawScope.drawTutorialHandGuide(
    sourceCenter: Offset,
    targetCenter: Offset,
    subChain: List<Flower>,
    slotStep: Float,
    flowerRadius: Float,
    phase: Float,
) {
    if (subChain.isEmpty()) return

    val globalAlpha = when {
        phase < 0.08f -> (phase / 0.08f).coerceIn(0f, 1f)
        phase > 0.86f -> ((1f - phase) / 0.14f).coerceIn(0f, 1f)
        else -> 1f
    }
    if (globalAlpha <= 0.01f) return

    // Compute smooth arc position of hand & carried ghost chain
    val moveT = when {
        phase < 0.18f -> 0f
        phase > 0.72f -> 1f
        else -> {
            val linear = (phase - 0.18f) / (0.72f - 0.18f)
            // Smooth cubic ease-in-out
            if (linear < 0.5f) 4f * linear * linear * linear
            else 1f - ((-2f * linear + 2f).let { it * it * it } / 2f)
        }
    }

    val arcLift = sin(moveT * PI.toFloat()) * (flowerRadius * 1.45f)
    val handCenter = Offset(
        x = sourceCenter.x + (targetCenter.x - sourceCenter.x) * moveT,
        y = sourceCenter.y + (targetCenter.y - sourceCenter.y) * moveT - arcLift,
    )

    // 1. Pulsing white target ring around source flower
    val ringPulse = 0.5f + 0.5f * sin(phase * 4f * PI.toFloat())
    val srcRingAlpha = if (phase < 0.28f) globalAlpha * (1f - (phase / 0.28f) * 0.45f) else globalAlpha * 0.4f
    drawCircle(
        color = Color.White.copy(alpha = srcRingAlpha),
        radius = flowerRadius * (1.06f + 0.16f * ringPulse),
        center = sourceCenter,
        style = Stroke(width = 4.5f),
    )

    // 2. Destination soft ring pulse when hand approaches/pauses
    if (phase in 0.52f..0.88f) {
        val dstAlpha = globalAlpha * sin(((phase - 0.52f) / 0.36f) * PI.toFloat()).coerceIn(0f, 1f)
        drawCircle(
            color = Color.White.copy(alpha = dstAlpha * 0.9f),
            radius = flowerRadius * (1.04f + 0.14f * ringPulse),
            center = targetCenter,
            style = Stroke(width = 4f),
        )
    }

    // 3. Ghost preview (alpha = 0.75f) of the exact sub-chain riding along with the hand
    val showGhost = phase >= 0.14f && phase <= 0.88f
    if (showGhost) {
        val ghostAlpha = 0.75f * globalAlpha
        if (subChain.size > 1) {
            drawLine(
                color = GoldGlow.copy(alpha = ghostAlpha * 0.85f),
                start = handCenter,
                end = Offset(handCenter.x, handCenter.y + (subChain.size - 1) * slotStep),
                strokeWidth = 5.5f,
                cap = StrokeCap.Round,
            )
        }
        subChain.forEachIndexed { idx, flower ->
            drawFlowerNode(
                center = Offset(handCenter.x, handCenter.y + idx * slotStep),
                radius = flowerRadius,
                flower = flower,
                isHighlighted = false,
                scaleMultiplier = 1.03f,
                alpha = ghostAlpha,
            )
        }
    }

    // 4. Cartoon white pointing gloved hand pressing down on the source / guiding the chain
    val pressScale = when {
        phase < 0.12f -> 1.08f
        phase < 0.22f -> 0.92f
        phase > 0.72f && phase < 0.82f -> 0.95f
        else -> 1.0f
    }
    drawCartoonGlovedHand(
        tipOffset = handCenter + Offset(flowerRadius * 0.10f, flowerRadius * 0.22f),
        scale = (flowerRadius / 28f).coerceIn(0.85f, 1.38f) * pressScale,
        alpha = globalAlpha,
    )
}

/**
 * Draws a crisp cartoon white pointing gloved hand with index finger anchored at [tipOffset].
 */
private fun DrawScope.drawCartoonGlovedHand(
    tipOffset: Offset,
    scale: Float,
    alpha: Float,
) {
    val outlineColor = Color(0xFF2B241E).copy(alpha = alpha)
    val gloveFill = Color.White.copy(alpha = alpha)
    val gloveShade = Color(0xFFE7EDF2).copy(alpha = alpha)
    val cuffFill = Color(0xFF42A86C).copy(alpha = alpha)
    val shadowColor = Color(0x451D1710).copy(alpha = alpha * 0.35f)

    withTransform({
        translate(tipOffset.x, tipOffset.y)
        scale(scale, scale, Offset.Zero)
        rotate(-14f, Offset.Zero)
    }) {
        // Hand silhouette with extended index finger tip at (0, 0)
        val handPath = Path().apply {
            // Index finger tip -> left edge
            moveTo(0f, -2f)
            cubicTo(-8f, -2f, -10f, 6f, -9f, 20f)
            // Thumb tucked left-down
            cubicTo(-16f, 22f, -21f, 30f, -18f, 40f)
            cubicTo(-15f, 47f, -10f, 52f, -4f, 57f)
            // Wrist bottom left
            lineTo(-3f, 65f)
            lineTo(25f, 65f)
            lineTo(26f, 56f)
            // Right palm contour curving over curled fingers
            cubicTo(34f, 50f, 37f, 38f, 35f, 29f)
            cubicTo(33f, 23f, 27f, 21f, 24f, 24f)
            // Middle finger hump
            cubicTo(24f, 18f, 17f, 15f, 13f, 19f)
            // Ring / pinky edge joining index right edge
            cubicTo(11f, 15f, 9f, 14f, 9f, 16f)
            lineTo(9f, 6f)
            cubicTo(9f, -1f, 5f, -2f, 0f, -2f)
            close()
        }

        // Soft drop shadow
        withTransform({ translate(3.5f, 5f) }) {
            drawPath(handPath, color = shadowColor)
        }

        // Base white glove fill
        drawPath(handPath, color = gloveFill)

        // Subtle inner palm shading
        drawRoundRect(
            color = gloveShade,
            topLeft = Offset(-3f, 42f),
            size = Size(28f, 14f),
            cornerRadius = CornerRadius(7f, 7f),
        )

        // Bold crisp cartoon outline
        drawPath(
            path = handPath,
            color = outlineColor,
            style = Stroke(width = 3.4f, join = StrokeJoin.Round, cap = StrokeCap.Round),
        )

        // Knuckle crease lines for curled fingers
        drawLine(outlineColor, Offset(10f, 22f), Offset(10f, 35f), strokeWidth = 2.2f, cap = StrokeCap.Round)
        drawLine(outlineColor, Offset(18f, 24f), Offset(18f, 36f), strokeWidth = 2.2f, cap = StrokeCap.Round)
        drawLine(outlineColor, Offset(26f, 27f), Offset(26f, 38f), strokeWidth = 2.2f, cap = StrokeCap.Round)

        // Crisp botanical emerald wrist cuff
        drawRoundRect(
            color = cuffFill,
            topLeft = Offset(-6f, 60f),
            size = Size(35f, 13f),
            cornerRadius = CornerRadius(5f, 5f),
        )
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(-6f, 60f),
            size = Size(35f, 13f),
            cornerRadius = CornerRadius(5f, 5f),
            style = Stroke(width = 3f),
        )
    }
}
