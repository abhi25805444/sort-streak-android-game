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
import com.example.ui.theme.JuteDark
import com.example.ui.theme.JuteLight
import com.example.ui.theme.JuteMid
import com.example.ui.theme.ValidGreenBorder
import com.example.ui.theme.VineGreen
import com.example.ui.theme.VineLight
import com.example.ui.theme.WoodDark
import com.example.ui.theme.WoodGrain
import com.example.ui.theme.WoodMid
import com.example.ui.theme.WoodTop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Horizontal carved wooden shelf with grain stripes, brass end caps, and eyelet rings.
 */
fun DrawScope.drawWoodenRack(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    ropeXs: List<Float>,
    eyeletRadius: Float,
) {
    drawRoundRect(
        color = Color(0x2B3A2612),
        topLeft = Offset(left + 2f, top + height * 0.25f),
        size = Size(width - 4f, height * 0.98f),
        cornerRadius = CornerRadius(height * 0.45f, height * 0.45f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(WoodTop, WoodMid, WoodDark), top, top + height),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(height * 0.42f, height * 0.42f),
    )
    floatArrayOf(0.24f, 0.45f, 0.66f, 0.81f).forEachIndexed { idx, frac ->
        val yBase = top + height * frac
        val grain = Path().apply {
            moveTo(left + height * 0.45f, yBase)
            val segments = 5
            val step = (width - height * 0.9f) / segments
            for (s in 1..segments) {
                val x1 = left + height * 0.45f + (s - 0.5f) * step
                val x2 = left + height * 0.45f + s * step
                val wave = if ((s + idx) % 2 == 0) -height * 0.06f else height * 0.06f
                quadraticTo(x1, yBase + wave, x2, yBase)
            }
        }
        drawPath(
            path = grain,
            color = WoodGrain,
            style = Stroke(width = (height * 0.055f).coerceAtLeast(1.2f), cap = StrokeCap.Round),
        )
    }
    drawLine(
        color = Color(0x55FFE6BF),
        start = Offset(left + height * 0.45f, top + height * 0.14f),
        end = Offset(left + width - height * 0.45f, top + height * 0.14f),
        strokeWidth = (height * 0.09f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
    )
    val capW = height * 0.34f
    listOf(left + height * 0.18f, left + width - height * 0.18f - capW).forEach { capX ->
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(BrassEyelet, BrassEyeletDark), top + height * 0.08f, top + height * 0.92f),
            topLeft = Offset(capX, top + height * 0.08f),
            size = Size(capW, height * 0.84f),
            cornerRadius = CornerRadius(capW * 0.4f, capW * 0.4f),
        )
    }
    drawRoundRect(
        color = Color(0x503A200D),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(height * 0.42f, height * 0.42f),
        style = Stroke(width = 2f),
    )
    ropeXs.forEach { rx ->
        val ey = top + height + eyeletRadius * 0.18f
        drawRoundRect(
            color = BrassEyeletDark,
            topLeft = Offset(rx - eyeletRadius * 0.72f, top + height - eyeletRadius * 0.38f),
            size = Size(eyeletRadius * 1.44f, eyeletRadius * 0.62f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawCircle(
            color = Color(0x402E1C0A),
            radius = eyeletRadius + 1.5f,
            center = Offset(rx, ey + 2f),
            style = Stroke(width = eyeletRadius * 0.46f),
        )
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFF6DF9E), BrassEyelet, BrassEyeletDark),
                Offset(rx - eyeletRadius, ey - eyeletRadius),
                Offset(rx + eyeletRadius, ey + eyeletRadius),
            ),
            radius = eyeletRadius,
            center = Offset(rx, ey),
            style = Stroke(width = eyeletRadius * 0.44f),
        )
    }
}

/**
 * Vertical braided jute ribbon with diagonal twist shading and bottom wooden knot ball.
 */
fun DrawScope.drawBraidedRope(
    x: Float,
    topY: Float,
    bottomY: Float,
    ropeWidth: Float,
    isBuffer: Boolean = false,
) {
    val halfW = ropeWidth / 2f
    val ropeHeight = (bottomY - topY).coerceAtLeast(10f)
    drawRoundRect(
        color = Color(0x1E3D2A15),
        topLeft = Offset(x - halfW + 2.5f, topY + 2f),
        size = Size(ropeWidth, ropeHeight),
        cornerRadius = CornerRadius(halfW, halfW),
    )
    val baseColors = if (isBuffer) {
        listOf(Color(0xFFCBC4B4), Color(0xFFFBF8F0), Color(0xFFE6DEC9), Color(0xFFB5AE9D))
    } else {
        listOf(JuteDark, JuteLight, JuteMid, JuteDark)
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(baseColors, x - halfW, x + halfW),
        topLeft = Offset(x - halfW, topY),
        size = Size(ropeWidth, ropeHeight),
        cornerRadius = CornerRadius(halfW, halfW),
    )
    val step = (ropeWidth * 1.18f).coerceAtLeast(7f)
    var y = topY + step * 0.4f
    while (y < bottomY - step * 0.35f) {
        drawLine(
            color = if (isBuffer) Color(0x3A8A8272) else Color(0x5A5B4021),
            start = Offset(x - halfW * 0.85f, y - step * 0.25f),
            end = Offset(x + halfW * 0.85f, y + step * 0.35f),
            strokeWidth = (ropeWidth * 0.16f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round,
        )
        y += step
    }
    val knotRadius = ropeWidth * 1.15f
    val knotCenter = Offset(x, bottomY + knotRadius * 0.50f)
    drawCircle(
        color = Color(0x283A2612),
        radius = knotRadius * 1.02f,
        center = knotCenter + Offset(1.5f, 3f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (isBuffer) listOf(Color(0xFFFFFFFF), Color(0xFFE5DFCE), Color(0xFFB5AA94))
            else listOf(WoodTop, WoodMid, WoodDark),
            center = knotCenter + Offset(-knotRadius * 0.3f, -knotRadius * 0.32f),
            radius = knotRadius * 1.45f,
        ),
        radius = knotRadius,
        center = knotCenter,
    )
    drawCircle(
        color = Color(0x55FFFFFF),
        radius = knotRadius * 0.26f,
        center = knotCenter + Offset(-knotRadius * 0.32f, -knotRadius * 0.32f),
    )
}

/**
 * Draws either a gleaming White Buffer ceramic pot OR a Colored Target ceramic pot.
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
        val haloRadius = maxOf(potWidth, potHeight) * (0.72f + 0.06f * sin(pulsePhase * 2f * PI.toFloat()))
        val haloCenter = Offset(centerX, bottomY - potHeight * 0.56f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x55FFD65A), Color(0x22FFD65A), Color.Transparent),
                haloCenter,
                haloRadius * 1.25f,
            ),
            radius = haloRadius * 1.25f,
            center = haloCenter,
        )
        drawCircle(
            color = GoldStar,
            radius = haloRadius,
            center = haloCenter,
            style = Stroke(
                width = 4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(11f, 8f), pulsePhase * 40f),
            ),
        )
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
    )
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
) {
    val rimHeight = potHeight * 0.26f
    val bodyTopY = bottomY - potHeight + rimHeight * 0.65f
    val bodyBottomWidth = potWidth * 0.68f
    val bodyTopWidth = potWidth * 0.90f

    // 3 blooming stems sprouting out of completed pots
    if (isBloomed && emblemColor != null) {
        val soilY = bottomY - potHeight + rimHeight * 0.3f
        listOf(
            Triple(-potWidth * 0.25f, -potHeight * 0.66f, -18f),
            Triple(0f, -potHeight * 0.88f, 0f),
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
                style = Stroke(width = (potWidth * 0.08f).coerceAtLeast(2.2f), cap = StrokeCap.Round),
            )
            drawFlowerBlossom(
                center = Offset(endX, endY),
                radius = potWidth * (if (idx == 1) 0.24f else 0.19f),
                color = emblemColor,
                subtleOutline = false,
            )
        }
    }

    // Contact shadow
    drawOval(
        color = Color(0x30331D0A),
        topLeft = Offset(centerX - bodyBottomWidth * 0.62f, bottomY - 4f),
        size = Size(bodyBottomWidth * 1.24f, 8f),
    )

    // Soil peeking inside rim
    drawOval(
        color = if (emblemColor == null) Color(0xFFDFD7C5) else Color(0xFF4B3221),
        topLeft = Offset(centerX - potWidth * 0.39f, bottomY - potHeight + 1f),
        size = Size(potWidth * 0.78f, rimHeight * 0.56f),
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

    // Rim collar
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
    // Specular glaze streak
    drawLine(
        color = Color(0x55FFFFFF),
        start = Offset(centerX - bodyTopWidth * 0.28f, bodyTopY + potHeight * 0.18f),
        end = Offset(centerX - bodyBottomWidth * 0.27f, bottomY - potHeight * 0.20f),
        strokeWidth = (potWidth * 0.08f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
    )

    // Center emblem
    val emblemCenter = Offset(centerX, bodyTopY + (bottomY - bodyTopY) * 0.48f)
    when {
        isKeyPot -> drawMiniKeyIcon(emblemCenter, potWidth * 0.28f)
        emblemColor == null -> {
            // Subtle white buffer tray emblem (dashed white-sage ring)
            drawCircle(
                color = Color(0xFF8CA093),
                radius = potWidth * 0.15f,
                center = emblemCenter,
                style = Stroke(
                    width = 2.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)),
                ),
            )
        }
        else -> {
            drawCircle(
                color = Color(0x45FFFFFF),
                radius = potWidth * 0.18f,
                center = emblemCenter,
            )
            drawFlowerBlossom(
                center = emblemCenter,
                radius = potWidth * 0.155f,
                color = emblemColor,
                subtleOutline = false,
            )
        }
    }

    // Matching progress dots (up to 6 tiny pips around base rim) when active colored target pot
    if (fillCount in 0..6 && !isBloomed && potWidth >= 48f) {
        val pipR = (potWidth * 0.042f).coerceAtLeast(2.2f)
        val totalSpan = potWidth * 0.56f
        val step = totalSpan / 5f
        val pipY = bottomY - pipR * 2.2f
        for (i in 0 until 6) {
            val px = centerX - totalSpan / 2f + i * step
            drawCircle(
                color = if (i < fillCount) Color(0xFFFDF8EC) else Color(0x5522160A),
                radius = pipR,
                center = Offset(px, pipY),
            )
        }
    }

    // Green checkmark badge for completed pots
    if (isBloomed && potWidth >= 36f) {
        val br = (potWidth * 0.20f).coerceAtLeast(7f)
        val bc = Offset(centerX + bodyBottomWidth * 0.44f, bottomY - br * 0.36f)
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

private fun DrawScope.drawMiniKeyIcon(center: Offset, size: Float) {
    drawCircle(color = Color(0xEEFFF5CE), radius = size * 0.72f, center = center)
    drawCircle(color = GoldStar, radius = size * 0.72f, center = center, style = Stroke(width = 2.2f))
    val head = Offset(center.x - size * 0.22f, center.y)
    drawCircle(color = Color(0xFF9C6605), radius = size * 0.25f, center = head, style = Stroke(width = (size * 0.14f).coerceAtLeast(2f)))
    drawLine(Color(0xFF9C6605), Offset(head.x + size * 0.24f, center.y), Offset(center.x + size * 0.46f, center.y), (size * 0.15f).coerceAtLeast(2f), StrokeCap.Round)
    drawLine(Color(0xFF9C6605), Offset(center.x + size * 0.25f, center.y), Offset(center.x + size * 0.25f, center.y + size * 0.22f), (size * 0.13f).coerceAtLeast(1.8f), StrokeCap.Round)
    drawLine(Color(0xFF9C6605), Offset(center.x + size * 0.42f, center.y), Offset(center.x + size * 0.42f, center.y + size * 0.20f), (size * 0.13f).coerceAtLeast(1.8f), StrokeCap.Round)
}

fun DrawScope.drawCheckmarkCircle(center: Offset, radius: Float) {
    drawCircle(color = Color.White, radius = radius + 3f, center = center)
    drawCircle(
        brush = Brush.verticalGradient(listOf(Color(0xFF47C978), ValidGreenBorder), center.y - radius, center.y + radius),
        radius = radius,
        center = center,
    )
    val check = Path().apply {
        moveTo(center.x - radius * 0.44f, center.y + radius * 0.04f)
        lineTo(center.x - radius * 0.12f, center.y + radius * 0.36f)
        lineTo(center.x + radius * 0.46f, center.y - radius * 0.34f)
    }
    drawPath(check, Color.White, style = Stroke(width = (radius * 0.32f).coerceAtLeast(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

fun DrawScope.drawFlowerNode(
    center: Offset,
    radius: Float,
    flower: Flower,
    isHighlighted: Boolean = false,
    pulsePhase: Float = 0f,
    scaleMultiplier: Float = 1f,
) {
    val r = radius * scaleMultiplier
    if (r <= 1f) return

    if (isHighlighted) {
        val auraR = r * (1.42f + 0.12f * sin(pulsePhase * 2f * PI.toFloat()))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x90FFE47A), Color(0x38FFD142), Color.Transparent),
                center,
                auraR,
            ),
            radius = auraR,
            center = center,
        )
    }

    drawCircle(
        color = if (isHighlighted) Color(0x36281A08) else Color(0x20281A08),
        radius = r * 0.88f,
        center = center + Offset(0f, if (isHighlighted) r * 0.25f else r * 0.12f),
    )

    if (flower.isMystery) {
        drawMysteryFlower(center, r)
    } else {
        drawFlowerBlossom(center, r, flower.color)
    }

    flower.lockKeyColor?.let { keyColor ->
        drawVineLockOverlay(center, r, keyColor)
    }
}

/**
 * Renders all 8 distinct custom botanical flower species with rich radial shading.
 */
fun DrawScope.drawFlowerBlossom(
    center: Offset,
    radius: Float,
    color: FlowerColor,
    subtleOutline: Boolean = true,
) {
    val gradient = Brush.radialGradient(
        colors = listOf(color.lightColor, color.midColor, color.darkColor),
        center = center + Offset(-radius * 0.16f, -radius * 0.16f),
        radius = radius * 1.15f,
    )
    val outline = color.darkColor.copy(alpha = 0.55f)
    val stroke = Stroke(width = (radius * 0.06f).coerceAtLeast(1.0f), join = StrokeJoin.Round)

    when (color) {
        // 1. lightBlue: 6-petal sky-blue daisy with yellow star center
        FlowerColor.LIGHT_BLUE -> {
            for (i in 0 until 6) {
                val deg = i * 60f
                withTransform({ rotate(deg, center) }) {
                    drawOval(
                        brush = gradient,
                        topLeft = Offset(center.x - radius * 0.25f, center.y - radius * 0.99f),
                        size = Size(radius * 0.50f, radius * 0.84f),
                    )
                    if (subtleOutline) {
                        drawOval(
                            color = outline,
                            topLeft = Offset(center.x - radius * 0.25f, center.y - radius * 0.99f),
                            size = Size(radius * 0.50f, radius * 0.84f),
                            style = stroke,
                        )
                    }
                }
            }
            // Yellow 5-point star center
            drawStar(center = center, outerR = radius * 0.34f, innerR = radius * 0.17f, points = 5, fill = color.centerColor)
            drawCircle(color = Color(0xFFD99B00), radius = radius * 0.11f, center = center)
        }

        // 2. darkBlue: 5-petal royal-blue rounded blossom with golden center
        FlowerColor.DARK_BLUE -> {
            for (i in 0 until 5) {
                val a = (i * 72f - 90f) * PI / 180.0
                val px = center.x + (radius * 0.45f * cos(a)).toFloat()
                val py = center.y + (radius * 0.45f * sin(a)).toFloat()
                drawCircle(brush = gradient, radius = radius * 0.46f, center = Offset(px, py))
                if (subtleOutline) drawCircle(outline, radius * 0.46f, Offset(px, py), style = stroke)
            }
            // Inner petal sheen + golden center
            drawCircle(color = Color(0x38FFFFFF), radius = radius * 0.36f, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFF2A6), color.centerColor, Color(0xFFC98B06)),
                    center,
                    radius * 0.28f,
                ),
                radius = radius * 0.26f,
                center = center,
            )
        }

        // 3. green: layered emerald leafy-petal bloom with warm orange-yellow center
        FlowerColor.GREEN -> {
            // Back layer (4 wider pointed emerald leaves)
            for (i in 0 until 4) {
                val deg = i * 90f + 45f
                withTransform({ rotate(deg, center) }) {
                    val leaf = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.50f, center.y - radius * 0.25f, center.x - radius * 0.45f, center.y - radius * 0.80f, center.x, center.y - radius * 1.02f)
                        cubicTo(center.x + radius * 0.45f, center.y - radius * 0.80f, center.x + radius * 0.50f, center.y - radius * 0.25f, center.x, center.y)
                        close()
                    }
                    drawPath(leaf, color = color.darkColor)
                    drawPath(leaf, brush = gradient)
                    if (subtleOutline) drawPath(leaf, outline, style = stroke)
                }
            }
            // Front layer (4 rotated bright emerald inner leaves)
            for (i in 0 until 4) {
                val deg = i * 90f
                withTransform({ rotate(deg, center) }) {
                    val leaf = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.34f, center.y - radius * 0.20f, center.x - radius * 0.32f, center.y - radius * 0.65f, center.x, center.y - radius * 0.84f)
                        cubicTo(center.x + radius * 0.32f, center.y - radius * 0.65f, center.x + radius * 0.34f, center.y - radius * 0.20f, center.x, center.y)
                        close()
                    }
                    drawPath(leaf, brush = Brush.radialGradient(listOf(color.lightColor, color.midColor), center, radius * 0.85f))
                    if (subtleOutline) drawPath(leaf, color.darkColor.copy(alpha = 0.45f), style = stroke)
                }
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFF0A8), color.centerColor, Color(0xFFD96D00)), center, radius * 0.28f),
                radius = radius * 0.26f,
                center = center,
            )
        }

        // 4. orange: 5-petal tangerine flower with amber core
        FlowerColor.ORANGE -> {
            for (i in 0 until 5) {
                val deg = i * 72f
                withTransform({ rotate(deg, center) }) {
                    val petal = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.42f, center.y - radius * 0.28f, center.x - radius * 0.42f, center.y - radius * 0.90f, center.x, center.y - radius * 0.96f)
                        cubicTo(center.x + radius * 0.42f, center.y - radius * 0.90f, center.x + radius * 0.42f, center.y - radius * 0.28f, center.x, center.y)
                        close()
                    }
                    drawPath(petal, brush = gradient)
                    if (subtleOutline) drawPath(petal, outline, style = stroke)
                    // Subtle petal vein highlight
                    drawLine(
                        color = Color(0x45FFF3D1),
                        start = Offset(center.x, center.y - radius * 0.25f),
                        end = Offset(center.x, center.y - radius * 0.66f),
                        strokeWidth = (radius * 0.055f).coerceAtLeast(1f),
                        cap = StrokeCap.Round,
                    )
                }
            }
            drawCircle(color = Color(0xFFD96A00), radius = radius * 0.28f, center = center)
            drawCircle(color = color.centerColor, radius = radius * 0.19f, center = center)
        }

        // 5. red: 5-petal ruffled crimson hibiscus with dark stamen center
        FlowerColor.RED -> {
            for (i in 0 until 5) {
                val deg = i * 72f + 18f
                withTransform({ rotate(deg, center) }) {
                    val ruffle = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.48f, center.y - radius * 0.18f, center.x - radius * 0.56f, center.y - radius * 0.80f, center.x - radius * 0.22f, center.y - radius * 0.94f)
                        quadraticTo(center.x, center.y - radius * 0.80f, center.x + radius * 0.22f, center.y - radius * 0.94f)
                        cubicTo(center.x + radius * 0.56f, center.y - radius * 0.80f, center.x + radius * 0.48f, center.y - radius * 0.18f, center.x, center.y)
                        close()
                    }
                    drawPath(ruffle, brush = gradient)
                    if (subtleOutline) drawPath(ruffle, outline, style = stroke)
                }
            }
            // Dark crimson stamen center with golden pollen specks
            drawCircle(color = color.centerColor, radius = radius * 0.27f, center = center)
            for (i in 0 until 6) {
                val a = i * 60.0 * PI / 180.0
                drawCircle(
                    color = Color(0xFFFFD85A),
                    radius = radius * 0.055f,
                    center = Offset(center.x + (radius * 0.16f * cos(a)).toFloat(), center.y + (radius * 0.16f * sin(a)).toFloat()),
                )
            }
            drawCircle(color = Color(0xFFFFE77A), radius = radius * 0.07f, center = center)
        }

        // 6. pink: 5-petal cherry-blossom pink flower with soft notched tips & rose center
        FlowerColor.PINK -> {
            for (i in 0 until 5) {
                val deg = i * 72f - 18f
                withTransform({ rotate(deg, center) }) {
                    val sakura = Path().apply {
                        moveTo(center.x, center.y)
                        cubicTo(center.x - radius * 0.44f, center.y - radius * 0.22f, center.x - radius * 0.46f, center.y - radius * 0.86f, center.x - radius * 0.14f, center.y - radius * 0.98f)
                        lineTo(center.x, center.y - radius * 0.82f)
                        lineTo(center.x + radius * 0.14f, center.y - radius * 0.98f)
                        cubicTo(center.x + radius * 0.46f, center.y - radius * 0.86f, center.x + radius * 0.44f, center.y - radius * 0.22f, center.x, center.y)
                        close()
                    }
                    drawPath(sakura, brush = gradient)
                    if (subtleOutline) drawPath(sakura, outline, style = stroke)
                }
            }
            drawCircle(color = color.centerColor, radius = radius * 0.24f, center = center)
            drawCircle(color = Color(0xFFD94A82), radius = radius * 0.11f, center = center)
            for (i in 0 until 5) {
                val a = i * 72.0 * PI / 180.0
                drawCircle(
                    color = Color(0xFFFFF4FA),
                    radius = radius * 0.045f,
                    center = Offset(center.x + (radius * 0.18f * cos(a)).toFloat(), center.y + (radius * 0.18f * sin(a)).toFloat()),
                )
            }
        }

        // 7. purple: 5-petal violet bloom with bright yellow center
        FlowerColor.PURPLE -> {
            for (i in 0 until 5) {
                val a = (i * 72f - 54f) * PI / 180.0
                val px = center.x + (radius * 0.46f * cos(a)).toFloat()
                val py = center.y + (radius * 0.46f * sin(a)).toFloat()
                drawCircle(brush = gradient, radius = radius * 0.44f, center = Offset(px, py))
                if (subtleOutline) drawCircle(outline, radius * 0.44f, Offset(px, py), style = stroke)
            }
            // White delicate inner ring + bright yellow core
            drawCircle(color = Color(0x36FFFFFF), radius = radius * 0.34f, center = center)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFF9A8), color.centerColor, Color(0xFFD9A300)), center, radius * 0.26f),
                radius = radius * 0.25f,
                center = center,
            )
        }

        // 8. yellow: 10-petal golden sunflower with textured brown seed center
        FlowerColor.YELLOW -> {
            for (i in 0 until 10) {
                val deg = i * 36f
                withTransform({ rotate(deg, center) }) {
                    val petal = Path().apply {
                        moveTo(center.x, center.y - radius * 0.18f)
                        quadraticTo(center.x - radius * 0.20f, center.y - radius * 0.62f, center.x, center.y - radius * 1.00f)
                        quadraticTo(center.x + radius * 0.20f, center.y - radius * 0.62f, center.x, center.y - radius * 0.18f)
                        close()
                    }
                    drawPath(petal, brush = gradient)
                    if (subtleOutline) drawPath(petal, outline, style = Stroke(width = (radius * 0.045f).coerceAtLeast(0.9f)))
                }
            }
            // Textured brown seed disc
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF945D30), color.centerColor, Color(0xFF3E200B)),
                    center + Offset(-radius * 0.06f, -radius * 0.06f),
                    radius * 0.38f,
                ),
                radius = radius * 0.34f,
                center = center,
            )
            // Seed texture dots arranged in concentric ring
            for (i in 0 until 8) {
                val a = i * 45.0 * PI / 180.0
                drawCircle(
                    color = Color(0x88E8AF6A),
                    radius = radius * 0.04f,
                    center = Offset(center.x + (radius * 0.19f * cos(a)).toFloat(), center.y + (radius * 0.19f * sin(a)).toFloat()),
                )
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

fun DrawScope.drawMysteryFlower(center: Offset, radius: Float) {
    val cloudBrush = Brush.radialGradient(
        listOf(Color(0xFFFFFFFF), Color(0xFFF3F8FD), Color(0xFFD5E6F6)),
        center + Offset(-radius * 0.2f, -radius * 0.2f),
        radius * 1.25f,
    )
    for (i in 0 until 6) {
        val a = i * 60.0 * PI / 180.0
        val px = center.x + (radius * 0.45f * cos(a)).toFloat()
        val py = center.y + (radius * 0.45f * sin(a)).toFloat()
        drawCircle(color = Color(0x457DAFD8), radius = radius * 0.45f, center = Offset(px, py + 2f))
        drawCircle(brush = cloudBrush, radius = radius * 0.44f, center = Offset(px, py))
    }
    drawCircle(brush = cloudBrush, radius = radius * 0.62f, center = center)
    drawCircle(color = Color(0x70589AD0), radius = radius * 0.62f, center = center, style = Stroke(width = (radius * 0.06f).coerceAtLeast(1.2f)))
    val paint = Paint().apply {
        color = android.graphics.Color.rgb(41, 139, 214)
        textAlign = Paint.Align.CENTER
        textSize = radius * 1.15f
        isAntiAlias = true
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
    }
    val baseline = center.y - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText("?", center.x, baseline, paint)
}

fun DrawScope.drawVineLockOverlay(center: Offset, radius: Float, keyColor: FlowerColor) {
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
    val lockR = radius * 0.38f
    drawArc(
        color = Color(0xFF424E45),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(lockCenter.x - lockR * 0.58f, lockCenter.y - lockR * 1.48f),
        size = Size(lockR * 1.16f, lockR * 1.24f),
        style = Stroke(width = (lockR * 0.28f).coerceAtLeast(2.4f), cap = StrokeCap.Round),
    )
    drawCircle(color = Color(0xFF1F2B23), radius = lockR + 2f, center = lockCenter)
    drawCircle(
        brush = Brush.radialGradient(listOf(keyColor.lightColor, keyColor.midColor, keyColor.darkColor), lockCenter, lockR * 1.35f),
        radius = lockR,
        center = lockCenter,
    )
    drawCircle(color = Color(0xEE1F2B23), radius = lockR * 0.21f, center = Offset(lockCenter.x, lockCenter.y - lockR * 0.10f))
    drawLine(Color(0xEE1F2B23), Offset(lockCenter.x, lockCenter.y), Offset(lockCenter.x, lockCenter.y + lockR * 0.36f), (lockR * 0.20f).coerceAtLeast(2f), StrokeCap.Round)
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
    drawPath(
        path,
        ValidGreenBorder,
        style = Stroke(width = 6.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f), -phase * 52f)),
    )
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
        drawCircle(
            color = if (i % 2 == 0) GoldGlow.copy(alpha = alpha) else color.copy(alpha = alpha),
            radius = starR,
            center = Offset(px, py),
        )
    }
}
