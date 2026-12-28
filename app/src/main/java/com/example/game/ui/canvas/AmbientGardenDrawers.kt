package com.example.game.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight 60fps ambient garden drawing utilities shared between HomeScreen and SortStreakScreen.
 * All primitives avoid object churn where practical and strictly respect normalized [0..1] phases.
 */

fun DrawScope.drawDriftingButterfly(
    position: Offset,
    headingDeg: Float,
    wingScaleX: Float,
    upperColor: Color,
    lowerColor: Color,
    spotColor: Color = Color(0xCCFFFFFF),
    scale: Float = 1f,
) {
    withTransform({
        translate(position.x, position.y)
        rotate(headingDeg, Offset.Zero)
        scale(scale, scale, Offset.Zero)
    }) {
        // Soft sunlit wing glow
        drawCircle(
            brush = Brush.radialGradient(
                listOf(upperColor.copy(alpha = 0.22f), Color.Transparent),
                Offset.Zero,
                34f,
            ),
            radius = 34f,
            center = Offset.Zero,
        )

        // Left upper & lower wings
        drawOval(
            color = upperColor,
            topLeft = Offset(-22f * wingScaleX, -15f),
            size = Size(20f * wingScaleX, 18f),
        )
        drawOval(
            color = lowerColor,
            topLeft = Offset(-16f * wingScaleX, 1f),
            size = Size(14f * wingScaleX, 13f),
        )
        drawCircle(
            color = spotColor,
            radius = 3.2f * wingScaleX,
            center = Offset(-12f * wingScaleX, -7f),
        )

        // Right upper & lower wings
        drawOval(
            color = upperColor,
            topLeft = Offset(2f, -15f),
            size = Size(20f * wingScaleX, 18f),
        )
        drawOval(
            color = lowerColor,
            topLeft = Offset(2f, 1f),
            size = Size(14f * wingScaleX, 13f),
        )
        drawCircle(
            color = spotColor,
            radius = 3.2f * wingScaleX,
            center = Offset(12f * wingScaleX, -7f),
        )

        // Delicate antennae
        val antennaStroke = Stroke(width = 1.6f, cap = StrokeCap.Round)
        val antLeft = Path().apply {
            moveTo(-1f, -10f)
            quadraticTo(-6f, -18f, -9f, -20f)
        }
        val antRight = Path().apply {
            moveTo(1f, -10f)
            quadraticTo(6f, -18f, 9f, -20f)
        }
        drawPath(antLeft, Color(0xCC473321), style = antennaStroke)
        drawPath(antRight, Color(0xCC473321), style = antennaStroke)

        // Tiny dark body
        drawOval(
            color = Color(0xFF473321),
            topLeft = Offset(-2.5f, -11f),
            size = Size(5f, 22f),
        )
    }
}

private data class MoteSeed(
    val startX: Float,
    val startY: Float,
    val driftX: Float,
    val speedMult: Float,
    val phaseOffset: Float,
    val radiusDp: Float,
    val swayAmp: Float,
)

private val HOME_POLLEN_SEEDS = listOf(
    MoteSeed(0.08f, 0.92f, 0.14f, 1.0f, 0.00f, 2.8f, 18f),
    MoteSeed(0.18f, 0.78f, 0.10f, 1.2f, 0.12f, 2.2f, 14f),
    MoteSeed(0.28f, 0.95f, 0.16f, 0.9f, 0.24f, 3.4f, 22f),
    MoteSeed(0.39f, 0.84f, 0.12f, 1.1f, 0.36f, 2.0f, 16f),
    MoteSeed(0.49f, 0.98f, 0.11f, 1.3f, 0.45f, 3.0f, 20f),
    MoteSeed(0.60f, 0.88f, 0.15f, 0.95f, 0.54f, 2.4f, 15f),
    MoteSeed(0.71f, 0.94f, 0.09f, 1.15f, 0.62f, 3.2f, 19f),
    MoteSeed(0.82f, 0.82f, 0.12f, 1.05f, 0.71f, 2.1f, 13f),
    MoteSeed(0.90f, 0.91f, -0.08f, 1.25f, 0.80f, 2.9f, 17f),
    MoteSeed(0.14f, 0.62f, 0.18f, 0.85f, 0.88f, 2.6f, 21f),
    MoteSeed(0.66f, 0.66f, 0.13f, 1.0f, 0.19f, 2.3f, 16f),
    MoteSeed(0.84f, 0.58f, -0.06f, 0.9f, 0.41f, 2.7f, 14f),
)

private val GREENHOUSE_DUST_SEEDS = listOf(
    MoteSeed(0.16f, 0.36f, 0.10f, 0.8f, 0.05f, 2.8f, 12f),
    MoteSeed(0.32f, 0.42f, 0.08f, 1.0f, 0.22f, 2.1f, 14f),
    MoteSeed(0.48f, 0.30f, 0.12f, 0.7f, 0.39f, 3.1f, 10f),
    MoteSeed(0.64f, 0.38f, 0.07f, 0.9f, 0.58f, 2.3f, 15f),
    MoteSeed(0.79f, 0.32f, -0.06f, 0.85f, 0.74f, 2.6f, 11f),
    MoteSeed(0.88f, 0.44f, -0.08f, 1.05f, 0.91f, 2.0f, 13f),
)

/**
 * Drifting sunlit pollen / dandelion motes (warm gold bokeh specks fading softly in & out).
 */
fun DrawScope.drawSunlitMotes(
    phase: Float,
    isGreenhouse: Boolean = false,
) {
    val seeds = if (isGreenhouse) GREENHOUSE_DUST_SEEDS else HOME_POLLEN_SEEDS
    val coreColor = if (isGreenhouse) Color(0xFFFFF8D6) else Color(0xFFFFF2B2)
    val glowColor = if (isGreenhouse) Color(0x88FFE799) else Color(0xAAFFD85C)
    val travelY = if (isGreenhouse) size.height * 0.28f else size.height * 0.56f

    seeds.forEach { seed ->
        val t = (phase * seed.speedMult + seed.phaseOffset) % 1f
        val fade = sin(t * PI.toFloat()).coerceIn(0f, 1f)
        if (fade <= 0.03f) return@forEach

        val x = size.width * (seed.startX + seed.driftX * t) +
            sin((t * 2f + seed.phaseOffset) * 2f * PI.toFloat()) * seed.swayAmp * density
        val y = size.height * seed.startY - travelY * t
        val r = seed.radiusDp * density * (0.75f + 0.35f * fade)
        val alphaScale = if (isGreenhouse) 0.48f else 0.78f

        drawCircle(
            brush = Brush.radialGradient(
                listOf(glowColor.copy(alpha = fade * alphaScale * 0.65f), Color.Transparent),
                Offset(x, y),
                r * 3.1f,
            ),
            radius = r * 3.1f,
            center = Offset(x, y),
        )
        drawCircle(
            color = coreColor.copy(alpha = fade * alphaScale),
            radius = r,
            center = Offset(x, y),
        )
    }
}

/**
 * Soft drifting translucent sky clouds gliding gently across the upper sky behind the logo.
 */
fun DrawScope.drawTranslucentClouds(phase: Float) {
    val w = size.width
    val h = size.height
    drawSoftCloud(
        cx = ((phase * 1.0f + 0.12f) % 1.38f - 0.19f) * w,
        cy = h * 0.115f,
        scale = w * 0.00115f,
        alpha = 0.42f,
    )
    drawSoftCloud(
        cx = ((phase * 0.72f + 0.58f) % 1.44f - 0.22f) * w,
        cy = h * 0.185f,
        scale = w * 0.00088f,
        alpha = 0.34f,
    )
    drawSoftCloud(
        cx = ((phase * 0.55f + 0.85f) % 1.42f - 0.21f) * w,
        cy = h * 0.082f,
        scale = w * 0.00072f,
        alpha = 0.30f,
    )
}

private fun DrawScope.drawSoftCloud(cx: Float, cy: Float, scale: Float, alpha: Float) {
    val puffColor = Color.White.copy(alpha = alpha)
    drawOval(
        color = puffColor,
        topLeft = Offset(cx - 88f * scale, cy - 18f * scale),
        size = Size(176f * scale, 40f * scale),
    )
    drawCircle(puffColor, 34f * scale, Offset(cx - 34f * scale, cy - 14f * scale))
    drawCircle(puffColor, 42f * scale, Offset(cx + 6f * scale, cy - 22f * scale))
    drawCircle(puffColor, 28f * scale, Offset(cx + 46f * scale, cy - 12f * scale))
}

/**
 * Subtle swaying foreground grass tufts, tiny wildflowers, and hanging corner vines (pendulum ±2°).
 */
fun DrawScope.drawBreezeFoliageOverlay(swayPhase: Float) {
    val w = size.width
    val h = size.height
    val degA = sin(swayPhase * 2f * PI.toFloat()) * 2.1f
    val degB = sin((swayPhase + 0.32f) * 2f * PI.toFloat()) * 1.9f
    val degC = sin((swayPhase + 0.61f) * 2f * PI.toFloat()) * 2.2f

    // Bottom grass tufts & delicate wildflowers
    val tufts = listOf(
        Triple(0.06f, 0.99f, degA),
        Triple(0.16f, 1.00f, degB),
        Triple(0.84f, 1.00f, degC),
        Triple(0.94f, 0.99f, degA),
    )
    tufts.forEachIndexed { idx, (fx, fy, angle) ->
        val base = Offset(w * fx, h * fy)
        val tint = if (idx % 2 == 0) Color(0x662D6A3B) else Color(0x553B7F48)
        withTransform({ rotate(angle, base) }) {
            val bladeH = 44f * density
            drawBlade(base, -12f * density, bladeH * 0.85f, tint)
            drawBlade(base, 0f, bladeH, tint)
            drawBlade(base, 14f * density, bladeH * 0.78f, tint)
            // Tiny wildflower bud perched on center blade
            val bloomColor = when (idx % 3) {
                0 -> Color(0xBBFFF1A8)
                1 -> Color(0xBBFFD1DC)
                else -> Color(0xBBFFFFFF)
            }
            drawCircle(
                color = bloomColor,
                radius = 4.2f * density,
                center = Offset(base.x + (if (idx % 2 == 0) -6f else 6f) * density, base.y - bladeH * 0.72f),
            )
            drawCircle(
                color = Color(0xCCF59E0B),
                radius = 1.6f * density,
                center = Offset(base.x + (if (idx % 2 == 0) -6f else 6f) * density, base.y - bladeH * 0.72f),
            )
        }
    }

    // Gentle swaying upper corner botanical vines
    drawCornerFernSilhouette(anchor = Offset(-6f * density, 24f * density), mirrorX = false, angleDeg = degB * 0.9f, alpha = 0.24f, scale = 0.95f)
    drawCornerFernSilhouette(anchor = Offset(w + 6f * density, 32f * density), mirrorX = true, angleDeg = -degC * 0.9f, alpha = 0.22f, scale = 0.90f)
}

private fun DrawScope.drawBlade(base: Offset, tipOffsetX: Float, height: Float, color: Color) {
    val path = Path().apply {
        moveTo(base.x - 4f * density, base.y)
        quadraticTo(
            base.x + tipOffsetX * 0.45f,
            base.y - height * 0.55f,
            base.x + tipOffsetX,
            base.y - height,
        )
        quadraticTo(
            base.x + tipOffsetX * 0.55f + 5f * density,
            base.y - height * 0.50f,
            base.x + 4f * density,
            base.y,
        )
        close()
    }
    drawPath(path, color = color)
}

/**
 * Delicate translucent fern frond silhouette anchored at a screen corner with gentle breeze sway.
 */
fun DrawScope.drawCornerFernSilhouette(
    anchor: Offset,
    mirrorX: Boolean,
    angleDeg: Float,
    alpha: Float = 0.16f,
    scale: Float = 1f,
) {
    val sx = if (mirrorX) -scale else scale
    val frondColor = Color(0xFF1F5D3A).copy(alpha = alpha)
    withTransform({
        translate(anchor.x, anchor.y)
        rotate(angleDeg, Offset.Zero)
        scale(sx, scale, Offset.Zero)
    }) {
        // Curved main stem
        val stemLen = 96f * density
        val stem = Path().apply {
            moveTo(0f, 0f)
            quadraticTo(stemLen * 0.42f, stemLen * 0.18f, stemLen * 0.88f, stemLen * 0.56f)
        }
        drawPath(stem, frondColor, style = Stroke(width = 2.6f * density, cap = StrokeCap.Round))

        // Paired leaflets tapering smoothly down the frond
        for (i in 1..6) {
            val t = i / 6.8f
            val px = stemLen * (t * 0.86f)
            val py = stemLen * (t * t * 0.56f + t * 0.08f)
            val leafLen = (24f - i * 2.5f) * density
            val leafW = leafLen * 0.34f
            withTransform({
                translate(px, py)
                rotate(-38f + i * 3f, Offset.Zero)
            }) {
                drawOval(frondColor, Offset(0f, -leafW / 2f), Size(leafLen, leafW))
            }
            withTransform({
                translate(px, py)
                rotate(76f + i * 3f, Offset.Zero)
            }) {
                drawOval(frondColor, Offset(0f, -leafW / 2f), Size(leafLen * 0.86f, leafW * 0.92f))
            }
        }
    }
}
