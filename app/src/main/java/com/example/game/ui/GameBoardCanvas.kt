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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.PotKind
import com.example.game.model.RIBBON_CAPACITY
import com.example.game.ui.canvas.drawCheckmarkCircle
import com.example.game.ui.canvas.drawFlowerBlossom
import com.example.game.ui.canvas.drawFlowerNode
import com.example.game.ui.canvas.drawHintArrow
import com.example.game.ui.canvas.drawLandingPetalBurst
import com.example.game.ui.canvas.drawMiniShelfPot
import com.example.game.ui.canvas.drawRibbonPot
import com.example.game.ui.canvas.drawSatinRibbon
import com.example.game.ui.canvas.drawSparkleBurst
import com.example.game.ui.canvas.drawTutorialHandGuide
import com.example.game.ui.canvas.drawVineLockOverlay
import com.example.game.ui.canvas.drawWoodenRack
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldStar
import com.example.ui.theme.MintHighlightFill
import com.example.ui.theme.ValidGreenBorder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun GameBoardCanvas(
    state: GameUiState,
    onStartDragging: (
        sourceCol: Int,
        startIndex: Int,
        pointerId: Long,
        startOffset: Offset,
        currentOffset: Offset,
        grabOffset: Offset,
        hoveredCol: Int?,
    ) -> Unit,
    onUpdateDrag: (currentOffset: Offset, hoveredCol: Int?) -> Unit,
    onFinishDrag: (targetCol: Int?) -> Unit,
    onTapSelectFlower: (col: Int, startIndex: Int) -> Unit,
    onAttemptDrop: (fromCol: Int, startIndex: Int, toCol: Int) -> Unit,
    onCancelMove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardCd = stringResource(R.string.cd_game_board)
    val density = LocalDensity.current
    val dragThresholdPx = with(density) { 8.dp.toPx() }

    // Always read freshest state & callbacks inside pointerInput(Unit) so gestures NEVER cancel mid-drag!
    val latestState by rememberUpdatedState(state)
    val latestStartDrag by rememberUpdatedState(onStartDragging)
    val latestUpdateDrag by rememberUpdatedState(onUpdateDrag)
    val latestFinishDrag by rememberUpdatedState(onFinishDrag)
    val latestTapSelect by rememberUpdatedState(onTapSelectFlower)
    val latestAttemptDrop by rememberUpdatedState(onAttemptDrop)
    val latestCancelMove by rememberUpdatedState(onCancelMove)

    val infinite = rememberInfiniteTransition(label = "ribbon_pulse")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse_phase",
    )
    // Smooth 1.8s repeating loop for the Level 1 gloved tutorial hand + ghost sub-chain
    val tutorialPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "tutorial_hand_phase",
    )

    // Snappy landing spring bounce & mini-petal burst progress
    val landingProgress = remember { Animatable(1f) }
    LaunchedEffect(state.landingJuice?.id) {
        if (state.landingJuice != null) {
            landingProgress.snapTo(0f)
            landingProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }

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

    // Sliding queue leftward shift + new pot slide-in from right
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
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Single persistent pointerInput coroutine prevents mid-gesture cancellation & stuck drags!
                .pointerInput(Unit) {
                    awaitEachGesture {
                        var isDraggingNow = false
                        try {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val snap = latestState
                            if (snap.showVictoryModal || snap.fullBloomAnim != null || snap.isLoading) {
                                return@awaitEachGesture
                            }
                            val ribbons = snap.activeRibbons
                            if (ribbons.isEmpty()) return@awaitEachGesture

                            val m = computeBoardMetrics(size.width.toFloat(), size.height.toFloat(), ribbons.size)
                            val downPos = down.position
                            val touchedCol = resolveColumnHit(downPos.x, m, ribbons.size)

                            // Check if a flower exists at touch position
                            val touchedFlowerIdx = if (touchedCol != null) {
                                val colFlowers = ribbons[touchedCol].flowers
                                var hit: Int? = null
                                for (i in colFlowers.indices.reversed()) {
                                    val cy = m.firstSlotY + i * m.slotStep
                                    if (abs(downPos.y - cy) <= m.slotStep * 0.54f) {
                                        hit = i
                                        break
                                    }
                                }
                                hit
                            } else null

                            val existingMove = snap.activeMove
                            // 1. If a move is ALREADY selected and player taps a DIFFERENT column -> immediately drop!
                            if (existingMove != null &&
                                existingMove.mode == MoveMode.SELECTED &&
                                touchedCol != null &&
                                touchedCol != existingMove.sourceCol
                            ) {
                                // Wait for release quickly so accidental drags don't double-trigger
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) {
                                        ch.consume()
                                        latestAttemptDrop(existingMove.sourceCol, existingMove.startIndex, touchedCol)
                                        break
                                    }
                                }
                                return@awaitEachGesture
                            }

                            // 2. Otherwise track pending press on a flower (supports both tap-to-select AND drag > 8dp)
                            if (touchedCol == null || touchedFlowerIdx == null) {
                                // Tapped empty area outside any flower
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) {
                                        ch.consume()
                                        if (existingMove?.mode == MoveMode.SELECTED) {
                                            if (touchedCol != null && touchedCol != existingMove.sourceCol) {
                                                latestAttemptDrop(existingMove.sourceCol, existingMove.startIndex, touchedCol)
                                            } else {
                                                latestCancelMove()
                                            }
                                        }
                                        break
                                    }
                                }
                                return@awaitEachGesture
                            }

                            // Compute exact flower center & grabOffset ONCE (no double-offset!)
                            val flowerCenter = Offset(m.ropeX(touchedCol), m.firstSlotY + touchedFlowerIdx * m.slotStep)
                            val grabOffset = downPos - flowerCenter

                            var lastPos = downPos
                            var canceled = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) {
                                    canceled = true
                                    break
                                }
                                lastPos = change.position
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }

                                val dx = lastPos.x - downPos.x
                                val dy = lastPos.y - downPos.y
                                val dist = hypot(dx, dy)
                                val hoverCol = if (lastPos.y in 0f..size.height.toFloat()) {
                                    resolveColumnHit(lastPos.x, m, ribbons.size)
                                } else null

                                if (!isDraggingNow && dist > dragThresholdPx) {
                                    isDraggingNow = true
                                    latestStartDrag(
                                        touchedCol,
                                        touchedFlowerIdx,
                                        down.id.value,
                                        downPos,
                                        lastPos,
                                        grabOffset,
                                        hoverCol,
                                    )
                                    change.consume()
                                } else if (isDraggingNow) {
                                    latestUpdateDrag(lastPos, hoverCol)
                                    change.consume()
                                }
                            }

                            if (isDraggingNow) {
                                if (canceled) {
                                    latestCancelMove()
                                } else {
                                    val dropCol = if (lastPos.y in 0f..size.height.toFloat()) {
                                        resolveColumnHit(lastPos.x, m, ribbons.size)
                                    } else null
                                    latestFinishDrag(dropCol)
                                }
                            } else if (!canceled) {
                                // Release <= 8dp -> clean tap-to-select / toggle deselect!
                                latestTapSelect(touchedCol, touchedFlowerIdx)
                            }
                        } finally {
                            // Safety guarantee: never leave a stuck DRAGGING state on cancellation
                            if (isDraggingNow && latestState.activeMove?.mode == MoveMode.DRAGGING) {
                                latestCancelMove()
                            }
                        }
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            val ribbons = state.activeRibbons
            if (w <= 1f || h <= 1f || ribbons.isEmpty()) return@Canvas

            val ribbonCount = ribbons.size
            val m = computeBoardMetrics(w, h, ribbonCount)

            // Horizontal offset for sliding queue transition
            val sp = slideProgress.value
            fun ribbonDrawX(idx: Int): Float {
                val baseX = m.ropeX(idx)
                if (sp >= 0.999f) return baseX
                val incomingIdx = state.incomingPotIndex
                val shiftedFrom = state.shiftedFromIndex
                return when {
                    incomingIdx != null && idx == incomingIdx -> baseX + (1f - sp) * (m.colWidth * 1.65f + 80f)
                    shiftedFrom != null && idx >= shiftedFrom -> baseX + (1f - sp) * m.colWidth
                    else -> baseX
                }
            }

            val ropeXs = List(ribbonCount) { i -> ribbonDrawX(i) }
            val activeMove = state.activeMove
            val validTargets = state.validDropTargets
            val hoveredCol = state.hoveredCol

            // Derived live sub-chain from source of truth (ZERO duplicate/ghost flower list!)
            val liftedChain = if (activeMove != null && activeMove.sourceCol in ribbons.indices) {
                val srcFlowers = ribbons[activeMove.sourceCol].flowers
                if (activeMove.startIndex in srcFlowers.indices) {
                    srcFlowers.slice(activeMove.startIndex until srcFlowers.size)
                } else emptyList()
            } else emptyList()

            // 1. Valid Destination Pills & Active Hover Golden-Amber Glow (NO full outline around source column!)
            val tutorialSpec = state.tutorialSpec
            val highlightDestinations = when {
                activeMove != null -> validTargets
                tutorialSpec != null && !state.tutorialBannerPaused -> setOf(tutorialSpec.targetCol)
                else -> emptySet()
            }
            if (highlightDestinations.isNotEmpty()) {
                highlightDestinations.forEach { targetIdx ->
                    if (targetIdx !in ropeXs.indices) return@forEach
                    val rx = ropeXs[targetIdx]
                    val pillW = minOf(m.colWidth * 0.88f, m.flowerRadius * 2.48f)
                    val pillTop = m.ropeTopY - m.eyeletRadius * 0.30f
                    val pillBottom = m.ropeBottomY + m.ropeWidth * 2.0f
                    val isHovered = activeMove?.mode == MoveMode.DRAGGING && hoveredCol == targetIdx

                    if (isHovered) {
                        // Warm golden-amber hover glow
                        drawRoundRect(
                            color = Color(0x36FFC642),
                            topLeft = Offset(rx - pillW / 2f, pillTop),
                            size = Size(pillW, pillBottom - pillTop),
                            cornerRadius = CornerRadius(pillW * 0.32f, pillW * 0.32f),
                        )
                        drawRoundRect(
                            color = GoldStar,
                            topLeft = Offset(rx - pillW / 2f, pillTop),
                            size = Size(pillW, pillBottom - pillTop),
                            cornerRadius = CornerRadius(pillW * 0.32f, pillW * 0.32f),
                            style = Stroke(width = 4.2f),
                        )
                    } else {
                        // Soft translucent mint-green valid target pill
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
                                width = 3.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), pulsePhase * 28f),
                            ),
                        )
                    }

                    // Crisp green checkmark beneath ribbon tip
                    drawCheckmarkCircle(
                        center = Offset(rx, m.ropeBottomY + m.ropeWidth * 1.45f),
                        radius = (m.flowerRadius * 0.42f).coerceIn(11f, 17f),
                    )
                }
            }

            // 2. Color-matched satin ribbons hanging beneath every pot
            ribbons.forEachIndexed { rIdx, slot ->
                drawSatinRibbon(
                    x = ropeXs[rIdx],
                    topY = m.ropeTopY,
                    bottomY = m.ropeBottomY,
                    ribbonWidth = m.ropeWidth,
                    targetColor = if (slot.kind == PotKind.WHITE_BUFFER) null else slot.targetColor,
                )
            }

            // 3. Thicker beveled light-oak wooden shelf & metallic eyelets
            drawWoodenRack(
                left = m.rackLeft,
                top = m.rackTop,
                width = m.rackWidth,
                height = m.rackHeight,
                ropeXs = ropeXs,
                eyeletRadius = m.eyeletRadius,
            )

            // 4. Scaled (~35% larger) ceramic flower pots sitting prominently above flowers
            val bloomAnim = state.fullBloomAnim
            val bloomP = bloomAnimProgress.value
            ribbons.forEachIndexed { rIdx, slot ->
                val rx = ropeXs[rIdx]
                if (bloomAnim != null && bloomAnim.ribbonIndex == rIdx) {
                    val targetX = w * 0.5f
                    val targetY = -m.potHeight * 0.8f
                    val eased = bloomP * bloomP
                    drawMiniShelfPot(
                        centerX = lerp(rx, targetX, eased),
                        bottomY = lerp(m.rackTop + 4f, targetY, eased),
                        potWidth = m.potWidth * (1f + 0.16f * sin(bloomP * PI.toFloat())),
                        potHeight = m.potHeight * (1f + 0.16f * sin(bloomP * PI.toFloat())),
                        color = bloomAnim.color,
                    )
                    drawSparkleBurst(Offset(rx, m.rackTop - m.potHeight * 0.5f), bloomP, bloomAnim.color.lightColor, m.potWidth * 1.4f, 14)
                } else {
                    val fillCount = if (slot.kind == PotKind.COLORED_TARGET && slot.targetColor != null) {
                        slot.flowers.takeWhile { it.color == slot.targetColor }.size
                    } else 0
                    drawRibbonPot(
                        centerX = rx,
                        bottomY = m.rackTop + 4f,
                        potWidth = m.potWidth,
                        potHeight = m.potHeight,
                        slot = slot,
                        pulsePhase = pulsePhase,
                        fillCount = fillCount,
                    )
                }
            }

            // 5. Ghost preview outlines (alpha = 0.35f) in exact landing slots on hovered valid column
            if (activeMove != null &&
                activeMove.mode == MoveMode.DRAGGING &&
                hoveredCol != null &&
                hoveredCol in validTargets &&
                hoveredCol in ribbons.indices
            ) {
                val dstStart = ribbons[hoveredCol].flowers.size
                val rx = ropeXs[hoveredCol]
                liftedChain.forEachIndexed { offsetIdx, ghostFlower ->
                    val targetSlot = dstStart + offsetIdx
                    if (targetSlot < RIBBON_CAPACITY) {
                        drawFlowerNode(
                            center = Offset(rx, m.firstSlotY + targetSlot * m.slotStep),
                            radius = m.flowerRadius,
                            flower = ghostFlower,
                            isHighlighted = false,
                            scaleMultiplier = 1f,
                            alpha = 0.35f,
                        )
                    }
                }
            }

            // 6. Stationary flowers on every ribbon (hiding index >= startIndex ONLY while DRAGGING)
            val lp = landingProgress.value
            val landing = state.landingJuice

            ribbons.forEachIndexed { rIdx, slot ->
                val rx = ropeXs[rIdx]
                val isBloomRibbon = bloomAnim != null && bloomAnim.ribbonIndex == rIdx
                val shakeX = if (state.lockedShakeRibbonIndex == rIdx) {
                    sin(lockShake.value * 6f * PI.toFloat()) * 9f * (1f - lockShake.value)
                } else 0f

                slot.flowers.forEachIndexed { sIdx, flower ->
                    val hideBecauseDragging = activeMove != null &&
                        activeMove.mode == MoveMode.DRAGGING &&
                        activeMove.sourceCol == rIdx &&
                        sIdx >= activeMove.startIndex
                    if (hideBecauseDragging) return@forEachIndexed

                    val baseCenter = Offset(rx + shakeX, m.firstSlotY + sIdx * m.slotStep)

                    if (isBloomRibbon) {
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
                        val isSelectedSubItem = activeMove != null &&
                            activeMove.mode == MoveMode.SELECTED &&
                            activeMove.sourceCol == rIdx &&
                            sIdx >= activeMove.startIndex

                        // Snappy spring-scale bounce on freshly landed flowers!
                        val isLandedBounce = landing != null &&
                            landing.targetCol == rIdx &&
                            sIdx >= landing.landedStartIndex &&
                            sIdx < landing.landedStartIndex + landing.landedCount &&
                            lp < 1f
                        val bounceScale = if (isLandedBounce) {
                            1f + 0.18f * sin(lp * 2.5f * PI.toFloat()) * (1f - lp)
                        } else 1f

                        val liftY = if (isSelectedSubItem) {
                            -m.flowerRadius * (0.16f + 0.05f * sin(pulsePhase * 2f * PI.toFloat()))
                        } else 0f
                        val revealPop = state.revealBursts.find { it.ribbonIndex == rIdx && it.slotIndex == sIdx }
                        val scale = when {
                            isSelectedSubItem -> 1.06f
                            revealPop != null -> 1f + 0.22f * sin(revealProgress.value * PI.toFloat())
                            else -> bounceScale
                        }

                        drawFlowerNode(
                            center = Offset(baseCenter.x, baseCenter.y + liftY),
                            radius = m.flowerRadius,
                            flower = flower,
                            isHighlighted = isSelectedSubItem,
                            pulsePhase = pulsePhase,
                            scaleMultiplier = scale,
                        )
                    }
                }
            }

            // 7. Drifting colored mini-petals bursting from the connection point on valid drop!
            if (landing != null && lp < 1f && landing.targetCol in ropeXs.indices) {
                val origin = Offset(ropeXs[landing.targetCol], m.firstSlotY + landing.landedStartIndex * m.slotStep)
                drawLandingPetalBurst(
                    center = origin,
                    progress = lp,
                    color = landing.color,
                    maxDistance = m.flowerRadius * 1.95f,
                    petalCount = 6,
                )
            }

            // 8. Mystery reveal sparkles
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

            // 9. Vine lock breaking drop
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

            // 10. Animated Hint dotted trajectory arrow (only when not actively dragging)
            state.activeHint?.let { hint ->
                if (activeMove?.mode != MoveMode.DRAGGING &&
                    hint.fromRibbon in ropeXs.indices &&
                    hint.toRibbon in ropeXs.indices
                ) {
                    val startPt = Offset(ropeXs[hint.fromRibbon], m.firstSlotY + hint.fromIndex * m.slotStep)
                    val dstSize = ribbons[hint.toRibbon].flowers.size.coerceAtMost(RIBBON_CAPACITY - 1)
                    val endPt = Offset(ropeXs[hint.toRibbon], m.firstSlotY + dstSize * m.slotStep)
                    drawHintArrow(startPt, endPt, pulsePhase)
                }
            }

            // 11. EXACT 1:1 Pointer-Tracked Dragged Sub-Chain (anchored strictly at currentOffset - grabOffset!)
            if (activeMove != null && activeMove.mode == MoveMode.DRAGGING && liftedChain.isNotEmpty()) {
                val anchor = activeMove.currentOffset - activeMove.grabOffset

                // Subtle golden cord visually binding the linked sub-chain
                if (liftedChain.size > 1) {
                    drawLine(
                        color = GoldGlow.copy(alpha = 0.85f),
                        start = anchor,
                        end = Offset(anchor.x, anchor.y + (liftedChain.size - 1) * m.slotStep),
                        strokeWidth = 6.5f,
                    )
                }

                liftedChain.forEachIndexed { idx, flower ->
                    val itemPos = Offset(anchor.x, anchor.y + idx * m.slotStep)
                    drawFlowerNode(
                        center = itemPos,
                        radius = m.flowerRadius,
                        flower = flower,
                        isHighlighted = true,
                        pulsePhase = pulsePhase,
                        scaleMultiplier = 1.06f,
                    )
                }
            }

            // 12. Animated Level 1 Tutorial Gloved Hand + Ghost Chain (hidden immediately while player holds/drags!)
            if (tutorialSpec != null &&
                !state.tutorialBannerPaused &&
                activeMove == null &&
                bloomAnim == null &&
                tutorialSpec.sourceCol in ribbons.indices &&
                tutorialSpec.targetCol in ribbons.indices
            ) {
                val srcFlowers = ribbons[tutorialSpec.sourceCol].flowers
                if (tutorialSpec.startIndex in srcFlowers.indices) {
                    val tutChain = srcFlowers.slice(tutorialSpec.startIndex until srcFlowers.size)
                    val srcPt = Offset(ropeXs[tutorialSpec.sourceCol], m.firstSlotY + tutorialSpec.startIndex * m.slotStep)
                    val dstSlot = ribbons[tutorialSpec.targetCol].flowers.size.coerceAtMost(RIBBON_CAPACITY - 1)
                    val dstPt = Offset(ropeXs[tutorialSpec.targetCol], m.firstSlotY + dstSlot * m.slotStep)
                    drawTutorialHandGuide(
                        sourceCenter = srcPt,
                        targetCenter = dstPt,
                        subChain = tutChain,
                        slotStep = m.slotStep,
                        flowerRadius = m.flowerRadius,
                        phase = tutorialPhase,
                    )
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

/**
 * Generous full-column horizontal hit zone covering column width plus half-gap on each side.
 */
private fun resolveColumnHit(x: Float, m: BoardMetrics, ribbonCount: Int): Int? {
    if (ribbonCount <= 0) return null
    val leftBound = m.rackLeft - m.colWidth * 0.45f
    val rightBound = m.rackLeft + m.rackWidth + m.colWidth * 0.45f
    if (x < leftBound || x > rightBound) return null
    return ((x - m.rackLeft) / m.colWidth).toInt().coerceIn(0, ribbonCount - 1)
}

private fun computeBoardMetrics(w: Float, h: Float, ribbonCount: Int): BoardMetrics {
    val horizontalPad = w * 0.04f
    val rackWidth = w - horizontalPad * 2f
    // Thicker beveled light-oak wooden shelf
    val rackHeight = (h * 0.050f).coerceIn(22f, 40f)
    // Spacious headroom above shelf so ~35% larger ceramic pots sit prominently
    val rackTop = (h * 0.215f).coerceIn(h * 0.185f, h * 0.24f)
    val eyeletRadius = (rackHeight * 0.34f).coerceIn(7f, 13f)
    val colWidth = rackWidth / ribbonCount.coerceAtLeast(1)
    val ropeTopY = rackTop + rackHeight + eyeletRadius * 0.65f
    val ropeBottomMargin = (h * 0.072f).coerceIn(28f, 54f)
    val ropeBottomY = (h - ropeBottomMargin).coerceAtLeast(ropeTopY + 140f)
    val ropeLen = ropeBottomY - ropeTopY
    val slotStep = (ropeLen - h * 0.030f) / (RIBBON_CAPACITY + 0.24f)
    val firstSlotY = ropeTopY + slotStep * 0.64f
    val flowerRadius = minOf(colWidth * 0.37f, slotStep * 0.44f).coerceAtLeast(16f)
    val ropeWidth = (flowerRadius * 0.24f).coerceIn(8f, 15f)
    // ~35% larger ceramic pots sitting prominently on top of the light-oak shelf
    val potWidth = minOf(colWidth * 0.88f, rackTop * 0.82f).coerceIn(58f, 108f)
    val potHeight = (potWidth * 0.72f).coerceIn(44f, 78f)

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
