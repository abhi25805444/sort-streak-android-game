package com.example.game.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import com.example.game.model.PotState
import com.example.ui.theme.BrassEyelet
import com.example.ui.theme.BrassEyeletDark
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldStar
import com.example.ui.theme.JuteDark
import com.example.ui.theme.JuteLight
import com.example.ui.theme.JuteMid
import com.example.ui.theme.MysteryBlue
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
 * Draws the horizontal carved wooden rack with grain stripes, bevel shading,
 * end caps, and brass metallic eyelet loops directly beneath each hanging rope.
 */
fun DrawScope.drawWoodenRack(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    ropeXs: List<Float>,
    eyeletRadius: Float,
) {
    // Grounded soft drop shadow beneath the beam
    drawRoundRect(
        color = Color(0x283A2612),
        topLeft = Offset(left + 2f, top + height * 0.25f),
        size = Size(width - 4f, height * 0.98f),
        cornerRadius = CornerRadius(height * 0.45f, height * 0.45f),
    )

    // Main horizontal wooden beam gradient
    val beamBrush = Brush.verticalGradient(
        colors = listOf(WoodTop, WoodMid, WoodDark),
        startY = top,
        endY = top + height,
    )
    drawRoundRect(
        brush = beamBrush,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(height * 0.42f, height * 0.42f),
    )

    // Subtle carved wood grain stripes running horizontally
    val grainOffsets = floatArrayOf(0.22f, 0.41f, 0.62f, 0.78f)
    grainOffsets.forEachIndexed { idx, frac ->
        val yBase = top + height * frac
        val grainPath = Path().apply {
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
            path = grainPath,
            color = WoodGrain,
            style = Stroke(width = (height * 0.055f).coerceAtLeast(1.2f), cap = StrokeCap.Round),
        )
    }

    // Crisp top specular bevel highlight
    drawLine(
        color = Color(0x55FFE6BF),
        start = Offset(left + height * 0.45f, top + height * 0.14f),
        end = Offset(left + width - height * 0.45f, top + height * 0.14f),
        strokeWidth = (height * 0.09f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
    )

    // Decorative brass end caps
    val capW = height * 0.34f
    listOf(left + height * 0.18f, left + width - height * 0.18f - capW).forEach { capX ->
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(BrassEyelet, BrassEyeletDark),
                startY = top + height * 0.08f,
                endY = top + height * 0.92f,
            ),
            topLeft = Offset(capX, top + height * 0.08f),
            size = Size(capW, height * 0.84f),
            cornerRadius = CornerRadius(capW * 0.4f, capW * 0.4f),
        )
    }

    // Subtle dark bottom border line
    drawRoundRect(
        color = Color(0x503A200D),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(height * 0.42f, height * 0.42f),
        style = Stroke(width = 2f),
    )

    // Metallic brass eyelet rings hanging beneath the beam for each rope
    ropeXs.forEach { rx ->
        val ey = top + height + eyeletRadius * 0.18f
        // Mounting plate
        drawRoundRect(
            color = BrassEyeletDark,
            topLeft = Offset(rx - eyeletRadius * 0.72f, top + height - eyeletRadius * 0.38f),
            size = Size(eyeletRadius * 1.44f, eyeletRadius * 0.62f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        // Outer metallic ring shadow
        drawCircle(
            color = Color(0x402E1C0A),
            radius = eyeletRadius + 1.5f,
            center = Offset(rx, ey + 2f),
            style = Stroke(width = eyeletRadius * 0.46f),
        )
        // Brass ring
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF6DF9E), BrassEyelet, BrassEyeletDark),
                start = Offset(rx - eyeletRadius, ey - eyeletRadius),
                end = Offset(rx + eyeletRadius, ey + eyeletRadius),
            ),
            radius = eyeletRadius,
            center = Offset(rx, ey),
            style = Stroke(width = eyeletRadius * 0.44f),
        )
    }
}

/**
 * Draws a vertical braided jute hemp rope with alternating diagonal twisted strands
 * and a carved round wooden knot ball at the bottom.
 */
fun DrawScope.drawBraidedRope(
    x: Float,
    topY: Float,
    bottomY: Float,
    ropeWidth: Float,
) {
    val halfW = ropeWidth / 2f
    val ropeHeight = (bottomY - topY).coerceAtLeast(10f)

    // Soft side drop shadow for depth
    drawRoundRect(
        color = Color(0x1E3D2A15),
        topLeft = Offset(x - halfW + 2.5f, topY + 2f),
        size = Size(ropeWidth, ropeHeight),
        cornerRadius = CornerRadius(halfW, halfW),
    )

    // Base jute cylinder gradient
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(JuteDark, JuteLight, JuteMid, JuteDark),
            startX = x - halfW,
            endX = x + halfW,
        ),
        topLeft = Offset(x - halfW, topY),
        size = Size(ropeWidth, ropeHeight),
        cornerRadius = CornerRadius(halfW, halfW),
    )

    // Diagonal braided twist notches along the length
    val step = (ropeWidth * 1.18f).coerceAtLeast(7f)
    var y = topY + step * 0.4f
    while (y < bottomY - step * 0.35f) {
        drawLine(
            color = Color(0x5A5B4021),
            start = Offset(x - halfW * 0.85f, y - step * 0.25f),
            end = Offset(x + halfW * 0.85f, y + step * 0.35f),
            strokeWidth = (ropeWidth * 0.16f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color(0x45F4E2BE),
            start = Offset(x - halfW * 0.65f, y - step * 0.42f),
            end = Offset(x + halfW * 0.5f, y + step * 0.08f),
            strokeWidth = (ropeWidth * 0.10f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
        )
        y += step
    }

    // Wooden knot ball terminating the bottom of the rope
    val knotRadius = ropeWidth * 1.18f
    val knotCenter = Offset(x, bottomY + knotRadius * 0.52f)
    drawCircle(
        color = Color(0x283A2612),
        radius = knotRadius * 1.02f,
        center = knotCenter + Offset(1.5f, 3f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(WoodTop, WoodMid, WoodDark),
            center = knotCenter + Offset(-knotRadius * 0.3f, -knotRadius * 0.32f),
            radius = knotRadius * 1.45f,
        ),
        radius = knotRadius,
        center = knotCenter,
    )
    // Specular dot on wooden knot
    drawCircle(
        color = Color(0x55FFE8C4),
        radius = knotRadius * 0.26f,
        center = knotCenter + Offset(-knotRadius * 0.32f, -knotRadius * 0.32f),
    )
}

/**
 * Draws a ceramic flower pot sitting on top of the wooden beam.
 * Includes Key Pot pulsing dashed halo, blooming 3-stem bouquet, and green checkmark badge.
 */
fun DrawScope.drawCeramicPot(
    centerX: Float,
    bottomY: Float,
    potWidth: Float,
    potHeight: Float,
    pot: PotState,
    pulsePhase: Float,
    bloomProgress: Float,
    shakeOffsetX: Float = 0f,
) {
    val cx = centerX + shakeOffsetX
    val rimHeight = potHeight * 0.26f
    val bodyTopY = bottomY - potHeight + rimHeight * 0.65f
    val bodyBottomWidth = potWidth * 0.66f
    val bodyTopWidth = potWidth * 0.90f

    // Pulsing circular dashed halo for unbloomed Key Pot
    if (pot.isKeyPot && !pot.isBloomed) {
        val haloRadius = maxOf(potWidth, potHeight) * (0.72f + 0.06f * sin(pulsePhase * 2f * PI.toFloat()))
        val haloCenter = Offset(cx, bottomY - potHeight * 0.56f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x50FFD65A),
                    Color(0x20FFD65A),
                    Color.Transparent,
                ),
                center = haloCenter,
                radius = haloRadius * 1.25f,
            ),
            radius = haloRadius * 1.25f,
            center = haloCenter,
        )
        drawCircle(
            color = GoldStar,
            radius = haloRadius,
            center = haloCenter,
            style = Stroke(
                width = 4.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), pulsePhase * 42f),
            ),
        )
    }

    // Blooming 3-flower bouquet sprouting out of the top when harvested
    if (pot.isBloomed && bloomProgress > 0.01f) {
        val scale = overshootScale(bloomProgress)
        val soilCenterY = bottomY - potHeight + rimHeight * 0.35f
        val stemSpecs = listOf(
            Triple(-potWidth * 0.27f, -potHeight * 0.70f, -20f),
            Triple(0f, -potHeight * 0.94f, 0f),
            Triple(potWidth * 0.27f, -potHeight * 0.66f, 20f),
        )
        stemSpecs.forEachIndexed { idx, (dx, dy, angle) ->
            val endX = cx + dx * scale
            val endY = soilCenterY + dy * scale
            val ctrlX = cx + dx * 0.35f * scale
            val ctrlY = soilCenterY + dy * 0.45f * scale

            // Stem
            val stemPath = Path().apply {
                moveTo(cx + dx * 0.14f, soilCenterY)
                quadraticTo(ctrlX, ctrlY, endX, endY)
            }
            drawPath(
                path = stemPath,
                color = if (idx == 1) Color(0xFF2E7D4A) else Color(0xFF3E945B),
                style = Stroke(width = (potWidth * 0.085f).coerceAtLeast(3f), cap = StrokeCap.Round),
            )

            // Side leaf pair
            val leafY = soilCenterY + dy * 0.42f * scale
            val leafX = cx + dx * 0.38f * scale
            withTransform({
                rotate(degrees = if (idx == 0) -40f else 40f, pivot = Offset(leafX, leafY))
            }) {
                drawOval(
                    color = Color(0xFF4CA86B),
                    topLeft = Offset(leafX - potWidth * 0.14f * scale, leafY - potWidth * 0.065f * scale),
                    size = Size(potWidth * 0.28f * scale, potWidth * 0.13f * scale),
                )
            }

            // Sprouting flower blossom matching pot color
            val bloomRadius = potWidth * (if (idx == 1) 0.25f else 0.20f) * scale
            withTransform({
                rotate(degrees = angle * 0.35f, pivot = Offset(endX, endY))
            }) {
                drawFlowerBlossom(
                    center = Offset(endX, endY),
                    radius = bloomRadius,
                    color = pot.color,
                )
            }
        }
    }

    // Contact shadow sitting on top of wooden rack
    drawOval(
        color = Color(0x32331D0A),
        topLeft = Offset(cx - bodyBottomWidth * 0.62f, bottomY - 5f),
        size = Size(bodyBottomWidth * 1.24f, 10f),
    )

    // Soil mound peeking inside rim
    drawOval(
        color = Color(0xFF4B3221),
        topLeft = Offset(cx - potWidth * 0.39f, bottomY - potHeight + 1f),
        size = Size(potWidth * 0.78f, rimHeight * 0.56f),
    )

    // Tapered glazed ceramic pot body
    val bodyPath = Path().apply {
        moveTo(cx - bodyTopWidth / 2f, bodyTopY)
        lineTo(cx + bodyTopWidth / 2f, bodyTopY)
        lineTo(cx + bodyBottomWidth / 2f, bottomY - 4f)
        quadraticTo(cx + bodyBottomWidth / 2f, bottomY + 1f, cx + bodyBottomWidth / 2f - 5f, bottomY + 1f)
        lineTo(cx - bodyBottomWidth / 2f + 5f, bottomY + 1f)
        quadraticTo(cx - bodyBottomWidth / 2f, bottomY + 1f, cx - bodyBottomWidth / 2f, bottomY - 4f)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.horizontalGradient(
            colors = listOf(pot.color.potShadow, pot.color.potHighlight, pot.color.potBase, pot.color.potShadow),
            startX = cx - bodyTopWidth / 2f,
            endX = cx + bodyTopWidth / 2f,
        ),
    )
    drawPath(
        path = bodyPath,
        color = Color(0x3828140B),
        style = Stroke(width = 1.8f, join = StrokeJoin.Round),
    )

    // Ceramic rim collar
    val rimTopY = bottomY - potHeight
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(pot.color.potShadow, pot.color.potHighlight, pot.color.potBase, pot.color.potShadow),
            startX = cx - potWidth / 2f,
            endX = cx + potWidth / 2f,
        ),
        topLeft = Offset(cx - potWidth / 2f, rimTopY + rimHeight * 0.16f),
        size = Size(potWidth, rimHeight),
        cornerRadius = CornerRadius(rimHeight * 0.42f, rimHeight * 0.42f),
    )
    // Specular ceramic highlight stripe on left side of body
    drawLine(
        color = Color(0x55FFFFFF),
        start = Offset(cx - bodyTopWidth * 0.28f, bodyTopY + potHeight * 0.18f),
        end = Offset(cx - bodyBottomWidth * 0.27f, bottomY - potHeight * 0.20f),
        strokeWidth = (potWidth * 0.08f).coerceAtLeast(2.2f),
        cap = StrokeCap.Round,
    )

    // Tiny embossed petal badge or key icon on the front of the pot
    val emblemCenter = Offset(cx, bodyTopY + (bottomY - bodyTopY) * 0.50f)
    if (pot.isKeyPot && !pot.isBloomed) {
        drawMiniKeyIcon(center = emblemCenter, size = potWidth * 0.28f)
    } else {
        drawCircle(
            color = Color(0x40FFFFFF),
            radius = potWidth * 0.17f,
            center = emblemCenter,
        )
        drawFlowerBlossom(
            center = emblemCenter,
            radius = potWidth * 0.145f,
            color = pot.color,
            subtleOutline = false,
        )
    }

    // Green circular checkmark badge at the base once bloomed
    if (pot.isBloomed) {
        val badgeRadius = (potWidth * 0.20f).coerceAtLeast(9f)
        val badgeCenter = Offset(cx + bodyBottomWidth * 0.46f, bottomY - badgeRadius * 0.42f)
        drawCircle(
            color = Color.White,
            radius = badgeRadius + 2.5f,
            center = badgeCenter,
        )
        drawCircle(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF42B86F), Color(0xFF217D45)),
                startY = badgeCenter.y - badgeRadius,
                endY = badgeCenter.y + badgeRadius,
            ),
            radius = badgeRadius,
            center = badgeCenter,
        )
        val checkPath = Path().apply {
            moveTo(badgeCenter.x - badgeRadius * 0.45f, badgeCenter.y + badgeRadius * 0.02f)
            lineTo(badgeCenter.x - badgeRadius * 0.12f, badgeCenter.y + badgeRadius * 0.36f)
            lineTo(badgeCenter.x + badgeRadius * 0.48f, badgeCenter.y - badgeRadius * 0.34f)
        }
        drawPath(
            path = checkPath,
            color = Color.White,
            style = Stroke(
                width = (badgeRadius * 0.34f).coerceAtLeast(2.2f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

private fun DrawScope.drawMiniKeyIcon(center: Offset, size: Float) {
    // Golden badge behind key
    drawCircle(
        color = Color(0xEEFFF5CE),
        radius = size * 0.72f,
        center = center,
    )
    drawCircle(
        color = GoldStar,
        radius = size * 0.72f,
        center = center,
        style = Stroke(width = 2.2f),
    )
    // Key head ring
    val headCenter = Offset(center.x - size * 0.22f, center.y)
    drawCircle(
        color = Color(0xFF9C6605),
        radius = size * 0.26f,
        center = headCenter,
        style = Stroke(width = (size * 0.14f).coerceAtLeast(2f)),
    )
    // Key shaft & teeth
    val shaftStart = Offset(headCenter.x + size * 0.24f, center.y)
    val shaftEnd = Offset(center.x + size * 0.46f, center.y)
    drawLine(
        color = Color(0xFF9C6605),
        start = shaftStart,
        end = shaftEnd,
        strokeWidth = (size * 0.15f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF9C6605),
        start = Offset(center.x + size * 0.24f, center.y),
        end = Offset(center.x + size * 0.24f, center.y + size * 0.22f),
        strokeWidth = (size * 0.13f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF9C6605),
        start = Offset(center.x + size * 0.42f, center.y),
        end = Offset(center.x + size * 0.42f, center.y + size * 0.20f),
        strokeWidth = (size * 0.13f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round,
    )
}

/**
 * Draws a flower node (either true floral blossom or mystery cloud flower)
 * with optional pulsing selection aura and thorny vine lock overlay.
 */
fun DrawScope.drawFlowerNode(
    center: Offset,
    radius: Float,
    flower: Flower,
    isSelected: Boolean = false,
    pulsePhase: Float = 0f,
    scaleMultiplier: Float = 1f,
) {
    val r = radius * scaleMultiplier
    if (r <= 1f) return

    // Golden pulsing aura for lifted/selected flower
    if (isSelected) {
        val auraR = r * (1.58f + 0.14f * sin(pulsePhase * 2f * PI.toFloat()))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x99FFE47A), Color(0x45FFD142), Color.Transparent),
                center = center,
                radius = auraR,
            ),
            radius = auraR,
            center = center,
        )
    }

    // Soft floating shadow underneath the blossom
    drawCircle(
        color = if (isSelected) Color(0x38281A08) else Color(0x22281A08),
        radius = r * 0.90f,
        center = center + Offset(0f, if (isSelected) r * 0.28f else r * 0.14f),
    )

    if (flower.isMystery) {
        drawMysteryFlower(center = center, radius = r)
    } else {
        drawFlowerBlossom(center = center, radius = r, color = flower.color)
    }

    // Vine Lock overlay wrapped around the flower with color-coded padlock
    flower.lockKeyColor?.let { keyColor ->
        drawVineLockOverlay(center = center, radius = r, keyColor = keyColor)
    }
}

/**
 * Exact 6-species botanical petal geometries with radial gradients for instant shape readability.
 */
fun DrawScope.drawFlowerBlossom(
    center: Offset,
    radius: Float,
    color: FlowerColor,
    subtleOutline: Boolean = true,
) {
    val gradient = Brush.radialGradient(
        colors = listOf(color.lightColor, color.midColor, color.darkColor),
        center = center + Offset(-radius * 0.18f, -radius * 0.18f),
        radius = radius * 1.18f,
    )
    val outlineColor = color.darkColor.copy(alpha = 0.55f)
    val outlineStroke = Stroke(width = (radius * 0.065f).coerceAtLeast(1.1f), join = StrokeJoin.Round)

    when (color) {
        // Coral Rose: 5 rounded overlapping petals
        FlowerColor.CORAL -> {
            for (i in 0 until 5) {
                val angleDeg = i * 72f - 90f
                val angleRad = angleDeg * (PI / 180.0)
                val px = center.x + (radius * 0.44f * cos(angleRad)).toFloat()
                val py = center.y + (radius * 0.44f * sin(angleRad)).toFloat()
                drawCircle(
                    brush = gradient,
                    radius = radius * 0.48f,
                    center = Offset(px, py),
                )
                if (subtleOutline) {
                    drawCircle(
                        color = outlineColor,
                        radius = radius * 0.48f,
                        center = Offset(px, py),
                        style = outlineStroke,
                    )
                }
            }
            // Inner rose swirl highlight
            drawCircle(
                color = color.centerColor,
                radius = radius * 0.25f,
                center = center,
            )
            drawCircle(
                color = color.darkColor.copy(alpha = 0.28f),
                radius = radius * 0.25f,
                center = center,
                style = Stroke(width = (radius * 0.05f).coerceAtLeast(1f)),
            )
        }

        // Marigold / Sunflower: 8 slender elongated petals radiating outward
        FlowerColor.GOLD -> {
            for (i in 0 until 8) {
                val angleDeg = i * 45f
                withTransform({
                    rotate(degrees = angleDeg, pivot = center)
                }) {
                    drawOval(
                        brush = gradient,
                        topLeft = Offset(center.x - radius * 0.21f, center.y - radius * 0.98f),
                        size = Size(radius * 0.42f, radius * 0.88f),
                    )
                    if (subtleOutline) {
                        drawOval(
                            color = outlineColor,
                            topLeft = Offset(center.x - radius * 0.21f, center.y - radius * 0.98f),
                            size = Size(radius * 0.42f, radius * 0.88f),
                            style = outlineStroke,
                        )
                    }
                }
            }
            // Bright sunflower center with subtle seed ring
            drawCircle(
                color = color.centerColor,
                radius = radius * 0.31f,
                center = center,
            )
            drawCircle(
                color = color.darkColor.copy(alpha = 0.42f),
                radius = radius * 0.22f,
                center = center,
                style = Stroke(
                    width = (radius * 0.07f).coerceAtLeast(1.2f),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(radius * 0.09f, radius * 0.09f)),
                ),
            )
        }

        // Bluebell: 4-pointed diamond star shape with subtle inward curved facets
        FlowerColor.SKY -> {
            val starPath = Path().apply {
                moveTo(center.x, center.y - radius * 1.02f)
                quadraticTo(
                    center.x + radius * 0.22f,
                    center.y - radius * 0.22f,
                    center.x + radius * 1.02f,
                    center.y,
                )
                quadraticTo(
                    center.x + radius * 0.22f,
                    center.y + radius * 0.22f,
                    center.x,
                    center.y + radius * 1.02f,
                )
                quadraticTo(
                    center.x - radius * 0.22f,
                    center.y + radius * 0.22f,
                    center.x - radius * 1.02f,
                    center.y,
                )
                quadraticTo(
                    center.x - radius * 0.22f,
                    center.y - radius * 0.22f,
                    center.x,
                    center.y - radius * 1.02f,
                )
                close()
            }
            // Subtle offset diagonal inner facet for rich depth
            withTransform({ rotate(45f, center) }) {
                drawRoundRect(
                    color = color.darkColor.copy(alpha = 0.35f),
                    topLeft = Offset(center.x - radius * 0.46f, center.y - radius * 0.46f),
                    size = Size(radius * 0.92f, radius * 0.92f),
                    cornerRadius = CornerRadius(radius * 0.14f, radius * 0.14f),
                )
            }
            drawPath(path = starPath, brush = gradient)
            if (subtleOutline) {
                drawPath(path = starPath, color = outlineColor, style = outlineStroke)
            }
            drawCircle(
                color = color.centerColor,
                radius = radius * 0.22f,
                center = center,
            )
        }

        // Tulip: 3-pronged goblet / cup blossom shape
        FlowerColor.LILAC -> {
            val cupPath = Path().apply {
                moveTo(center.x, center.y + radius * 0.92f)
                // Right outer wall curving up to right prong
                cubicTo(
                    center.x + radius * 0.78f,
                    center.y + radius * 0.85f,
                    center.x + radius * 0.92f,
                    center.y + radius * 0.05f,
                    center.x + radius * 0.78f,
                    center.y - radius * 0.70f,
                )
                // Right inner dip
                quadraticTo(
                    center.x + radius * 0.42f,
                    center.y - radius * 0.42f,
                    center.x + radius * 0.28f,
                    center.y - radius * 0.18f,
                )
                // Center tall prong
                quadraticTo(
                    center.x + radius * 0.18f,
                    center.y - radius * 0.65f,
                    center.x,
                    center.y - radius * 0.98f,
                )
                quadraticTo(
                    center.x - radius * 0.18f,
                    center.y - radius * 0.65f,
                    center.x - radius * 0.28f,
                    center.y - radius * 0.18f,
                )
                // Left inner dip to left prong
                quadraticTo(
                    center.x - radius * 0.42f,
                    center.y - radius * 0.42f,
                    center.x - radius * 0.78f,
                    center.y - radius * 0.70f,
                )
                // Left outer wall down to rounded base
                cubicTo(
                    center.x - radius * 0.92f,
                    center.y + radius * 0.05f,
                    center.x - radius * 0.78f,
                    center.y + radius * 0.85f,
                    center.x,
                    center.y + radius * 0.92f,
                )
                close()
            }
            drawPath(path = cupPath, brush = gradient)
            // Soft highlight ribbon on center petal
            drawOval(
                color = Color(0x45FFFFFF),
                topLeft = Offset(center.x - radius * 0.18f, center.y - radius * 0.42f),
                size = Size(radius * 0.36f, radius * 0.82f),
            )
            if (subtleOutline) {
                drawPath(path = cupPath, color = outlineColor, style = outlineStroke)
            }
            drawCircle(
                color = color.centerColor,
                radius = radius * 0.18f,
                center = Offset(center.x, center.y + radius * 0.12f),
            )
        }

        // Clover: 4 rounded plump heart-leaf petals
        FlowerColor.MINT -> {
            for (i in 0 until 4) {
                val angleDeg = i * 90f + 45f
                withTransform({
                    rotate(degrees = angleDeg, pivot = center)
                }) {
                    val heartPath = Path().apply {
                        moveTo(center.x, center.y + radius * 0.02f)
                        cubicTo(
                            center.x - radius * 0.56f,
                            center.y - radius * 0.18f,
                            center.x - radius * 0.54f,
                            center.y - radius * 0.92f,
                            center.x - radius * 0.12f,
                            center.y - radius * 0.94f,
                        )
                        quadraticTo(
                            center.x,
                            center.y - radius * 0.90f,
                            center.x,
                            center.y - radius * 0.74f,
                        )
                        quadraticTo(
                            center.x,
                            center.y - radius * 0.90f,
                            center.x + radius * 0.12f,
                            center.y - radius * 0.94f,
                        )
                        cubicTo(
                            center.x + radius * 0.54f,
                            center.y - radius * 0.92f,
                            center.x + radius * 0.56f,
                            center.y - radius * 0.18f,
                            center.x,
                            center.y + radius * 0.02f,
                        )
                        close()
                    }
                    drawPath(path = heartPath, brush = gradient)
                    if (subtleOutline) {
                        drawPath(path = heartPath, color = outlineColor, style = outlineStroke)
                    }
                }
            }
            drawCircle(
                color = color.centerColor,
                radius = radius * 0.21f,
                center = center,
            )
        }

        // Hibiscus: 6 circular petals arranged symmetrically
        FlowerColor.BERRY -> {
            for (i in 0 until 6) {
                val angleDeg = i * 60f
                val angleRad = angleDeg * (PI / 180.0)
                val px = center.x + (radius * 0.49f * cos(angleRad)).toFloat()
                val py = center.y + (radius * 0.49f * sin(angleRad)).toFloat()
                drawCircle(
                    brush = gradient,
                    radius = radius * 0.40f,
                    center = Offset(px, py),
                )
                if (subtleOutline) {
                    drawCircle(
                        color = outlineColor,
                        radius = radius * 0.40f,
                        center = Offset(px, py),
                        style = outlineStroke,
                    )
                }
            }
            // Bright hibiscus stamen center + radiating dots
            drawCircle(
                color = color.centerColor,
                radius = radius * 0.24f,
                center = center,
            )
            for (i in 0 until 6) {
                val a = i * 60.0 * PI / 180.0
                drawCircle(
                    color = color.darkColor.copy(alpha = 0.65f),
                    radius = radius * 0.05f,
                    center = Offset(
                        center.x + (radius * 0.16f * cos(a)).toFloat(),
                        center.y + (radius * 0.16f * sin(a)).toFloat(),
                    ),
                )
            }
        }
    }
}

/**
 * Draws a white pillowy cloud mystery flower silhouette with bold sky-blue '?'.
 */
fun DrawScope.drawMysteryFlower(center: Offset, radius: Float) {
    val cloudBrush = Brush.radialGradient(
        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF3F8FD), Color(0xFFD5E6F6)),
        center = center + Offset(-radius * 0.2f, -radius * 0.2f),
        radius = radius * 1.25f,
    )
    for (i in 0 until 6) {
        val a = i * 60.0 * PI / 180.0
        val px = center.x + (radius * 0.45f * cos(a)).toFloat()
        val py = center.y + (radius * 0.45f * sin(a)).toFloat()
        drawCircle(
            color = Color(0x457DAFD8),
            radius = radius * 0.45f,
            center = Offset(px, py + 2f),
        )
        drawCircle(
            brush = cloudBrush,
            radius = radius * 0.44f,
            center = Offset(px, py),
        )
    }
    drawCircle(
        brush = cloudBrush,
        radius = radius * 0.62f,
        center = center,
    )
    drawCircle(
        color = Color(0x70589AD0),
        radius = radius * 0.62f,
        center = center,
        style = Stroke(width = (radius * 0.06f).coerceAtLeast(1.2f)),
    )

    // Bold sky-blue '?' rendered cleanly in the center
    val textPaint = Paint().apply {
        color = android.graphics.Color.rgb(41, 139, 214) // MysteryBlue
        textAlign = Paint.Align.CENTER
        textSize = radius * 1.18f
        isAntiAlias = true
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
    }
    val baseline = center.y - (textPaint.descent() + textPaint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText("?", center.x, baseline, textPaint)
}

/**
 * Draws thorny green jungle bramble vines wrapped diagonally across a flower
 * plus a circular padlock colored to match its designated Key Pot.
 */
fun DrawScope.drawVineLockOverlay(
    center: Offset,
    radius: Float,
    keyColor: FlowerColor,
) {
    val vineStroke = (radius * 0.16f).coerceAtLeast(3.2f)
    val vineHighlight = (radius * 0.07f).coerceAtLeast(1.5f)

    // Diagonal bramble vine 1 (top-left -> bottom-right)
    val v1 = Path().apply {
        moveTo(center.x - radius * 0.90f, center.y - radius * 0.72f)
        quadraticTo(center.x, center.y - radius * 0.12f, center.x + radius * 0.90f, center.y + radius * 0.68f)
    }
    // Diagonal bramble vine 2 (top-right -> bottom-left)
    val v2 = Path().apply {
        moveTo(center.x + radius * 0.90f, center.y - radius * 0.66f)
        quadraticTo(center.x, center.y + radius * 0.15f, center.x - radius * 0.88f, center.y + radius * 0.74f)
    }

    listOf(v1, v2).forEach { path ->
        drawPath(path, color = VineGreen, style = Stroke(width = vineStroke, cap = StrokeCap.Round))
        drawPath(path, color = VineLight, style = Stroke(width = vineHighlight, cap = StrokeCap.Round))
    }

    // Small thorns poking outward from the bramble vines
    val thorns = listOf(
        Offset(center.x - radius * 0.56f, center.y - radius * 0.48f) to -110f,
        Offset(center.x + radius * 0.52f, center.y - radius * 0.42f) to -65f,
        Offset(center.x - radius * 0.50f, center.y + radius * 0.46f) to 110f,
        Offset(center.x + radius * 0.54f, center.y + radius * 0.40f) to 65f,
    )
    thorns.forEach { (pt, angle) ->
        withTransform({ rotate(angle, pt) }) {
            val thorn = Path().apply {
                moveTo(pt.x - radius * 0.08f, pt.y)
                lineTo(pt.x, pt.y - radius * 0.24f)
                lineTo(pt.x + radius * 0.08f, pt.y)
                close()
            }
            drawPath(thorn, color = VineGreen)
        }
    }

    // Circular color-coded padlock anchored at lower-right/center
    val lockCenter = Offset(center.x, center.y + radius * 0.12f)
    val lockRadius = radius * 0.38f

    // Shackle arch
    drawArc(
        color = Color(0xFF424E45),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(lockCenter.x - lockRadius * 0.58f, lockCenter.y - lockRadius * 1.48f),
        size = Size(lockRadius * 1.16f, lockRadius * 1.24f),
        style = Stroke(width = (lockRadius * 0.28f).coerceAtLeast(2.6f), cap = StrokeCap.Round),
    )

    // Padlock body rim shadow & fill matching Key Pot color
    drawCircle(
        color = Color(0xFF1F2B23),
        radius = lockRadius + 2.2f,
        center = lockCenter,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(keyColor.lightColor, keyColor.midColor, keyColor.darkColor),
            center = lockCenter + Offset(-lockRadius * 0.25f, -lockRadius * 0.25f),
            radius = lockRadius * 1.35f,
        ),
        radius = lockRadius,
        center = lockCenter,
    )

    // Keyhole slot
    drawCircle(
        color = Color(0xEE1F2B23),
        radius = lockRadius * 0.21f,
        center = Offset(lockCenter.x, lockCenter.y - lockRadius * 0.10f),
    )
    drawLine(
        color = Color(0xEE1F2B23),
        start = Offset(lockCenter.x, lockCenter.y),
        end = Offset(lockCenter.x, lockCenter.y + lockRadius * 0.36f),
        strokeWidth = (lockRadius * 0.20f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
    )
}

/**
 * Animated curved dotted golden trajectory arrow connecting Hint source & destination ropes.
 */
fun DrawScope.drawHintArrow(
    start: Offset,
    end: Offset,
    phase: Float,
) {
    val midX = (start.x + end.x) / 2f
    val arcLift = (kotlin.math.abs(end.x - start.x) * 0.32f).coerceIn(55f, 120f)
    val ctrlY = minOf(start.y, end.y) - arcLift

    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(midX, ctrlY, end.x, end.y)
    }

    // Soft golden glow under dotted path
    drawPath(
        path = path,
        color = GoldGlow.copy(alpha = 0.45f),
        style = Stroke(
            width = 16f,
            cap = StrokeCap.Round,
        ),
    )

    // Animated marching dashes
    drawPath(
        path = path,
        color = ValidGreenBorder,
        style = Stroke(
            width = 6.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f), -phase * 52f),
        ),
    )

    // Arrowhead pointing down-inward to destination slot
    val tangentX = end.x - midX
    val tangentY = end.y - ctrlY
    val angle = kotlin.math.atan2(tangentY.toDouble(), tangentX.toDouble()).toFloat()
    val headLen = 20f
    val arrowPath = Path().apply {
        moveTo(end.x, end.y)
        lineTo(
            end.x - headLen * cos(angle - 0.55f),
            end.y - headLen * sin(angle - 0.55f),
        )
        moveTo(end.x, end.y)
        lineTo(
            end.x - headLen * cos(angle + 0.55f),
            end.y - headLen * sin(angle + 0.55f),
        )
    }
    drawPath(
        path = arrowPath,
        color = ValidGreenBorder,
        style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/**
 * Draw subtle sparkle particle bursts during harvests, reveals, and lock breaks.
 */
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

private fun overshootScale(t: Float): Float {
    val p = t.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (p - 1f) * (p - 1f) * (p - 1f) + c1 * (p - 1f) * (p - 1f)
}
