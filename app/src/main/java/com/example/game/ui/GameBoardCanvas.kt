package com.example.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.game.model.FlowerColor
import com.example.game.model.ROPE_CAPACITY
import com.example.game.ui.canvas.drawBraidedRope
import com.example.game.ui.canvas.drawCeramicPot
import com.example.game.ui.canvas.drawFlowerBlossom
import com.example.game.ui.canvas.drawFlowerNode
import com.example.game.ui.canvas.drawHintArrow
import com.example.game.ui.canvas.drawSparkleBurst
import com.example.game.ui.canvas.drawVineLockOverlay
import com.example.game.ui.canvas.drawWoodenRack
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.ValidGreenBorder
import com.example.ui.theme.ValidGreenFill
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun GameBoardCanvas(
    state: GameUiState,
    onRopeTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardCd = stringResource(R.string.cd_game_board)

    val infinite = rememberInfiniteTransition(label = "board_pulse")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_phase",
    )

    // Parabolic flight animation for moving/undoing a single flower
    val flyingProgress = remember { Animatable(0f) }
    LaunchedEffect(state.flyingFlower?.id) {
        if (state.flyingFlower != null) {
            flyingProgress.snapTo(0f)
            flyingProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (state.flyingFlower.isUndo) 200 else 225,
                    easing = FastOutSlowInEasing,
                ),
            )
        } else {
            flyingProgress.snapTo(0f)
        }
    }

    // Staggered 5-flower harvest ascent into matching overhead ceramic pot
    val harvestProgress = remember { Animatable(0f) }
    LaunchedEffect(state.harvestAnim?.id) {
        if (state.harvestAnim != null) {
            harvestProgress.snapTo(0f)
            harvestProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing),
            )
        } else {
            harvestProgress.snapTo(0f)
        }
    }

    // Per-pot blooming spring progress
    val bloomProgresses = remember(state.currentLevel) {
        mutableStateMapOf<FlowerColor, Float>()
    }
    state.pots.forEach { pot ->
        LaunchedEffect(pot.color, pot.isBloomed, state.currentLevel) {
            if (pot.isBloomed) {
                val cur = bloomProgresses[pot.color] ?: 0f
                if (cur < 1f) {
                    val anim = Animatable(cur)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                    ) {
                        bloomProgresses[pot.color] = value
                    }
                }
            } else {
                bloomProgresses[pot.color] = 0f
            }
        }
    }

    // Joyful pot shake upon harvest bloom
    val potShake = remember { Animatable(0f) }
    LaunchedEffect(state.shakingPotColor) {
        if (state.shakingPotColor != null) {
            potShake.snapTo(0f)
            potShake.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = LinearEasing),
            )
        } else {
            potShake.snapTo(0f)
        }
    }

    // Shake when player taps a vine-locked flower
    val lockShake = remember { Animatable(0f) }
    LaunchedEffect(state.lockedShakeRopeIndex) {
        if (state.lockedShakeRopeIndex != null) {
            lockShake.snapTo(0f)
            lockShake.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 340, easing = LinearEasing),
            )
        } else {
            lockShake.snapTo(0f)
        }
    }

    // Mystery reveal burst progress
    val revealProgress = remember { Animatable(0f) }
    val latestRevealId = state.revealBursts.lastOrNull()?.id
    LaunchedEffect(latestRevealId) {
        if (latestRevealId != null) {
            revealProgress.snapTo(0f)
            revealProgress.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
        }
    }

    // Vine lock breaking drop/fade animation
    val lockBreakProgress = remember { Animatable(0f) }
    val latestLockBreakId = state.lockBreakAnims.lastOrNull()?.id
    LaunchedEffect(latestLockBreakId) {
        if (latestLockBreakId != null) {
            lockBreakProgress.snapTo(0f)
            lockBreakProgress.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = boardCd }
            .testTag("game_board_canvas"),
    ) {
        val ropeCount = state.ropes.size.coerceAtLeast(1)
        val potCount = state.pots.size.coerceAtLeast(1)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(ropeCount, state.showVictoryModal, state.isLoading) {
                    detectTapGestures { offset ->
                        val horizontalPad = size.width * 0.045f
                        val rackWidth = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
                        val relX = offset.x - horizontalPad
                        val colWidth = rackWidth / ropeCount
                        val tappedIdx = (relX / colWidth).toInt().coerceIn(0, ropeCount - 1)
                        onRopeTapped(tappedIdx)
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val horizontalPad = w * 0.045f
            val rackLeft = horizontalPad
            val rackWidth = w - horizontalPad * 2f
            val rackHeight = (h * 0.044f).coerceIn(18f, 36f)
            // Keep ample room above the beam for blooming 3-stem flower bouquets
            val rackTop = (h * 0.235f).coerceIn(h * 0.20f, h * 0.26f)
            val eyeletRadius = (rackHeight * 0.38f).coerceIn(6f, 12f)

            val ropeColWidth = rackWidth / ropeCount
            val ropeXs = List(ropeCount) { i -> rackLeft + ropeColWidth * (i + 0.5f) }

            val ropeTopY = rackTop + rackHeight + eyeletRadius * 0.72f
            val ropeBottomMargin = (h * 0.075f).coerceIn(28f, 56f)
            val ropeBottomY = (h - ropeBottomMargin).coerceAtLeast(ropeTopY + 120f)
            val ropeLen = ropeBottomY - ropeTopY

            // Compute flower sizing comfortably so 5 flowers never collide vertically or horizontally
            val slotStep = (ropeLen - h * 0.04f) / (ROPE_CAPACITY + 0.25f)
            val firstSlotY = ropeTopY + slotStep * 0.68f
            val flowerRadius = minOf(ropeColWidth * 0.37f, slotStep * 0.43f).coerceAtLeast(16f)
            val ropeWidth = (flowerRadius * 0.22f).coerceIn(7f, 14f)

            fun slotCenter(ropeIdx: Int, slotIdx: Int): Offset =
                Offset(ropeXs[ropeIdx], firstSlotY + slotIdx * slotStep)

            // Pot geometry sitting cleanly on top of the wooden beam
            val potColWidth = rackWidth / potCount
            val potWidth = minOf(potColWidth * 0.66f, rackTop * 0.54f).coerceIn(44f, 92f)
            val potHeight = (potWidth * 0.76f).coerceIn(36f, 70f)
            fun potCenterX(potIdx: Int): Float = rackLeft + potColWidth * (potIdx + 0.5f)

            // 1. Highlight source rope rounded pill & valid destination dashed green pills
            state.selectedRopeIndex?.let { selIdx ->
                if (selIdx in ropeXs.indices) {
                    val pillW = minOf(ropeColWidth * 0.88f, flowerRadius * 2.55f)
                    val pillTop = ropeTopY - eyeletRadius * 0.4f
                    val pillBottom = ropeBottomY + ropeWidth * 1.9f
                    drawRoundRect(
                        color = Color(0x1C2E9E5B),
                        topLeft = Offset(ropeXs[selIdx] - pillW / 2f, pillTop),
                        size = Size(pillW, pillBottom - pillTop),
                        cornerRadius = CornerRadius(pillW * 0.36f, pillW * 0.36f),
                    )
                    drawRoundRect(
                        color = ValidGreenBorder.copy(alpha = 0.78f),
                        topLeft = Offset(ropeXs[selIdx] - pillW / 2f, pillTop),
                        size = Size(pillW, pillBottom - pillTop),
                        cornerRadius = CornerRadius(pillW * 0.36f, pillW * 0.36f),
                        style = Stroke(width = 3.5f),
                    )
                }
            }

            state.validTargets.forEach { targetIdx ->
                if (targetIdx in ropeXs.indices) {
                    val pillW = minOf(ropeColWidth * 0.88f, flowerRadius * 2.55f)
                    val pillTop = ropeTopY - eyeletRadius * 0.4f
                    val pillBottom = ropeBottomY + ropeWidth * 1.9f
                    drawRoundRect(
                        color = ValidGreenFill,
                        topLeft = Offset(ropeXs[targetIdx] - pillW / 2f, pillTop),
                        size = Size(pillW, pillBottom - pillTop),
                        cornerRadius = CornerRadius(pillW * 0.36f, pillW * 0.36f),
                    )
                    drawRoundRect(
                        color = ValidGreenBorder,
                        topLeft = Offset(ropeXs[targetIdx] - pillW / 2f, pillTop),
                        size = Size(pillW, pillBottom - pillTop),
                        cornerRadius = CornerRadius(pillW * 0.36f, pillW * 0.36f),
                        style = Stroke(
                            width = 3.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), pulsePhase * 28f),
                        ),
                    )

                    // Dotted drop-slot circle indicator at the lowest open slot
                    val nextSlot = state.ropes[targetIdx].flowers.size
                    if (nextSlot < ROPE_CAPACITY) {
                        val dropPt = slotCenter(targetIdx, nextSlot)
                        drawCircle(
                            color = ValidGreenBorder.copy(alpha = 0.18f),
                            radius = flowerRadius * 0.92f,
                            center = dropPt,
                        )
                        drawCircle(
                            color = ValidGreenBorder,
                            radius = flowerRadius * 0.92f,
                            center = dropPt,
                            style = Stroke(
                                width = 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f), -pulsePhase * 22f),
                            ),
                        )
                    }
                }
            }

            // Hint source/target subtle highlights
            state.activeHint?.let { hint ->
                if (hint.fromRope in ropeXs.indices && hint.toRope in ropeXs.indices) {
                    val pillW = minOf(ropeColWidth * 0.88f, flowerRadius * 2.55f)
                    val pillTop = ropeTopY - eyeletRadius * 0.4f
                    val pillBottom = ropeBottomY + ropeWidth * 1.9f
                    drawRoundRect(
                        color = GoldGlow.copy(alpha = 0.18f),
                        topLeft = Offset(ropeXs[hint.fromRope] - pillW / 2f, pillTop),
                        size = Size(pillW, pillBottom - pillTop),
                        cornerRadius = CornerRadius(pillW * 0.36f, pillW * 0.36f),
                    )
                    drawRoundRect(
                        color = Color(0xFFE5A412),
                        topLeft = Offset(ropeXs[hint.fromRope] - pillW / 2f, pillTop),
                        size = Size(pillW, pillBottom - pillTop),
                        cornerRadius = CornerRadius(pillW * 0.36f, pillW * 0.36f),
                        style = Stroke(width = 4f),
                    )
                    drawRoundRect(
                        color = ValidGreenFill,
                        topLeft = Offset(ropeXs[hint.toRope] - pillW / 2f, pillTop),
                        size = Size(pillW, pillBottom - pillTop),
                        cornerRadius = CornerRadius(pillW * 0.36f, pillW * 0.36f),
                    )
                    drawRoundRect(
                        color = ValidGreenBorder,
                        topLeft = Offset(ropeXs[hint.toRope] - pillW / 2f, pillTop),
                        size = Size(pillW, pillBottom - pillTop),
                        cornerRadius = CornerRadius(pillW * 0.36f, pillW * 0.36f),
                        style = Stroke(
                            width = 4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), pulsePhase * 32f),
                        ),
                    )
                }
            }

            // 2. Braided vertical jute ropes & wooden knot balls
            ropeXs.forEach { rx ->
                drawBraidedRope(
                    x = rx,
                    topY = ropeTopY,
                    bottomY = ropeBottomY,
                    ropeWidth = ropeWidth,
                )
            }

            // 3. Carved horizontal wooden rack & brass eyelets
            drawWoodenRack(
                left = rackLeft,
                top = rackTop,
                width = rackWidth,
                height = rackHeight,
                ropeXs = ropeXs,
                eyeletRadius = eyeletRadius,
            )

            // 4. Overhead ceramic flower pots (with Key Pot halo & blooming 3-stem bouquets)
            state.pots.forEachIndexed { pIdx, pot ->
                val shakeX = if (state.shakingPotColor == pot.color) {
                    sin(potShake.value * 5f * PI.toFloat()) * 8f * (1f - potShake.value)
                } else {
                    0f
                }
                drawCeramicPot(
                    centerX = potCenterX(pIdx),
                    bottomY = rackTop + 3f,
                    potWidth = potWidth,
                    potHeight = potHeight,
                    pot = pot,
                    pulsePhase = pulsePhase,
                    bloomProgress = bloomProgresses[pot.color] ?: if (pot.isBloomed) 1f else 0f,
                    shakeOffsetX = shakeX,
                )
            }

            // 5. Draw all flowers hanging on each rope
            state.ropes.forEachIndexed { rIdx, rope ->
                val isShakeRope = state.lockedShakeRopeIndex == rIdx
                val lockedShakeX = if (isShakeRope) {
                    sin(lockShake.value * 6f * PI.toFloat()) * 9f * (1f - lockShake.value)
                } else {
                    0f
                }

                rope.flowers.forEachIndexed { sIdx, flower ->
                    val isBottom = sIdx == rope.flowers.lastIndex
                    val isSelected = state.selectedRopeIndex == rIdx && isBottom
                    val baseCenter = slotCenter(rIdx, sIdx)
                    val liftOffset = if (isSelected) {
                        -flowerRadius * (0.28f + 0.08f * sin(pulsePhase * 2f * PI.toFloat()))
                    } else {
                        0f
                    }
                    val xOff = if (flower.isLocked) lockedShakeX else 0f
                    val drawPt = Offset(baseCenter.x + xOff, baseCenter.y + liftOffset)

                    // Subtle extra scale pop if this flower just revealed from mystery
                    val revealPop = state.revealBursts.find { it.ropeIndex == rIdx && it.slotIndex == sIdx }
                    val scale = when {
                        isSelected -> 1.12f
                        revealPop != null -> 1f + 0.22f * sin(revealProgress.value * PI.toFloat())
                        else -> 1f
                    }

                    drawFlowerNode(
                        center = drawPt,
                        radius = flowerRadius,
                        flower = flower,
                        isSelected = isSelected,
                        pulsePhase = pulsePhase,
                        scaleMultiplier = scale,
                    )
                }
            }

            // 6. Sparkle bursts on revealed mystery flowers
            state.revealBursts.forEach { burst ->
                if (burst.ropeIndex in ropeXs.indices) {
                    drawSparkleBurst(
                        center = slotCenter(burst.ropeIndex, burst.slotIndex),
                        progress = revealProgress.value,
                        color = burst.color.lightColor,
                        maxRadius = flowerRadius * 1.9f,
                        count = 10,
                    )
                }
            }

            // 7. Vine lock breaking & dropping padlock animations
            state.lockBreakAnims.forEach { anim ->
                if (anim.ropeIndex in ropeXs.indices) {
                    val p = lockBreakProgress.value
                    val basePt = slotCenter(anim.ropeIndex, anim.slotIndex)
                    drawSparkleBurst(
                        center = basePt,
                        progress = p,
                        color = anim.keyColor.lightColor,
                        maxRadius = flowerRadius * 2.1f,
                        count = 12,
                    )
                    if (p < 0.85f) {
                        val dropPt = Offset(basePt.x, basePt.y + p * slotStep * 1.15f)
                        drawVineLockOverlay(
                            center = dropPt,
                            radius = flowerRadius * (1f - p * 0.55f),
                            keyColor = anim.keyColor,
                        )
                    }
                }
            }

            // 8. Harvest sequence: 5 matching flowers ascend into their overhead ceramic pot
            state.harvestAnim?.let { hAnim ->
                val potIdx = state.pots.indexOfFirst { it.color == hAnim.color }.coerceAtLeast(0)
                val targetPot = Offset(potCenterX(potIdx), rackTop - potHeight * 0.6f)
                val globalP = harvestProgress.value

                hAnim.flowers.forEachIndexed { idx, flower ->
                    val stagger = idx * 0.08f
                    val localT = ((globalP - stagger) / (1f - stagger * 0.9f)).coerceIn(0f, 1f)
                    val eased = localT * localT * (3f - 2f * localT)
                    val startPt = slotCenter(hAnim.fromRope, idx)
                    val x = lerp(startPt.x, targetPot.x, eased)
                    val yBase = lerp(startPt.y, targetPot.y, eased)
                    val curveOffset = sin(eased * PI.toFloat()) * (if (startPt.x < targetPot.x) -38f else 38f)
                    val sc = 1f - 0.35f * eased
                    drawFlowerBlossom(
                        center = Offset(x + curveOffset, yBase),
                        radius = flowerRadius * sc,
                        color = flower.color,
                    )
                }
            }

            // 9. Parabolic flying flower slide (normal move or Undo reverse slide)
            state.flyingFlower?.let { ff ->
                val t = flyingProgress.value
                val startPt = slotCenter(ff.fromRope, ff.fromSlot)
                val endPt = slotCenter(ff.toRope, ff.toSlot)
                val dist = abs(endPt.x - startPt.x)
                val arcHeight = (dist * 0.28f + 54f).coerceIn(54f, 150f)
                val x = lerp(startPt.x, endPt.x, t)
                val y = lerp(startPt.y, endPt.y, t) - sin(t * PI.toFloat()) * arcHeight
                drawFlowerNode(
                    center = Offset(x, y),
                    radius = flowerRadius,
                    flower = ff.flower,
                    isSelected = !ff.isUndo,
                    pulsePhase = pulsePhase,
                    scaleMultiplier = 1.08f + 0.08f * sin(t * PI.toFloat()),
                )
            }

            // 10. Animated dotted Hint trajectory arrow
            state.activeHint?.let { hint ->
                if (hint.fromRope in ropeXs.indices && hint.toRope in ropeXs.indices) {
                    val srcSlot = (state.ropes[hint.fromRope].flowers.lastIndex).coerceAtLeast(0)
                    val dstSlot = (state.ropes[hint.toRope].flowers.size).coerceAtMost(ROPE_CAPACITY - 1)
                    drawHintArrow(
                        start = slotCenter(hint.fromRope, srcSlot),
                        end = slotCenter(hint.toRope, dstSlot),
                        phase = pulsePhase,
                    )
                }
            }
        }
    }
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
