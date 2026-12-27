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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.game.model.PotKind
import com.example.game.model.RIBBON_CAPACITY
import com.example.game.ui.canvas.drawBraidedRope
import com.example.game.ui.canvas.drawCheckmarkCircle
import com.example.game.ui.canvas.drawFlowerBlossom
import com.example.game.ui.canvas.drawFlowerNode
import com.example.game.ui.canvas.drawHintArrow
import com.example.game.ui.canvas.drawMiniShelfPot
import com.example.game.ui.canvas.drawRibbonPot
import com.example.game.ui.canvas.drawSparkleBurst
import com.example.game.ui.canvas.drawVineLockOverlay
import com.example.game.ui.canvas.drawWoodenRack
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MintHighlightFill
import com.example.ui.theme.ValidGreenBorder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

private data class DragGestureState(
    val ribbonIndex: Int,
    val startIndex: Int,
    val pointerPos: Offset,
    val velocityX: Float = 0f,
)

@Composable
fun GameBoardCanvas(
    state: GameUiState,
    onStartPickup: (ribbonIndex: Int, startIndex: Int) -> Boolean,
    onTapFlowerOrRibbon: (ribbonIndex: Int, flowerIndex: Int?) -> Unit,
    onAttemptDrop: (fromRibbon: Int, startIndex: Int, toRibbon: Int) -> Unit,
    onCancelSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardCd = stringResource(R.string.cd_game_board)

    var activeDrag by remember { mutableStateOf<DragGestureState?>(null) }
    var lastBoardSize by remember { mutableStateOf(Size.Zero) }

    val infinite = rememberInfiniteTransition(label = "ribbon_pulse")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse_phase",
    )

    // Full Bloom flying pot upward animation
    val bloomAnimProgress = remember { Animatable(0f) }
    LaunchedEffect(state.fullBloomAnim?.id) {
        if (state.fullBloomAnim != null) {
            bloomAnimProgress.snapTo(0f)
            bloomAnimProgress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        } else {
            bloomAnimProgress.snapTo(0f)
        }
    }

    // Leftward slide shift + queued pot slide-in from right
    val slideProgress = remember { Animatable(1f) }
    LaunchedEffect(state.slideShiftTrigger) {
        if (state.slideShiftTrigger > 0L) {
            slideProgress.snapTo(0f)
            slideProgress.animateTo(1f, tween(390, easing = FastOutSlowInEasing))
        }
    }

    // Vine lock shake feedback
    val lockShake = remember { Animatable(0f) }
    LaunchedEffect(state.lockedShakeRibbonIndex) {
        if (state.lockedShakeRibbonIndex != null) {
            lockShake.snapTo(0f)
            lockShake.animateTo(1f, tween(340, easing = LinearEasing))
        }
    }

    // Mystery reveal burst
    val revealProgress = remember { Animatable(0f) }
    val latestRevealId = state.revealBursts.lastOrNull()?.id
    LaunchedEffect(latestRevealId) {
        if (latestRevealId != null) {
            revealProgress.snapTo(0f)
            revealProgress.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
        }
    }

    // Lock breaking animation
    val lockBreakProgress = remember { Animatable(0f) }
    val latestLockId = state.lockBreakAnims.lastOrNull()?.id
    LaunchedEffect(latestLockId) {
        if (latestLockId != null) {
            lockBreakProgress.snapTo(0f)
            lockBreakProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = boardCd }
            .testTag("game_board_canvas"),
    ) {
        val ribbons = state.activeRibbons
        val ribbonCount = ribbons.size.coerceAtLeast(1)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(ribbons, state.selection, state.showVictoryModal, state.fullBloomAnim) {
                    if (state.showVictoryModal || state.fullBloomAnim != null) return@pointerInput

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        if (w <= 1f || h <= 1f || ribbons.isEmpty()) return@awaitEachGesture

                        val metrics = computeBoardMetrics(w, h, ribbonCount)
                        val tappedRibbon = ((downPos.x - metrics.rackLeft) / metrics.colWidth)
                            .toInt()
                            .coerceIn(0, ribbonCount - 1)
                        val ribbon = ribbons[tappedRibbon]

                        // Hit-test which flower index i was touched (checks bottom-to-top generously)
                        var hitFlowerIndex: Int? = null
                        for (i in ribbon.flowers.indices.reversed()) {
                            val cy = metrics.firstSlotY + i * metrics.slotStep
                            val dy = abs(downPos.y - cy)
                            if (dy <= metrics.slotStep * 0.56f) {
                                hitFlowerIndex = i
                                break
                            }
                        }

                        var dragged = false
                        var dragStarted = false
                        var totalDist = 0f
                        var dragState: DragGestureState? = null
                        val touchSlop = viewConfiguration.touchSlop

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val delta = change.positionChange()
                            totalDist += hypot(delta.x, delta.y)

                            if (!dragStarted && totalDist > touchSlop && hitFlowerIndex != null) {
                                dragStarted = true
                                val ok = onStartPickup(tappedRibbon, hitFlowerIndex)
                                if (ok) {
                                    dragged = true
                                    dragState = DragGestureState(
                                        ribbonIndex = tappedRibbon,
                                        startIndex = hitFlowerIndex,
                                        pointerPos = change.position,
                                        velocityX = delta.x,
                                    )
                                    activeDrag = dragState
                                    change.consume()
                                }
                            } else if (dragged && dragState != null) {
                                dragState = dragState.copy(
                                    pointerPos = change.position,
                                    velocityX = delta.x.coerceIn(-25f, 25f),
                                )
                                activeDrag = dragState
                                change.consume()
                            }
                        }

                        val finishedDrag = activeDrag
                        activeDrag = null

                        if (finishedDrag != null) {
                            // Determine destination ribbon under finger release position
                            val dropIdx = ((finishedDrag.pointerPos.x - metrics.rackLeft) / metrics.colWidth)
                                .toInt()
                                .coerceIn(0, ribbonCount - 1)
                            if (dropIdx == finishedDrag.ribbonIndex) {
                                onCancelSelection()
                            } else {
                                onAttemptDrop(finishedDrag.ribbonIndex, finishedDrag.startIndex, dropIdx)
                            }
                        } else if (!dragStarted) {
                            // Clean tap fallback: select sub-chain or drop existing selection
                            onTapFlowerOrRibbon(tappedRibbon, hitFlowerIndex)
                        }
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f || ribbons.isEmpty()) return@Canvas
            if (lastBoardSize != size) lastBoardSize = size

            val m = computeBoardMetrics(w, h, ribbonCount)

            // Compute visual X offset for sliding queue transition
            val sp = slideProgress.value
            fun ribbonDrawX(idx: Int): Float {
                val baseX = m.ropeX(idx)
                if (sp >= 0.999f) return baseX
                val incomingIdx = state.incomingPotIndex
                val shiftedFrom = state.shiftedFromIndex
                return when {
                    incomingIdx != null && idx == incomingIdx -> {
                        // Slide new queued pot smoothly in from off-screen right!
                        baseX + (1f - sp) * (m.colWidth * 1.65f + 80f)
                    }
                    shiftedFrom != null && idx >= shiftedFrom -> {
                        // Shift existing pots smoothly leftward to fill cleared pot gap
                        baseX + (1f - sp) * m.colWidth
                    }
                    else -> baseX
                }
            }

            // 1. Valid drop affordances: translucent mint-green highlight + dashed border + green checkmark!
            val sel = state.selection
            val validTargets = state.validDropTargets
            if (sel != null) {
                ribbons.indices.forEach { rIdx ->
                    val rx = ribbonDrawX(rIdx)
                    val pillW = minOf(m.colWidth * 0.88f, m.flowerRadius * 2.48f)
                    val pillTop = m.ropeTopY - m.eyeletRadius * 0.35f
                    val pillBottom = m.ropeBottomY + m.ropeWidth * 2.1f

                    if (rIdx == sel.ribbonIndex) {
                        drawRoundRect(
                            color = Color(0x16E8AA1E),
                            topLeft = Offset(rx - pillW / 2f, pillTop),
                            size = Size(pillW, pillBottom - pillTop),
                            cornerRadius = CornerRadius(pillW * 0.32f, pillW * 0.32f),
                        )
                        drawRoundRect(
                            color = Color(0xFFE0A214).copy(alpha = 0.72f),
                            topLeft = Offset(rx - pillW / 2f, pillTop),
                            size = Size(pillW, pillBottom - pillTop),
                            cornerRadius = CornerRadius(pillW * 0.32f, pillW * 0.32f),
                            style = Stroke(width = 3.2f),
                        )
                    } else if (rIdx in validTargets) {
                        drawRoundRect(
                            color = MintHighlightFill,
                            topLeft = Offset(rx - pillW / 2f, pillTop),
                            size = Size(pillW, pillBottom - pillTop),
                            cornerRadius = CornerRadius(pillW * 0.32f, pillW * 0.32f),
                        )
                        drawRoundRect(
                            color = ValidGreenBorder,
                            topLeft = Offset(rx - pillW / 2f, pillTop),
                            size = Size(pillW, pillBottom - pillTop),
                            cornerRadius = CornerRadius(pillW * 0.32f, pillW * 0.32f),
                            style = Stroke(
                                width = 3.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), pulsePhase * 28f),
                            ),
                        )
                        // Checkmark indicator pill right below the wooden rack eyelet
                        drawCheckmarkCircle(
                            center = Offset(rx, m.ropeBottomY + m.ropeWidth * 0.5f),
                            radius = (m.flowerRadius * 0.44f).coerceIn(11f, 18f),
                        )
                    }
                }
            }

            // 2. Hanging braided jute ribbons
            val ropeXs = List(ribbonCount) { i -> ribbonDrawX(i) }
            ribbons.forEachIndexed { rIdx, slot ->
                drawBraidedRope(
                    x = ropeXs[rIdx],
                    topY = m.ropeTopY,
                    bottomY = m.ropeBottomY,
                    ropeWidth = m.ropeWidth,
                    isBuffer = slot.isWhiteBuffer,
                )
            }

            // 3. Carved wooden rack & brass eyelets
            drawWoodenRack(
                left = m.rackLeft,
                top = m.rackTop,
                width = m.rackWidth,
                height = m.rackHeight,
                ropeXs = ropeXs,
                eyeletRadius = m.eyeletRadius,
            )

            // 4. Overhead ceramic pots sitting flush on the wooden rack
            val bloomAnim = state.fullBloomAnim
            val bloomP = bloomAnimProgress.value
            ribbons.forEachIndexed { rIdx, slot ->
                val rx = ropeXs[rIdx]
                if (bloomAnim != null && bloomAnim.ribbonIndex == rIdx) {
                    // Pot bursting & flying up toward the top progress shelf!
                    val targetX = w * 0.5f
                    val targetY = -m.potHeight * 0.8f
                    val eased = bloomP * bloomP
                    val fx = lerp(rx, targetX, eased)
                    val fy = lerp(m.rackTop + 3f, targetY, eased)
                    drawMiniShelfPot(
                        centerX = fx,
                        bottomY = fy,
                        potWidth = m.potWidth * (1f + 0.16f * sin(bloomP * PI.toFloat())),
                        potHeight = m.potHeight * (1f + 0.16f * sin(bloomP * PI.toFloat())),
                        color = bloomAnim.color,
                    )
                    drawSparkleBurst(
                        center = Offset(rx, m.rackTop - m.potHeight * 0.5f),
                        progress = bloomP,
                        color = bloomAnim.color.lightColor,
                        maxRadius = m.potWidth * 1.45f,
                        count = 14,
                    )
                } else {
                    val matchingFillCount = if (slot.kind == PotKind.COLORED_TARGET && slot.targetColor != null) {
                        slot.flowers.takeWhile { it.color == slot.targetColor }.size
                    } else 0
                    drawRibbonPot(
                        centerX = rx,
                        bottomY = m.rackTop + 3f,
                        potWidth = m.potWidth,
                        potHeight = m.potHeight,
                        slot = slot,
                        pulsePhase = pulsePhase,
                        fillCount = matchingFillCount,
                    )
                }
            }

            // 5. Render stationary flowers hanging on every ribbon (excluding dragged tail)
            ribbons.forEachIndexed { rIdx, slot ->
                val rx = ropeXs[rIdx]
                val isBloomRibbon = bloomAnim != null && bloomAnim.ribbonIndex == rIdx
                val shakeX = if (state.lockedShakeRibbonIndex == rIdx) {
                    sin(lockShake.value * 6f * PI.toFloat()) * 9f * (1f - lockShake.value)
                } else 0f

                slot.flowers.forEachIndexed { sIdx, flower ->
                    val isBeingDragged = activeDrag != null &&
                        activeDrag!!.ribbonIndex == rIdx &&
                        sIdx >= activeDrag!!.startIndex
                    if (isBeingDragged) return@forEachIndexed

                    val baseCenter = Offset(rx + shakeX, m.firstSlotY + sIdx * m.slotStep)

                    if (isBloomRibbon) {
                        // Burst flowers upward into the pot!
                        val stagger = sIdx * 0.06f
                        val lt = ((bloomP - stagger) / (1f - stagger)).coerceIn(0f, 1f)
                        val fy = lerp(baseCenter.y, m.rackTop - m.potHeight * 0.5f, lt * lt)
                        val sc = (1f - 0.5f * lt).coerceAtLeast(0.2f)
                        drawFlowerBlossom(
                            center = Offset(rx + sin(lt * PI.toFloat()) * (if (sIdx % 2 == 0) -24f else 24f), fy),
                            radius = m.flowerRadius * sc,
                            color = flower.color,
                        )
                    } else {
                        val isClickSelected = activeDrag == null &&
                            sel != null &&
                            sel.ribbonIndex == rIdx &&
                            sIdx >= sel.startIndex
                        val liftY = if (isClickSelected) {
                            -m.flowerRadius * (0.18f + 0.07f * sin(pulsePhase * 2f * PI.toFloat()))
                        } else 0f
                        val revealPop = state.revealBursts.find { it.ribbonIndex == rIdx && it.slotIndex == sIdx }
                        val scale = when {
                            isClickSelected -> 1.07f
                            revealPop != null -> 1f + 0.22f * sin(revealProgress.value * PI.toFloat())
                            else -> 1f
                        }

                        drawFlowerNode(
                            center = Offset(baseCenter.x, baseCenter.y + liftY),
                            radius = m.flowerRadius,
                            flower = flower,
                            isHighlighted = isClickSelected,
                            pulsePhase = pulsePhase,
                            scaleMultiplier = scale,
                        )
                    }
                }
            }

            // 6. Subtle link thread line connecting selected sub-chain flowers
            if (activeDrag == null && sel != null && sel.ribbonIndex in ribbons.indices) {
                val src = ribbons[sel.ribbonIndex]
                if (sel.startIndex < src.flowers.lastIndex) {
                    val rx = ropeXs[sel.ribbonIndex]
                    val topY = m.firstSlotY + sel.startIndex * m.slotStep - m.flowerRadius * 0.18f
                    val botY = m.firstSlotY + src.flowers.lastIndex * m.slotStep - m.flowerRadius * 0.18f
                    drawLine(
                        color = GoldGlow.copy(alpha = 0.85f),
                        start = Offset(rx, topY),
                        end = Offset(rx, botY),
                        strokeWidth = 6f,
                    )
                }
            }

            // 7. Reveal sparkle bursts
            state.revealBursts.forEach { burst ->
                if (burst.ribbonIndex in ropeXs.indices) {
                    drawSparkleBurst(
                        center = Offset(ropeXs[burst.ribbonIndex], m.firstSlotY + burst.slotIndex * m.slotStep),
                        progress = revealProgress.value,
                        color = burst.color.lightColor,
                        maxRadius = m.flowerRadius * 1.9f,
                        count = 10,
                    )
                }
            }

            // 8. Lock breaking falling padlocks
            state.lockBreakAnims.forEach { anim ->
                if (anim.ribbonIndex in ropeXs.indices) {
                    val p = lockBreakProgress.value
                    val pt = Offset(ropeXs[anim.ribbonIndex], m.firstSlotY + anim.slotIndex * m.slotStep)
                    drawSparkleBurst(pt, p, anim.keyColor.lightColor, m.flowerRadius * 2f, 12)
                    if (p < 0.85f) {
                        drawVineLockOverlay(
                            center = Offset(pt.x, pt.y + p * m.slotStep * 1.15f),
                            radius = m.flowerRadius * (1f - p * 0.55f),
                            keyColor = anim.keyColor,
                        )
                    }
                }
            }

            // 9. Animated Hint trajectory arrow
            state.activeHint?.let { hint ->
                if (activeDrag == null && hint.fromRibbon in ropeXs.indices && hint.toRibbon in ropeXs.indices) {
                    val startPt = Offset(ropeXs[hint.fromRibbon], m.firstSlotY + hint.fromIndex * m.slotStep)
                    val dstSize = ribbons[hint.toRibbon].flowers.size.coerceAtMost(RIBBON_CAPACITY - 1)
                    val endPt = Offset(ropeXs[hint.toRibbon], m.firstSlotY + dstSize * m.slotStep)
                    drawHintArrow(startPt, endPt, pulsePhase)
                }
            }

            // 10. Render live dragged Spider-Solitaire sub-chain right under the player's finger!
            activeDrag?.let { drag ->
                if (drag.ribbonIndex in ribbons.indices) {
                    val tail = ribbons[drag.ribbonIndex].flowers.drop(drag.startIndex)
                    val sway = (drag.velocityX * 0.85f).coerceIn(-16f, 16f)

                    // Linked ribbon cord running through the dragged tail
                    if (tail.size > 1) {
                        drawLine(
                            color = GoldGlow.copy(alpha = 0.8f),
                            start = drag.pointerPos,
                            end = Offset(
                                drag.pointerPos.x - sway * (tail.size - 1) * 0.3f,
                                drag.pointerPos.y + (tail.size - 1) * m.slotStep * 0.92f,
                            ),
                            strokeWidth = 7f,
                        )
                    }

                    tail.forEachIndexed { idx, flower ->
                        val itemOffset = Offset(
                            x = drag.pointerPos.x - sway * idx * 0.28f,
                            y = drag.pointerPos.y + idx * m.slotStep * 0.92f,
                        )
                        drawFlowerNode(
                            center = itemOffset,
                            radius = m.flowerRadius,
                            flower = flower,
                            isHighlighted = idx == 0,
                            pulsePhase = pulsePhase,
                            scaleMultiplier = 1.12f,
                        )
                    }
                }
            }
        }
    }
}

private data class BoardMetrics(
    val rackLeft: Float,
    val rackWidth: Float,
    val rackTop: Float,
    val rackHeight: Float,
    val colWidth: Float,
    val eyeletRadius: Float,
    val ropeTopY: Float,
    val ropeBottomY: Float,
    val slotStep: Float,
    val firstSlotY: Float,
    val flowerRadius: Float,
    val ropeWidth: Float,
    val potWidth: Float,
    val potHeight: Float,
) {
    fun ropeX(idx: Int): Float = rackLeft + colWidth * (idx + 0.5f)
}

private fun computeBoardMetrics(w: Float, h: Float, ribbonCount: Int): BoardMetrics {
    val horizontalPad = w * 0.04f
    val rackWidth = w - horizontalPad * 2f
    val rackHeight = (h * 0.040f).coerceIn(18f, 34f)
    val rackTop = (h * 0.175f).coerceIn(h * 0.145f, h * 0.20f)
    val eyeletRadius = (rackHeight * 0.38f).coerceIn(6f, 12f)
    val colWidth = rackWidth / ribbonCount.coerceAtLeast(1)
    val ropeTopY = rackTop + rackHeight + eyeletRadius * 0.72f
    val ropeBottomMargin = (h * 0.068f).coerceIn(26f, 52f)
    val ropeBottomY = (h - ropeBottomMargin).coerceAtLeast(ropeTopY + 140f)
    val ropeLen = ropeBottomY - ropeTopY
    val slotStep = (ropeLen - h * 0.032f) / (RIBBON_CAPACITY + 0.22f)
    val firstSlotY = ropeTopY + slotStep * 0.66f
    val flowerRadius = minOf(colWidth * 0.37f, slotStep * 0.44f).coerceAtLeast(16f)
    val ropeWidth = (flowerRadius * 0.22f).coerceIn(6.5f, 13f)
    val potWidth = minOf(colWidth * 0.72f, rackTop * 0.66f).coerceIn(44f, 84f)
    val potHeight = (potWidth * 0.74f).coerceIn(36f, 64f)

    return BoardMetrics(
        rackLeft = horizontalPad,
        rackWidth = rackWidth,
        rackTop = rackTop,
        rackHeight = rackHeight,
        colWidth = colWidth,
        eyeletRadius = eyeletRadius,
        ropeTopY = ropeTopY,
        ropeBottomY = ropeBottomY,
        slotStep = slotStep,
        firstSlotY = firstSlotY,
        flowerRadius = flowerRadius,
        ropeWidth = ropeWidth,
        potWidth = potWidth,
        potHeight = potHeight,
    )
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
