package com.example.game.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.model.Flower
import com.example.game.model.FlowerColor
import com.example.game.model.PotKind
import com.example.game.model.RibbonSlot
import com.example.ui.theme.BrassEyelet
import com.example.ui.theme.BrassEyeletDark
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldStar
import com.example.ui.theme.ValidGreenBorder
import com.example.ui.theme.VineGreen
import com.example.ui.theme.VineLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Warm beveled light-oak wooden shelf palette
private val OakHighlight = Color(0xFFE9C99D)
private val OakTop = Color(0xFFD9B07A)
private val OakMid = Color(0xFFBC8A52)
private val OakDark = Color(0xFF8B5D30)
private val OakGrain = Color(0x3069411D)

/**
 * Thicker beveled light-oak horizontal wooden shelf with subtle grain stripes,
 * gleaming brass end caps, and metallic eyelet rings under every ribbon.
 */
fun DrawScope.drawWoodenRack(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    ropeXs: List<Float>,
    eyeletRadius: Float,
) {
    // Grounded soft shadow beneath shelf
    drawRoundRect(
        color = Color(0x2E3F2912),
        topLeft = Offset(left + 3f, top + height * 0.28f),
        size = Size(width - 6f, height * 0.96f),
        cornerRadius = CornerRadius(height * 0.40f, height * 0.40f),
    )

    // Beveled light-oak plank body
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(OakHighlight, OakTop, OakMid, OakDark),
            startY = top,
            endY = top + height,
        ),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(height * 0.36f, height * 0.36f),
    )

    // Subtle horizontal oak grain lines
    floatArrayOf(0.24f, 0.44f, 0.64f, 0.80f).forEachIndexed { idx, frac ->
        val yBase = top + height * frac
        val grain = Path().apply {
            moveTo(left + height * 0.4f, yBase)
            val segments = 6
            val step = (width - height * 0.8f) / segments
            for (s in 1..segments) {
                val x1 = left + height * 0.4f + (s - 0.5f) * step
                val x2 = left + height * 0.4f + s * step
                val wave = if ((s + idx) % 2 == 0) -height * 0.055f else height * 0.055f
                quadraticTo(x1, yBase + wave, x2, yBase)
            }
        }
        drawPath(
            path = grain,
            color = OakGrain,
            style = Stroke(width = (height * 0.05f).coerceAtLeast(1.3f), cap = StrokeCap.Round),
        )
    }

    // Crisp top bevel specular sheen
    drawLine(
        color = Color(0x88FFF4DE),
        start = Offset(left + height * 0.42f, top + height * 0.13f),
        end = Offset(left + width - height * 0.42f, top + height * 0.13f),
        strokeWidth = (height * 0.11f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
    )

    // Bottom edge depth shadow line
    drawLine(
        color = Color(0x555E3A17),
        start = Offset(left + height * 0.4f, top + height - height * 0.10f),
        end = Offset(left + width - height * 0.4f, top + height - height * 0.10f),
        strokeWidth = (height * 0.08f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
    )

    // Brass end caps
    val capW = height * 0.30f
    listOf(left + height * 0.16f, left + width - height * 0.16f - capW).forEach { capX ->
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFEBB0), BrassEyelet, BrassEyeletDark), top + height * 0.08f, top + height * 0.92f),
            topLeft = Offset(capX, top + height * 0.08f),
            size = Size(capW, height * 0.84f),
            cornerRadius = CornerRadius(capW * 0.4f, capW * 0.4f),
        )
    }

    drawRoundRect(
        color = Color(0x454A2C10),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(height * 0.36f, height * 0.36f),
        style = Stroke(width = 2f),
    )

    // Metallic brass eyelet rings directly below each pot
    ropeXs.forEach { rx ->
        val ey = top + height + eyeletRadius * 0.16f
        drawRoundRect(
            color = BrassEyeletDark,
            topLeft = Offset(rx - eyeletRadius * 0.78f, top + height - eyeletRadius * 0.40f),
            size = Size(eyeletRadius * 1.56f, eyeletRadius * 0.64f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawCircle(
            color = Color(0x402E1C0A),
            radius = eyeletRadius + 1.5f,
            center = Offset(rx, ey + 2f),
            style = Stroke(width = eyeletRadius * 0.44f),
        )
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFFFECAF), BrassEyelet, BrassEyeletDark),
                Offset(rx - eyeletRadius, ey - eyeletRadius),
                Offset(rx + eyeletRadius, ey + eyeletRadius),
            ),
            radius = eyeletRadius,
            center = Offset(rx, ey),
            style = Stroke(width = eyeletRadius * 0.42f),
        )
    }
}

/**
 * Glossy color-matched hanging satin ribbon linked directly to its overhead ceramic pot.
 * White Buffer Pots get a crisp pearl-white satin ribbon; Colored Target Pots match their flower hue.
 */
fun DrawScope.drawSatinRibbon(
    x: Float,
    topY: Float,
    bottomY: Float,
    ribbonWidth: Float,
    targetColor: FlowerColor?,
) {
    val halfW = ribbonWidth / 2f
    val ribbonH = (bottomY - topY).coerceAtLeast(10f)

    // Soft side drop shadow
    drawRoundRect(
        color = Color(0x1E352414),
        topLeft = Offset(x - halfW + 2.5f, topY + 2f),
        size = Size(ribbonWidth, ribbonH),
        cornerRadius = CornerRadius(halfW, halfW),
    )

    // Satin ribbon palette matching overhead pot
    val (edgeColor, midColor, shineColor, knotColors) = if (targetColor == null) {
        RibbonPalette(
            edge = Color(0xFFCFC7B6),
            mid = Color(0xFFF3EFE6),
            shine = Color(0xFFFFFFFF),
            knot = listOf(Color(0xFFFFFFFF), Color(0xFFE6DFD0), Color(0xFFB5AC99)),
        )
    } else {
        RibbonPalette(
            edge = targetColor.potShadow.copy(alpha = 0.85f),
            mid = targetColor.potBase.copy(alpha = 0.88f),
            shine = targetColor.potHighlight.copy(alpha = 0.96f),
            knot = listOf(targetColor.potHighlight, targetColor.potBase, targetColor.potShadow),
        )
    }

    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(edgeColor, midColor, shineColor, midColor, edgeColor),
            startX = x - halfW,
            endX = x + halfW,
        ),
        topLeft = Offset(x - halfW, topY),
        size = Size(ribbonWidth, ribbonH),
        cornerRadius = CornerRadius(halfW, halfW),
    )

    // Subtle vertical satin stitch edges for woven ribbon feel
    drawLine(
        color = Color(0x45FFFFFF),
        start = Offset(x - halfW * 0.62f, topY + 4f),
        end = Offset(x - halfW * 0.62f, bottomY - 4f),
        strokeWidth = 1.4f,
    )
    drawLine(
        color = Color(0x45FFFFFF),
        start = Offset(x + halfW * 0.62f, topY + 4f),
        end = Offset(x + halfW * 0.62f, bottomY - 4f),
        strokeWidth = 1.4f,
    )

    // Matching glossy satin bead/knot tip terminating the bottom of the ribbon
    val knotRadius = ribbonWidth * 0.96f
    val knotCenter = Offset(x, bottomY + knotRadius * 0.44f)
    drawCircle(
        color = Color(0x283A2612),
        radius = knotRadius * 1.02f,
        center = knotCenter + Offset(1.5f, 3f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = knotColors,
            center = knotCenter + Offset(-knotRadius * 0.28f, -knotRadius * 0.30f),
            radius = knotRadius * 1.45f,
        ),
        radius = knotRadius,
        center = knotCenter,
    )
    drawCircle(
        color = Color(0x66FFFFFF),
        radius = knotRadius * 0.28f,
        center = knotCenter + Offset(-knotRadius * 0.28f, -knotRadius * 0.28f),
    )
}

private data class RibbonPalette(
    val edge: Color,
    val mid: Color,
    val shine: Color,
    val knot: List<Color>,
)

/**
 * Draws either a gleaming White Buffer ceramic pot OR a prominently scaled Colored Target ceramic pot.
 */
fun DrawScope.drawRibbonPot(
    centerX: Float,
    bottomY: Float,
    potWidth: Float,
    potHeight: Float,
    slot: RibbonSlot,
    pulsePhase: Float,
    isBloomedMini: Boolean = false,
    fillCount: Int = 0,
) {
    val targetColor = slot.targetColor
    val isWhite = slot.kind == PotKind.WHITE_BUFFER || targetColor == null

    if (slot.isKeyPot && !isBloomedMini) {
        val breathe = 0.95f + 0.23f * (0.5f + 0.5f * sin(pulsePhase * 2f * PI.toFloat()))
        val haloCenter = Offset(centerX, bottomY - potHeight * 0.52f)
        val baseR = maxOf(potWidth, potHeight) * 0.72f
        val haloRadius = baseR * breathe

        // 1. Multi-layer warm golden radial sunburst glow behind Key Pot
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x99FFC828), Color(0x4DFFDC5C), Color.Transparent),
                haloCenter,
                haloRadius * 1.38f,
            ),
            radius = haloRadius * 1.38f,
            center = haloCenter,
        )
        // Rotating soft sunlit rays
        val rayCount = 10
        withTransform({ rotate(pulsePhase * 36f, haloCenter) }) {
            for (i in 0 until rayCount) {
                val a = i * (360f / rayCount) * PI / 180.0
                val inner = baseR * 0.62f
                val outer = haloRadius * 1.24f
                drawLine(
                    color = Color(0x55FFE885),
                    start = Offset(haloCenter.x + (inner * cos(a)).toFloat(), haloCenter.y + (inner * sin(a)).toFloat()),
                    end = Offset(haloCenter.x + (outer * cos(a)).toFloat(), haloCenter.y + (outer * sin(a)).toFloat()),
                    strokeWidth = (potWidth * 0.10f).coerceAtLeast(4f),
                    cap = StrokeCap.Round,
                )
            }
        }

        // 2. Solid luminous golden halo ring
        drawCircle(
            color = Color(0xFFFFE57F),
            radius = baseR * (0.94f + 0.04f * sin(pulsePhase * 2f * PI.toFloat())),
            center = haloCenter,
            style = Stroke(width = 4.6f),
        )
        drawCircle(
            color = Color(0x88FFFFFF),
            radius = baseR * (0.94f + 0.04f * sin(pulsePhase * 2f * PI.toFloat())),
            center = haloCenter,
            style = Stroke(width = 1.6f),
        )

        // 3. 5 twinkling white-gold 4-point star sparkles drifting upward around the pot
        for (i in 0 until 5) {
            val t = (pulsePhase + i * 0.2f) % 1f
            val angle = -150f + i * 75f
            val rad = angle * PI / 180.0
            val sx = haloCenter.x + (baseR * 0.96f * cos(rad)).toFloat()
            val sy = haloCenter.y + (baseR * 0.50f * sin(rad)).toFloat() - t * potHeight * 0.58f
            val twinkle = sin(t * PI.toFloat()).coerceIn(0f, 1f)
            drawFourPointStar(
                center = Offset(sx, sy),
                radius = (potWidth * 0.13f * (0.55f + 0.65f * twinkle)).coerceAtLeast(4f),
                color = if (i % 2 == 0) Color(0xFFFFFBEA).copy(alpha = twinkle) else Color(0xFFFFD84D).copy(alpha = twinkle),
            )
        }
    }

    drawCeramicPotShell(
        centerX = centerX,
        bottomY = bottomY,
        potWidth = potWidth,
        potHeight = potHeight,
        highlight = if (isWhite) Color(0xFFFFFFFF) else targetColor!!.potHighlight,
        base = if (isWhite) Color(0xFFEEE8DA) else targetColor!!.potBase,
        shadow = if (isWhite) Color(0xFFC2B9A5) else targetColor!!.potShadow,
        emblemColor = targetColor,
        isKeyPot = slot.isKeyPot && !isBloomedMini,
        isBloomed = isBloomedMini,
        fillCount = if (isWhite || isBloomedMini) -1 else fillCount,
        pulsePhase = pulsePhase,
    )

    // 4. Floating gently bobbing golden "KEY" badge perched just above the pot rim
    if (slot.isKeyPot && !isBloomedMini) {
        val bob = sin(pulsePhase * 2f * PI.toFloat()) * 4.5f
        val badgeW = (potWidth * 0.62f).coerceIn(38f, 56f)
        val badgeH = (badgeW * 0.40f).coerceIn(16f, 22f)
        val badgeCenter = Offset(centerX, bottomY - potHeight - badgeH * 0.68f + bob)
        drawRoundRect(
            color = Color(0x38573802),
            topLeft = Offset(badgeCenter.x - badgeW / 2f, badgeCenter.y - badgeH / 2f + 2f),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(badgeH / 2f, badgeH / 2f),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFF3A6), Color(0xFFF5B71E), Color(0xFFC98506)), badgeCenter.y - badgeH / 2f, badgeCenter.y + badgeH / 2f),
            topLeft = Offset(badgeCenter.x - badgeW / 2f, badgeCenter.y - badgeH / 2f),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(badgeH / 2f, badgeH / 2f),
        )
        drawRoundRect(
            color = Color(0xFFFFFBE6),
            topLeft = Offset(badgeCenter.x - badgeW / 2f, badgeCenter.y - badgeH / 2f),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(badgeH / 2f, badgeH / 2f),
            style = Stroke(width = 1.6f),
        )
        val keyTextPaint = Paint().apply {
            color = android.graphics.Color.rgb(92, 54, 4)
            textAlign = Paint.Align.CENTER
            textSize = badgeH * 0.64f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val baseline = badgeCenter.y - (keyTextPaint.descent() + keyTextPaint.ascent()) / 2f
        drawContext.canvas.nativeCanvas.drawText("KEY", badgeCenter.x, baseline, keyTextPaint)
    }
}

fun DrawScope.drawMiniShelfPot(
    centerX: Float,
    bottomY: Float,
    potWidth: Float,
    potHeight: Float,
    color: FlowerColor,
) {
    drawCeramicPotShell(
        centerX = centerX,
        bottomY = bottomY,
        potWidth = potWidth,
        potHeight = potHeight,
        highlight = color.potHighlight,
        base = color.potBase,
        shadow = color.potShadow,
        emblemColor = color,
        isKeyPot = false,
        isBloomed = true,
        fillCount = -1,
    )
}

/**
 * Miniature neutral grey ceramic pot silhouette used for uncompleted slots in the top progress shelf.
 */
fun DrawScope.drawGreyPotSilhouette(
    centerX: Float,
    bottomY: Float,
    potWidth: Float,
    potHeight: Float,
) {
    val rimH = potHeight * 0.28f
    val bodyTopY = bottomY - potHeight + rimH * 0.65f
    val bodyBottomW = potWidth * 0.66f
    val bodyTopW = potWidth * 0.90f
    val silhouetteColor = Color(0xFFCCD3CD)
    val rimColor = Color(0xFFB7C1B9)

    val body = Path().apply {
        moveTo(centerX - bodyTopW / 2f, bodyTopY)
        lineTo(centerX + bodyTopW / 2f, bodyTopY)
        lineTo(centerX + bodyBottomW / 2f, bottomY - 2f)
        quadraticTo(centerX + bodyBottomW / 2f, bottomY, centerX + bodyBottomW / 2f - 2f, bottomY)
        lineTo(centerX - bodyBottomW / 2f + 2f, bottomY)
        quadraticTo(centerX - bodyBottomW / 2f, bottomY, centerX - bodyBottomW / 2f, bottomY - 2f)
        close()
    }
    drawPath(body, color = silhouetteColor)
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(centerX - potWidth / 2f, bottomY - potHeight + rimH * 0.14f),
        size = Size(potWidth, rimH),
        cornerRadius = CornerRadius(rimH * 0.45f, rimH * 0.45f),
    )
}

private fun DrawScope.drawCeramicPotShell(
    centerX: Float,
    bottomY: Float,
    potWidth: Float,
    potHeight: Float,
    highlight: Color,
    base: Color,
    shadow: Color,
    emblemColor: FlowerColor?,
    isKeyPot: Boolean,
    isBloomed: Boolean,
    fillCount: Int,
    pulsePhase: Float = 0f,
) {
    val rimHeight = potHeight * 0.27f
    val bodyTopY = bottomY - potHeight + rimHeight * 0.65f
    val bodyBottomWidth = potWidth * 0.68f
    val bodyTopWidth = potWidth * 0.92f

    // 3 blooming stems sprouting out of completed pots
    if (isBloomed && emblemColor != null) {
        val soilY = bottomY - potHeight + rimHeight * 0.30f
        listOf(
            Triple(-potWidth * 0.25f, -potHeight * 0.66f, -18f),
            Triple(0f, -potHeight * 0.90f, 0f),
            Triple(potWidth * 0.25f, -potHeight * 0.62f, 18f),
        ).forEachIndexed { idx, (dx, dy, _) ->
            val endX = centerX + dx
            val endY = soilY + dy
            val p = Path().apply {
                moveTo(centerX + dx * 0.14f, soilY)
                quadraticTo(centerX + dx * 0.32f, soilY + dy * 0.45f, endX, endY)
            }
            drawPath(
                p,
                color = if (idx == 1) Color(0xFF287544) else Color(0xFF3E965C),
                style = Stroke(width = (potWidth * 0.08f).coerceAtLeast(2.0f), cap = StrokeCap.Round),
            )
            drawFlowerBlossom(
                center = Offset(endX, endY),
                radius = potWidth * (if (idx == 1) 0.24f else 0.19f),
                color = emblemColor,
                subtleOutline = false,
            )
        }
    }

    // Grounded contact shadow on the oak shelf
    drawOval(
        color = Color(0x363A240E),
        topLeft = Offset(centerX - bodyBottomWidth * 0.64f, bottomY - 4f),
        size = Size(bodyBottomWidth * 1.28f, 9f),
    )

    // Soil peeking inside rim
    drawOval(
        color = if (emblemColor == null) Color(0xFFDFD7C5) else Color(0xFF4B3221),
        topLeft = Offset(centerX - potWidth * 0.40f, bottomY - potHeight + 1f),
        size = Size(potWidth * 0.80f, rimHeight * 0.56f),
    )

    val bodyPath = Path().apply {
        moveTo(centerX - bodyTopWidth / 2f, bodyTopY)
        lineTo(centerX + bodyTopWidth / 2f, bodyTopY)
        lineTo(centerX + bodyBottomWidth / 2f, bottomY - 3f)
        quadraticTo(centerX + bodyBottomWidth / 2f, bottomY + 1f, centerX + bodyBottomWidth / 2f - 4f, bottomY + 1f)
        lineTo(centerX - bodyBottomWidth / 2f + 4f, bottomY + 1f)
        quadraticTo(centerX - bodyBottomWidth / 2f, bottomY + 1f, centerX - bodyBottomWidth / 2f, bottomY - 3f)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.horizontalGradient(
            listOf(shadow, highlight, base, shadow),
            centerX - bodyTopWidth / 2f,
            centerX + bodyTopWidth / 2f,
        ),
    )
    drawPath(bodyPath, color = Color(0x3828140B), style = Stroke(width = 1.6f, join = StrokeJoin.Round))

    // Thick ceramic rim collar
    val rimTopY = bottomY - potHeight
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(shadow, highlight, base, shadow),
            centerX - potWidth / 2f,
            centerX + potWidth / 2f,
        ),
        topLeft = Offset(centerX - potWidth / 2f, rimTopY + rimHeight * 0.14f),
        size = Size(potWidth, rimHeight),
        cornerRadius = CornerRadius(rimHeight * 0.42f, rimHeight * 0.42f),
    )
    // Specular ceramic glaze highlight
    drawLine(
        color = Color(0x5EFFFFFF),
        start = Offset(centerX - bodyTopWidth * 0.28f, bodyTopY + potHeight * 0.18f),
        end = Offset(centerX - bodyBottomWidth * 0.27f, bottomY - potHeight * 0.20f),
        strokeWidth = (potWidth * 0.08f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
    )

    // Front emblem badge
    val emblemCenter = Offset(centerX, bodyTopY + (bottomY - bodyTopY) * 0.47f)
    when {
        isKeyPot -> drawMiniKeyIcon(emblemCenter, potWidth * 0.36f, pulsePhase)
        emblemColor == null -> {
            drawCircle(
                color = Color(0xFF8CA093),
                radius = potWidth * 0.15f,
                center = emblemCenter,
                style = Stroke(width = 2.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))),
            )
        }
        else -> {
            drawCircle(color = Color(0x48FFFFFF), radius = potWidth * 0.19f, center = emblemCenter)
            drawFlowerBlossom(emblemCenter, potWidth * 0.165f, emblemColor, subtleOutline = false)
        }
    }

    // Matching progress dots (0..6) along base of active target pots
    if (fillCount in 0..6 && !isBloomed && potWidth >= 48f) {
        val pipR = (potWidth * 0.042f).coerceAtLeast(2.4f)
        val totalSpan = potWidth * 0.56f
        val step = totalSpan / 5f
        val pipY = bottomY - pipR * 2.3f
        for (i in 0 until 6) {
            val px = centerX - totalSpan / 2f + i * step
            drawCircle(
                color = if (i < fillCount) Color(0xFFFDF8EC) else Color(0x5522160A),
                radius = pipR,
                center = Offset(px, pipY),
            )
        }
    }

    if (isBloomed && potWidth >= 32f) {
        val br = (potWidth * 0.21f).coerceAtLeast(6.5f)
        val bc = Offset(centerX + bodyBottomWidth * 0.44f, bottomY - br * 0.34f)
        drawCircle(color = Color.White, radius = br + 2f, center = bc)
        drawCircle(
            brush = Brush.verticalGradient(listOf(Color(0xFF42B86F), Color(0xFF217D45)), bc.y - br, bc.y + br),
            radius = br,
            center = bc,
        )
        val check = Path().apply {
            moveTo(bc.x - br * 0.45f, bc.y + br * 0.02f)
            lineTo(bc.x - br * 0.12f, bc.y + br * 0.36f)
            lineTo(bc.x + br * 0.48f, bc.y - br * 0.34f)
        }
        drawPath(check, Color.White, style = Stroke(width = (br * 0.34f).coerceAtLeast(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawMiniKeyIcon(center: Offset, size: Float, pulsePhase: Float = 0f) {
    val discR = size * 0.78f
    drawCircle(color = Color(0x45694004), radius = discR + 2f, center = center + Offset(0f, 2f))
    drawCircle(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFCE0), Color(0xFFFFE57F), Color(0xFFF3B71F)), center.y - discR, center.y + discR),
        radius = discR,
        center = center,
    )
    drawCircle(color = Color(0xFF9C6605), radius = discR, center = center, style = Stroke(width = 2.4f))

    // Periodic diagonal metallic glint sweep across key badge
    val glintPos = ((pulsePhase * 0.72f) % 1f)
    if (glintPos < 0.45f) {
        val norm = glintPos / 0.45f
        val gx = center.x - discR * 0.85f + norm * discR * 1.7f
        drawLine(
            color = Color(0xAAFFFFFF),
            start = Offset(gx - discR * 0.22f, center.y + discR * 0.55f),
            end = Offset(gx + discR * 0.22f, center.y - discR * 0.55f),
            strokeWidth = (size * 0.16f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
        )
    }

    val keyDark = Color(0xFF6B4102)
    val head = Offset(center.x - size * 0.24f, center.y)
    drawCircle(color = keyDark, radius = size * 0.28f, center = head, style = Stroke(width = (size * 0.16f).coerceAtLeast(2.4f)))
    drawLine(keyDark, Offset(head.x + size * 0.24f, center.y), Offset(center.x + size * 0.50f, center.y), (size * 0.17f).coerceAtLeast(2.5f), StrokeCap.Round)
    drawLine(keyDark, Offset(center.x + size * 0.26f, center.y), Offset(center.x + size * 0.26f, center.y + size * 0.25f), (size * 0.14f).coerceAtLeast(2.1f), StrokeCap.Round)
    drawLine(keyDark, Offset(center.x + size * 0.45f, center.y), Offset(center.x + size * 0.45f, center.y + size * 0.22f), (size * 0.14f).coerceAtLeast(2.1f), StrokeCap.Round)
}

fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + radius * 0.20f, center.y - radius * 0.20f, center.x + radius, center.y)
        quadraticTo(center.x + radius * 0.20f, center.y + radius * 0.20f, center.x, center.y + radius)
        quadraticTo(center.x - radius * 0.20f, center.y + radius * 0.20f, center.x - radius, center.y)
        quadraticTo(center.x - radius * 0.20f, center.y - radius * 0.20f, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

/**
 * Bright golden key & sparkle trail arcing from a bloomed Key Pot to unlock a vine-locked flower.
 */
fun DrawScope.drawKeyUnlockTrail(
    start: Offset,
    end: Offset,
    progress: Float,
) {
    val p = progress.coerceIn(0f, 1f)
    if (p <= 0f || p >= 1f) return
    val ctrl = Offset((start.x + end.x) * 0.5f, minOf(start.y, end.y) - 90f)
    fun bezier(t: Float): Offset {
        val inv = 1f - t
        return Offset(
            inv * inv * start.x + 2f * inv * t * ctrl.x + t * t * end.x,
            inv * inv * start.y + 2f * inv * t * ctrl.y + t * t * end.y,
        )
    }

    // Trailing golden sparkles behind flying key
    for (i in 0..7) {
        val tt = (p - i * 0.045f).coerceIn(0f, 1f)
        if (tt <= 0f) continue
        val pt = bezier(tt)
        val a = (1f - i / 8f) * (1f - p * 0.25f)
        drawFourPointStar(pt, (11f - i * 1.1f).coerceAtLeast(2.5f), Color(0xFFFFE57F).copy(alpha = a))
    }

    val cur = bezier(p)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xBBFFF5B8), Color(0x55FFD13B), Color.Transparent), cur, 32f),
        radius = 32f,
        center = cur,
    )
    drawMiniKeyIcon(cur, 20f, p)
}

fun DrawScope.drawCheckmarkCircle(center: Offset, radius: Float, alpha: Float = 1f) {
    if (alpha <= 0.02f) return
    drawCircle(color = Color.White.copy(alpha = alpha), radius = radius + 3f, center = center)
    drawCircle(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF47C978).copy(alpha = alpha), ValidGreenBorder.copy(alpha = alpha)),
            center.y - radius,
            center.y + radius,
        ),
        radius = radius,
        center = center,
    )
    val check = Path().apply {
        moveTo(center.x - radius * 0.44f, center.y + radius * 0.04f)
        lineTo(center.x - radius * 0.12f, center.y + radius * 0.36f)
        lineTo(center.x + radius * 0.46f, center.y - radius * 0.34f)
    }
    drawPath(
        check,
        Color.White.copy(alpha = alpha),
        style = Stroke(width = (radius * 0.32f).coerceAtLeast(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

fun DrawScope.drawFlowerNode(
    center: Offset,
    radius: Float,
    flower: Flower,
    isHighlighted: Boolean = false,
    pulsePhase: Float = 0f,
    scaleMultiplier: Float = 1f,
    alpha: Float = 1f,
) {
    val r = radius * scaleMultiplier
    if (r <= 1f || alpha <= 0.01f) return

    if (isHighlighted && alpha >= 0.9f) {
        val auraR = r * (1.42f + 0.12f * sin(pulsePhase * 2f * PI.toFloat()))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x96FFE47A), Color(0x3DFFD142), Color.Transparent),
                center,
                auraR,
            ),
            radius = auraR,
            center = center,
        )
    }

    if (alpha >= 0.9f) {
        drawCircle(
            color = if (isHighlighted) Color(0x38281A08) else Color(0x20281A08),
            radius = r * 0.88f,
            center = center + Offset(0f, if (isHighlighted) r * 0.25f else r * 0.12f),
        )
    }

    if (flower.isMystery) {
        drawMysteryFlower(center, r, alpha)
    } else {
        drawFlowerBlossom(center, r, flower.color, alpha = alpha)
    }

    if (alpha >= 0.85f) {
        flower.lockKeyColor?.let { keyColor ->
            drawVineLockOverlay(center, r, keyColor, pulsePhase)
        }
    }
}

/**
 * Renders all 8 distinct custom botanical flower species with optional alpha (for hover ghost previews).
 */
fun DrawScope.drawFlowerBlossom(
    center: Offset,
    radius: Float,
    color: FlowerColor,
    subtleOutline: Boolean = true,
    alpha: Float = 1f,
) {
    val gradient = Brush.radialGradient(
        colors = listOf(
            color.lightColor.copy(alpha = alpha),
            color.midColor.copy(alpha = alpha),
            color.darkColor.copy(alpha = alpha),
        ),
        center = center + Offset(-radius * 0.16f, -radius * 0.16f),
        radius = radius * 1.15f,
    )
    val outline = color.darkColor.copy(alpha = 0.55f * alpha)
    val stroke = Stroke(width = (radius * 0.06f).coerceAtLeast(1.0f), join = StrokeJoin.Round)

    when (color) {
        FlowerColor.LIGHT_BLUE -> {
            for (i in 0 until 6) {
                withTransform({ rotate(i * 60f, center) }) {
                    drawOval(gradient, Offset(center.x - radius * 0.25f, center.y - radius * 0.99f), Size(radius * 0.50f, radius * 0.84f))
                    if (subtleOutline) drawOval(outline, Offset(center.x - radius * 0.25f, center.y - radius * 0.99f), Size(radius * 0.50f, radius * 0.84f), style = stroke)
                }
            }
            drawStar(center, radius * 0.34f, radius * 0.17f, 5, color.centerColor.copy(alpha = alpha))
            drawCircle(Color(0xFFD99B00).copy(alpha = alpha), radius * 0.11f, center)
        }
        FlowerColor.DARK_BLUE -> {
            for (i in 0 until 5) {
                val a = (i * 72f - 90f) * PI / 180.0
                val pt = Offset(center.x + (radius * 0.45f * cos(a)).toFloat(), center.y + (radius * 0.45f * sin(a)).toFloat())
                drawCircle(gradient, radius * 0.46f, pt)
                if (subtleOutline) drawCircle(outline, radius * 0.46f, pt, style = stroke)
            }
            drawCircle(Color(0x38FFFFFF).copy(alpha = 0.22f * alpha), radius * 0.36f, center)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFF2A6).copy(alpha = alpha), color.centerColor.copy(alpha = alpha), Color(0xFFC98B06).copy(alpha = alpha)), center, radius * 0.28f),
                radius * 0.26f, center,
            )
        }
        FlowerColor.GREEN -> {
            for (i in 0 until 4) {
                withTransform({ rotate(i * 90f + 45f, center) }) {
                    val leaf = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.50f, center.y - radius * 0.25f, center.x - radius * 0.45f, center.y - radius * 0.80f, center.x, center.y - radius * 1.02f)
                        cubicTo(center.x + radius * 0.45f, center.y - radius * 0.80f, center.x + radius * 0.50f, center.y - radius * 0.25f, center.x, center.y)
                        close()
                    }
                    drawPath(leaf, color.darkColor.copy(alpha = alpha))
                    drawPath(leaf, gradient)
                    if (subtleOutline) drawPath(leaf, outline, style = stroke)
                }
            }
            for (i in 0 until 4) {
                withTransform({ rotate(i * 90f, center) }) {
                    val leaf = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.34f, center.y - radius * 0.20f, center.x - radius * 0.32f, center.y - radius * 0.65f, center.x, center.y - radius * 0.84f)
                        cubicTo(center.x + radius * 0.32f, center.y - radius * 0.65f, center.x + radius * 0.34f, center.y - radius * 0.20f, center.x, center.y)
                        close()
                    }
                    drawPath(leaf, Brush.radialGradient(listOf(color.lightColor.copy(alpha = alpha), color.midColor.copy(alpha = alpha)), center, radius * 0.85f))
                    if (subtleOutline) drawPath(leaf, color.darkColor.copy(alpha = 0.45f * alpha), style = stroke)
                }
            }
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFF0A8).copy(alpha = alpha), color.centerColor.copy(alpha = alpha), Color(0xFFD96D00).copy(alpha = alpha)), center, radius * 0.28f),
                radius * 0.26f, center,
            )
        }
        FlowerColor.ORANGE -> {
            for (i in 0 until 5) {
                withTransform({ rotate(i * 72f, center) }) {
                    val petal = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.42f, center.y - radius * 0.28f, center.x - radius * 0.42f, center.y - radius * 0.90f, center.x, center.y - radius * 0.96f)
                        cubicTo(center.x + radius * 0.42f, center.y - radius * 0.90f, center.x + radius * 0.42f, center.y - radius * 0.28f, center.x, center.y)
                        close()
                    }
                    drawPath(petal, gradient)
                    if (subtleOutline) drawPath(petal, outline, style = stroke)
                    drawLine(Color(0x45FFF3D1).copy(alpha = 0.27f * alpha), Offset(center.x, center.y - radius * 0.25f), Offset(center.x, center.y - radius * 0.66f), (radius * 0.055f).coerceAtLeast(1f), StrokeCap.Round)
                }
            }
            drawCircle(Color(0xFFD96A00).copy(alpha = alpha), radius * 0.28f, center)
            drawCircle(color.centerColor.copy(alpha = alpha), radius * 0.19f, center)
        }
        FlowerColor.RED -> {
            for (i in 0 until 5) {
                withTransform({ rotate(i * 72f + 18f, center) }) {
                    val ruffle = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.48f, center.y - radius * 0.18f, center.x - radius * 0.56f, center.y - radius * 0.80f, center.x - radius * 0.22f, center.y - radius * 0.94f)
                        quadraticTo(center.x, center.y - radius * 0.80f, center.x + radius * 0.22f, center.y - radius * 0.94f)
                        cubicTo(center.x + radius * 0.56f, center.y - radius * 0.80f, center.x + radius * 0.48f, center.y - radius * 0.18f, center.x, center.y)
                        close()
                    }
                    drawPath(ruffle, gradient)
                    if (subtleOutline) drawPath(ruffle, outline, style = stroke)
                }
            }
            drawCircle(color.centerColor.copy(alpha = alpha), radius * 0.27f, center)
            for (i in 0 until 6) {
                val a = i * 60.0 * PI / 180.0
                drawCircle(Color(0xFFFFD85A).copy(alpha = alpha), radius * 0.055f, Offset(center.x + (radius * 0.16f * cos(a)).toFloat(), center.y + (radius * 0.16f * sin(a)).toFloat()))
            }
            drawCircle(Color(0xFFFFE77A).copy(alpha = alpha), radius * 0.07f, center)
        }
        FlowerColor.PINK -> {
            for (i in 0 until 5) {
                withTransform({ rotate(i * 72f - 18f, center) }) {
                    val sakura = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.44f, center.y - radius * 0.22f, center.x - radius * 0.46f, center.y - radius * 0.86f, center.x - radius * 0.14f, center.y - radius * 0.98f)
                        lineTo(center.x, center.y - radius * 0.82f)
                        lineTo(center.x + radius * 0.14f, center.y - radius * 0.98f)
                        cubicTo(center.x + radius * 0.46f, center.y - radius * 0.86f, center.x + radius * 0.44f, center.y - radius * 0.22f, center.x, center.y)
                        close()
                    }
                    drawPath(sakura, gradient)
                    if (subtleOutline) drawPath(sakura, outline, style = stroke)
                }
            }
            drawCircle(color.centerColor.copy(alpha = alpha), radius * 0.24f, center)
            drawCircle(Color(0xFFD94A82).copy(alpha = alpha), radius * 0.11f, center)
            for (i in 0 until 5) {
                val a = i * 72.0 * PI / 180.0
                drawCircle(Color(0xFFFFF4FA).copy(alpha = alpha), radius * 0.045f, Offset(center.x + (radius * 0.18f * cos(a)).toFloat(), center.y + (radius * 0.18f * sin(a)).toFloat()))
            }
        }
        FlowerColor.PURPLE -> {
            for (i in 0 until 5) {
                val a = (i * 72f - 54f) * PI / 180.0
                val pt = Offset(center.x + (radius * 0.46f * cos(a)).toFloat(), center.y + (radius * 0.46f * sin(a)).toFloat())
                drawCircle(gradient, radius * 0.44f, pt)
                if (subtleOutline) drawCircle(outline, radius * 0.44f, pt, style = stroke)
            }
            drawCircle(Color(0x36FFFFFF).copy(alpha = 0.21f * alpha), radius * 0.34f, center)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFF9A8).copy(alpha = alpha), color.centerColor.copy(alpha = alpha), Color(0xFFD9A300).copy(alpha = alpha)), center, radius * 0.26f),
                radius * 0.25f, center,
            )
        }
        FlowerColor.YELLOW -> {
            for (i in 0 until 10) {
                withTransform({ rotate(i * 36f, center) }) {
                    val petal = Path().apply {
                        moveTo(center.x, center.y - radius * 0.18f)
                        quadraticTo(center.x - radius * 0.20f, center.y - radius * 0.62f, center.x, center.y - radius * 1.00f)
                        quadraticTo(center.x + radius * 0.20f, center.y - radius * 0.62f, center.x, center.y - radius * 0.18f)
                        close()
                    }
                    drawPath(petal, gradient)
                    if (subtleOutline) drawPath(petal, outline, style = Stroke(width = (radius * 0.045f).coerceAtLeast(0.9f)))
                }
            }
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF945D30).copy(alpha = alpha), color.centerColor.copy(alpha = alpha), Color(0xFF3E200B).copy(alpha = alpha)), center + Offset(-radius * 0.06f, -radius * 0.06f), radius * 0.38f),
                radius * 0.34f, center,
            )
            for (i in 0 until 8) {
                val a = i * 45.0 * PI / 180.0
                drawCircle(Color(0x88E8AF6A).copy(alpha = 0.53f * alpha), radius * 0.04f, Offset(center.x + (radius * 0.19f * cos(a)).toFloat(), center.y + (radius * 0.19f * sin(a)).toFloat()))
            }
        }
    }
}

private fun DrawScope.drawStar(center: Offset, outerR: Float, innerR: Float, points: Int, fill: Color) {
    val path = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val a = (i * 180.0 / points - 90.0) * PI / 180.0
        val px = center.x + (r * cos(a)).toFloat()
        val py = center.y + (r * sin(a)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, fill)
}

fun DrawScope.drawMysteryFlower(center: Offset, radius: Float, alpha: Float = 1f) {
    val cloudBrush = Brush.radialGradient(
        listOf(Color(0xFFFFFFFF).copy(alpha = alpha), Color(0xFFF3F8FD).copy(alpha = alpha), Color(0xFFD5E6F6).copy(alpha = alpha)),
        center + Offset(-radius * 0.2f, -radius * 0.2f),
        radius * 1.25f,
    )
    for (i in 0 until 6) {
        val a = i * 60.0 * PI / 180.0
        val pt = Offset(center.x + (radius * 0.45f * cos(a)).toFloat(), center.y + (radius * 0.45f * sin(a)).toFloat())
        if (alpha >= 0.9f) drawCircle(Color(0x457DAFD8), radius * 0.45f, Offset(pt.x, pt.y + 2f))
        drawCircle(cloudBrush, radius * 0.44f, pt)
    }
    drawCircle(cloudBrush, radius * 0.62f, center)
    drawCircle(Color(0x70589AD0).copy(alpha = 0.44f * alpha), radius * 0.62f, center, style = Stroke(width = (radius * 0.06f).coerceAtLeast(1.2f)))
    if (alpha >= 0.6f) {
        val paint = Paint().apply {
            color = android.graphics.Color.argb((255 * alpha).toInt(), 41, 139, 214)
            textAlign = Paint.Align.CENTER
            textSize = radius * 1.15f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        }
        val baseline = center.y - (paint.descent() + paint.ascent()) / 2f
        drawContext.canvas.nativeCanvas.drawText("?", center.x, baseline, paint)
    }
}

fun DrawScope.drawVineLockOverlay(center: Offset, radius: Float, keyColor: FlowerColor, pulsePhase: Float = 0f) {
    val vineStroke = (radius * 0.16f).coerceAtLeast(3f)
    val vineHighlight = (radius * 0.07f).coerceAtLeast(1.4f)
    val v1 = Path().apply {
        moveTo(center.x - radius * 0.90f, center.y - radius * 0.72f)
        quadraticTo(center.x, center.y - radius * 0.12f, center.x + radius * 0.90f, center.y + radius * 0.68f)
    }
    val v2 = Path().apply {
        moveTo(center.x + radius * 0.90f, center.y - radius * 0.66f)
        quadraticTo(center.x, center.y + radius * 0.15f, center.x - radius * 0.88f, center.y + radius * 0.74f)
    }
    listOf(v1, v2).forEach { p ->
        drawPath(p, VineGreen, style = Stroke(width = vineStroke, cap = StrokeCap.Round))
        drawPath(p, VineLight, style = Stroke(width = vineHighlight, cap = StrokeCap.Round))
    }
    val lockCenter = Offset(center.x, center.y + radius * 0.12f)
    val lockR = radius * 0.40f
    val shimmer = 0.5f + 0.5f * sin(pulsePhase * 2f * PI.toFloat())
    // Subtle golden shimmer linking padlock directly to the glowing Key Pot
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x99FFE066).copy(alpha = 0.35f + 0.45f * shimmer), Color.Transparent),
            lockCenter,
            lockR * 1.95f,
        ),
        radius = lockR * 1.95f,
        center = lockCenter,
    )
    drawArc(
        color = Color(0xFF9C6B14),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(lockCenter.x - lockR * 0.58f, lockCenter.y - lockR * 1.48f),
        size = Size(lockR * 1.16f, lockR * 1.24f),
        style = Stroke(width = (lockR * 0.28f).coerceAtLeast(2.6f), cap = StrokeCap.Round),
    )
    drawCircle(Color(0xFF6B4102), lockR + 2.4f, lockCenter)
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFF0A8), GoldStar, keyColor.midColor), lockCenter, lockR * 1.35f),
        lockR,
        lockCenter,
    )
    drawCircle(Color(0xEE3D2202), lockR * 0.21f, Offset(lockCenter.x, lockCenter.y - lockR * 0.10f))
    drawLine(Color(0xEE3D2202), Offset(lockCenter.x, lockCenter.y), Offset(lockCenter.x, lockCenter.y + lockR * 0.36f), (lockR * 0.20f).coerceAtLeast(2f), StrokeCap.Round)
    if (shimmer > 0.65f) {
        drawFourPointStar(
            center = lockCenter + Offset(lockR * 0.68f, -lockR * 0.72f),
            radius = lockR * 0.48f * shimmer,
            color = Color(0xFFFFFBE6),
        )
    }
}

fun DrawScope.drawHintArrow(start: Offset, end: Offset, phase: Float) {
    val midX = (start.x + end.x) / 2f
    val arcLift = (kotlin.math.abs(end.x - start.x) * 0.32f).coerceIn(50f, 120f)
    val ctrlY = minOf(start.y, end.y) - arcLift
    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(midX, ctrlY, end.x, end.y)
    }
    drawPath(path, GoldGlow.copy(alpha = 0.45f), style = Stroke(width = 16f, cap = StrokeCap.Round))
    drawPath(path, ValidGreenBorder, style = Stroke(width = 6.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f), -phase * 52f)))
    val angle = kotlin.math.atan2((end.y - ctrlY).toDouble(), (end.x - midX).toDouble()).toFloat()
    val headLen = 20f
    val arrow = Path().apply {
        moveTo(end.x, end.y)
        lineTo(end.x - headLen * cos(angle - 0.55f), end.y - headLen * sin(angle - 0.55f))
        moveTo(end.x, end.y)
        lineTo(end.x - headLen * cos(angle + 0.55f), end.y - headLen * sin(angle + 0.55f))
    }
    drawPath(arrow, ValidGreenBorder, style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

fun DrawScope.drawSparkleBurst(
    center: Offset,
    progress: Float,
    color: Color,
    maxRadius: Float,
    count: Int = 10,
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    if (alpha <= 0.02f) return
    val dist = maxRadius * progress
    for (i in 0 until count) {
        val a = (i * 360.0 / count + progress * 24.0) * PI / 180.0
        val px = center.x + (dist * cos(a)).toFloat()
        val py = center.y + (dist * sin(a)).toFloat()
        val starR = (8f * (1f - progress * 0.6f)).coerceAtLeast(1.5f)
        drawCircle(if (i % 2 == 0) GoldGlow.copy(alpha = alpha) else color.copy(alpha = alpha), starR, Offset(px, py))
    }
}

/**
 * Drifting mini colored petals bursting outward from a flower drop connection point.
 */
fun DrawScope.drawLandingPetalBurst(
    center: Offset,
    progress: Float,
    color: FlowerColor,
    maxDistance: Float,
    petalCount: Int = 6,
) {
    val alpha = (1f - progress * progress).coerceIn(0f, 1f)
    if (alpha <= 0.02f) return
    for (i in 0 until petalCount) {
        val angleDeg = i * (360f / petalCount) + 18f
        val angleRad = angleDeg * PI / 180.0
        val dist = maxDistance * (0.28f + 0.82f * progress)
        val driftDown = progress * progress * 34f
        val px = center.x + (dist * cos(angleRad)).toFloat()
        val py = center.y + (dist * sin(angleRad)).toFloat() + driftDown
        val pw = (14f * (1f - progress * 0.35f)).coerceAtLeast(4f)
        val ph = pw * 0.60f
        withTransform({
            translate(px, py)
            rotate(angleDeg + progress * 140f, Offset.Zero)
        }) {
            drawOval(
                color = if (i % 2 == 0) color.lightColor.copy(alpha = alpha) else color.midColor.copy(alpha = alpha),
                topLeft = Offset(-pw / 2f, -ph / 2f),
                size = Size(pw, ph),
            )
        }
    }
}
