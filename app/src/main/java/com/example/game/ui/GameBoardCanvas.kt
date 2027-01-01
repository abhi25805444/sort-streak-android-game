package com.example.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.PotKind
import com.example.game.model.RIBBON_CAPACITY
import com.example.game.ui.canvas.drawCheckmarkCircle
import com.example.game.ui.canvas.drawFlowerBlossom
import com.example.game.ui.canvas.drawFlowerNode
import com.example.game.ui.canvas.drawHintArrow
import com.example.game.ui.canvas.drawKeyUnlockTrail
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

private class SlotPhysics(initialXFrac: Float) {
    val xFrac = Animatable(initialXFrac)
    val tiltDeg = Animatable(0f)
    val unrollScaleY = Animatable(1f)
}

/**
 * Root-space geometry of a blooming pot when it hands off from GameBoardCanvas
 * to the unclipped top-level flying overlay in SortStreakScreen (240ms -> 620ms).
 */
data class BloomPotLaunchAnchor(
    val animId: Long,
    val centerXInRoot: Float,
    val bottomYInRoot: Float,
    val potWidth: Float,
    val potHeight: Float,
)

const val BLOOM_TOTAL_DURATION_MS = 620
const val BLOOM_HANDOFF_MS = 240f
const val BLOOM_HANDOFF_FRACTION = BLOOM_HANDOFF_MS / BLOOM_TOTAL_DURATION_MS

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
    onBloomPotAnchorCaptured: (BloomPotLaunchAnchor) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val boardCd = stringResource(R.string.cd_game_board)
    val density = LocalDensity.current
    val dragThresholdPx = with(density) { 8.dp.toPx() }
    val bloomPopLiftPx = with(density) { 12.dp.toPx() }
    var boardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var boardSize by remember { mutableStateOf(IntSize.Zero) }

    // Always read freshest state & callbacks inside pointerInput(Unit) so gestures NEVER cancel mid-drag!
    val latestState by rememberUpdatedState(state)
    val latestStartDrag by rememberUpdatedState(onStartDragging)
    val latestUpdateDrag by rememberUpdatedState(onUpdateDrag)
    val latestFinishDrag by rememberUpdatedState(onFinishDrag)
    val latestTapSelect by rememberUpdatedState(onTapSelectFlower)
    val latestAttemptDrop by rememberUpdatedState(onAttemptDrop)
    val latestCancelMove by rememberUpdatedState(onCancelMove)

    val infinite = rememberInfiniteTransition(label = "ribbon_pulse")
    // 1.8s smooth breathing loop matching Key Pot radiance & halo
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse_phase",
    )
    val tutorialPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "tutorial_hand_phase",
    )

    // Deterministic per-slot physics keyed by stable RibbonSlot.id (zero overshoot, zero teleport!)
    val slotPhysicsMap = remember { mutableStateMapOf<Long, SlotPhysics>() }
    val lastLevelTrigger = remember { arrayOf(-1L) }

    val ribbonIdsKey = state.activeRibbons.map { it.id }
    LaunchedEffect(ribbonIdsKey, state.levelEntryTrigger) {
        val ribbons = state.activeRibbons
        if (ribbons.isEmpty()) return@LaunchedEffect

        val isFreshLevel = lastLevelTrigger[0] != state.levelEntryTrigger
        lastLevelTrigger[0] = state.levelEntryTrigger

        val activeIds = ribbons.map { it.id }.toSet()
        slotPhysicsMap.keys.toList().forEach { id ->
            if (id !in activeIds) slotPhysicsMap.remove(id)
        }

        val count = ribbons.size
        ribbons.forEachIndexed { idx, slot ->
            val targetFrac = (idx + 0.5f) / count
            val existing = slotPhysicsMap[slot.id]

            if (isFreshLevel) {
                // Level Start Arrival: stagger columns in from right with damped pendulum swing
                val phys = SlotPhysics(initialXFrac = 1.25f + idx * 0.14f)
                slotPhysicsMap[slot.id] = phys
                launch {
                    delay(idx * 45L)
                    launch {
                        phys.xFrac.animateTo(targetFrac, tween(480, easing = FastOutSlowInEasing))
                    }
                    phys.tiltDeg.snapTo(13f)
                    phys.tiltDeg.animateTo(
                        0f,
                        keyframes {
                            durationMillis = 650
                            13f at 0
                            -5f at 280
                            2f at 480
                            0f at 650
                        },
                    )
                }
            } else if (existing == null) {
                val isExtraBuffer = slot.id == state.extraBufferSlotId
                if (isExtraBuffer) {
                    // Extra Buffer Spawn: drop in place and unroll white ribbon downward (scaleY 0 -> 1)
                    val phys = SlotPhysics(initialXFrac = targetFrac)
                    slotPhysicsMap[slot.id] = phys
                    launch {
                        phys.unrollScaleY.snapTo(0f)
                        phys.unrollScaleY.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                    }
                    launch {
                        phys.tiltDeg.animateTo(
                            0f,
                            keyframes {
                                durationMillis = 520
                                5f at 120
                                -4f at 280
                                1.5f at 410
                                0f at 520
                            },
                        )
                    }
                } else {
                    // Queued Pot Arrival: glide smoothly from right edge with trailing pendulum tilt
                    val phys = SlotPhysics(initialXFrac = 1.24f)
                    slotPhysicsMap[slot.id] = phys
                    launch {
                        phys.xFrac.animateTo(targetFrac, tween(420, easing = FastOutSlowInEasing))
                    }
                    launch {
                        phys.tiltDeg.snapTo(11f)
                        phys.tiltDeg.animateTo(
                            0f,
                            keyframes {
                                durationMillis = 550
                                11f at 0
                                -4f at 250
                                1.5f at 420
                                0f at 550
                            },
                        )
                    }
                }
            } else {
                // Existing slot shifting inward/re-centering: smooth glide + direction-matched pendulum sway
                val delta = targetFrac - existing.xFrac.value
                if (abs(delta) > 0.004f) {
                    val dir = if (delta < 0f) 1f else -1f
                    launch {
                        existing.xFrac.animateTo(targetFrac, tween(380, easing = FastOutSlowInEasing))
                    }
                    launch {
                        existing.tiltDeg.animateTo(
                            0f,
                            keyframes {
                                durationMillis = 420
                                (dir * 6f) at 90
                                (-dir * 2f) at 270
                                0f at 420
                            },
                        )
                    }
                }
            }
        }
    }

    // Snappy landing spring bounce & mini-petal burst progress
    val landingProgress = remember { Animatable(1f) }
    LaunchedEffect(state.landingJuice?.id) {
        if (state.landingJuice != null) {
            landingProgress.snapTo(0f)
            landingProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    // Clean Full Bloom sequence (620ms total: 0-240ms pop+retract+check in board, 240-620ms unclipped flight overlay)
    val bloomAnimProgress = remember { Animatable(0f) }
    val latestAnchorCallback by rememberUpdatedState(onBloomPotAnchorCaptured)
    LaunchedEffect(state.fullBloomAnim?.id, boardOriginInRoot, boardSize) {
        val anim = state.fullBloomAnim
        if (anim != null && boardSize.width > 0 && boardSize.height > 0 && state.activeRibbons.isNotEmpty()) {
            val m = computeBoardMetrics(boardSize.width.toFloat(), boardSize.height.toFloat(), state.activeRibbons.size)
            val rIdx = anim.ribbonIndex.coerceIn(0, state.activeRibbons.lastIndex)
            val frac = slotPhysicsMap[state.activeRibbons[rIdx].id]?.xFrac?.value
                ?: ((rIdx + 0.5f) / state.activeRibbons.size)
            val rx = m.innerLeft + m.innerWidth * frac
            latestAnchorCallback(
                BloomPotLaunchAnchor(
                    animId = anim.id,
                    centerXInRoot = boardOriginInRoot.x + rx,
                    bottomYInRoot = boardOriginInRoot.y + m.rackTop + 4f - bloomPopLiftPx,
                    potWidth = m.potWidth * 1.14f,
                    potHeight = m.potHeight * 1.14f,
                )
            )
        }
    }
    LaunchedEffect(state.fullBloomAnim?.id) {
        if (state.fullBloomAnim != null) {
            bloomAnimProgress.snapTo(0f)
            bloomAnimProgress.animateTo(1f, tween(BLOOM_TOTAL_DURATION_MS, easing = LinearEasing))
        } else {
            bloomAnimProgress.snapTo(0f)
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

    // Lock breaking animation + golden key sparkle trail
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
            .onGloballyPositioned { coords ->
                boardOriginInRoot = coords.positionInRoot()
                boardSize = coords.size
            }
            // Clip left/right edges ONLY so rising bouquets, pots & sparkles are NEVER sliced vertically!
            .drawWithContent {
                clipRect(
                    left = 0f,
                    top = -10_000f,
                    right = size.width,
                    bottom = size.height + 10_000f,
                ) {
                    this@drawWithContent.drawContent()
                }
            }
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
                            if (existingMove != null &&
                                existingMove.mode == MoveMode.SELECTED &&
                                touchedCol != null &&
                                touchedCol != existingMove.sourceCol
                            ) {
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

                            if (touchedCol == null || touchedFlowerIdx == null) {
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
                                latestTapSelect(touchedCol, touchedFlowerIdx)
                            }
                        } finally {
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

            // Resolve each column's exact animated horizontal center strictly inside shelf inner bounds
            val ropeXs = ribbons.mapIndexed { idx, slot ->
                val frac = slotPhysicsMap[slot.id]?.xFrac?.value ?: ((idx + 0.5f) / ribbonCount)
                m.innerLeft + m.innerWidth * frac
            }
            val ropeTilts = ribbons.map { slot -> slotPhysicsMap[slot.id]?.tiltDeg?.value ?: 0f }
            val ropeUnrolls = ribbons.map { slot -> slotPhysicsMap[slot.id]?.unrollScaleY?.value ?: 1f }

            val activeMove = state.activeMove
            val validTargets = state.validDropTargets
            val hoveredCol = state.hoveredCol

            val liftedChain = if (activeMove != null && activeMove.sourceCol in ribbons.indices) {
                val srcFlowers = ribbons[activeMove.sourceCol].flowers
                if (activeMove.startIndex in srcFlowers.indices) {
                    srcFlowers.slice(activeMove.startIndex until srcFlowers.size)
                } else emptyList()
            } else emptyList()

            val bloomAnim = state.fullBloomAnim
            val bloomP = bloomAnimProgress.value

            // 1. Valid Destination Pills & Active Hover Golden-Amber Glow (hidden immediately during Full Bloom!)
            val tutorialSpec = state.tutorialSpec
            val highlightDestinations = when {
                bloomAnim != null -> emptySet()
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

                    drawCheckmarkCircle(
                        center = Offset(rx, m.ropeBottomY + m.ropeWidth * 1.45f),
                        radius = (m.flowerRadius * 0.42f).coerceIn(11f, 17f),
                    )
                }
            }

            // 2. Color-matched satin ribbons anchored at eyelet pivot (50%, 0%) with pendulum tilt & bloom retract
            ribbons.forEachIndexed { rIdx, slot ->
                val isBloomRibbon = bloomAnim != null && bloomAnim.ribbonIndex == rIdx
                // Retract ribbon smoothly upward into eyelet during 0–240ms so NO dead rope hangs!
                val retractScaleY = if (isBloomRibbon) {
                    (1f - ((bloomP - 0.06f) / 0.30f).coerceIn(0f, 1f)).coerceAtLeast(0f)
                } else ropeUnrolls[rIdx]

                if (retractScaleY > 0.02f) {
                    val pivot = Offset(ropeXs[rIdx], m.ropeTopY)
                    val curBottomY = m.ropeTopY + (m.ropeBottomY - m.ropeTopY) * retractScaleY
                    withTransform({
                        rotate(ropeTilts[rIdx], pivot)
                    }) {
                        drawSatinRibbon(
                            x = ropeXs[rIdx],
                            topY = m.ropeTopY,
                            bottomY = curBottomY,
                            ribbonWidth = m.ropeWidth,
                            targetColor = if (slot.kind == PotKind.WHITE_BUFFER) null else slot.targetColor,
                        )
                    }
                }
            }

            // 3. Thicker beveled light-oak wooden shelf & metallic eyelets (at settled positions inside shelf caps)
            drawWoodenRack(
                left = m.rackLeft,
                top = m.rackTop,
                width = m.rackWidth,
                height = m.rackHeight,
                ropeXs = ropeXs.filter { it in (m.rackLeft + 12f)..(m.rackLeft + m.rackWidth - 12f) },
                eyeletRadius = m.eyeletRadius,
            )

            // 4. Ceramic flower pots sitting prominently on top of the shelf
            ribbons.forEachIndexed { rIdx, slot ->
                val rx = ropeXs[rIdx]
                if (bloomAnim != null && bloomAnim.ribbonIndex == rIdx) {
                    // Beat 1 (0–240ms): Bloom pop in-place with attached snappy green ✓ fading out by 220ms.
                    // At 240ms+, the top-level SortStreakScreen overlay flies the pot unclipped to the progress shelf!
                    if (bloomP < BLOOM_HANDOFF_FRACTION) {
                        val popT = (bloomP / BLOOM_HANDOFF_FRACTION).coerceIn(0f, 1f)
                        val easedPop = sin(popT * PI.toFloat() * 0.5f)
                        val curBottomY = m.rackTop + 4f - bloomPopLiftPx * easedPop
                        val potScale = 1f + 0.14f * easedPop

                        drawMiniShelfPot(
                            centerX = rx,
                            bottomY = curBottomY,
                            potWidth = m.potWidth * potScale,
                            potHeight = m.potHeight * potScale,
                            color = bloomAnim.color,
                        )

                        // Brief snappy green ✓ attached inside the pot body, fading out cleanly by 220ms!
                        val elapsedMs = bloomP * BLOOM_TOTAL_DURATION_MS
                        if (elapsedMs < 220f) {
                            val checkIn = (elapsedMs / 85f).coerceIn(0f, 1f)
                            val checkOut = if (elapsedMs > 135f) (1f - (elapsedMs - 135f) / 85f).coerceIn(0f, 1f) else 1f
                            val checkScale = 0.55f + 0.55f * sin(checkIn * PI.toFloat() * 0.5f)
                            val checkCenter = Offset(rx, curBottomY - m.potHeight * potScale * 0.44f)
                            drawCheckmarkCircle(
                                center = checkCenter,
                                radius = (m.potWidth * 0.22f * checkScale).coerceIn(10f, 22f),
                                alpha = checkOut,
                            )
                        }
                    }
                    drawSparkleBurst(
                        center = Offset(rx, m.rackTop - m.potHeight * 0.42f),
                        progress = bloomP,
                        color = bloomAnim.color.lightColor,
                        maxRadius = m.potWidth * 1.45f,
                        count = 14,
                    )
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

            // 6. Stationary flowers anchored to eyelet pendulum tilt + clean straight ascent clear animation
            val lp = landingProgress.value
            val landing = state.landingJuice

            ribbons.forEachIndexed { rIdx, slot ->
                val rx = ropeXs[rIdx]
                val pivot = Offset(rx, m.ropeTopY)
                val isBloomRibbon = bloomAnim != null && bloomAnim.ribbonIndex == rIdx
                val shakeX = if (state.lockedShakeRibbonIndex == rIdx) {
                    sin(lockShake.value * 6f * PI.toFloat()) * 9f * (1f - lockShake.value)
                } else 0f

                withTransform({
                    rotate(ropeTilts[rIdx], pivot)
                }) {
                    slot.flowers.forEachIndexed { sIdx, flower ->
                        val hideBecauseDragging = activeMove != null &&
                            activeMove.mode == MoveMode.DRAGGING &&
                            activeMove.sourceCol == rIdx &&
                            sIdx >= activeMove.startIndex
                        if (hideBecauseDragging) return@forEachIndexed

                        val baseCenter = Offset(rx + shakeX, m.firstSlotY + sIdx * m.slotStep)

                        if (isBloomRibbon) {
                            // Clean straight upward cascade finishing by ~240ms (zero zig-zag!)
                            val reverseOrder = (slot.flowers.lastIndex - sIdx).coerceAtLeast(0)
                            val stagger = reverseOrder * 0.032f
                            val lt = ((bloomP - stagger) / 0.24f).coerceIn(0f, 1f)
                            if (lt < 1f) {
                                val fy = lerp(baseCenter.y, m.rackTop - m.potHeight * 0.36f, lt * lt)
                                val sc = (1f - 0.52f * lt).coerceAtLeast(0.28f)
                                drawFlowerBlossom(
                                    center = Offset(rx, fy), // Strictly centered along ribbon!
                                    radius = m.flowerRadius * sc,
                                    color = flower.color,
                                    alpha = (1f - lt * 0.35f),
                                )
                            }
                        } else {
                            val isSelectedSubItem = activeMove != null &&
                                activeMove.mode == MoveMode.SELECTED &&
                                activeMove.sourceCol == rIdx &&
                                sIdx >= activeMove.startIndex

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
            }

            // 7. Drifting colored mini-petals bursting from drop connection point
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

            // 9. Golden Key sparkle trail arcing from Key Pot -> Locked Flower + vine burst!
            state.lockBreakAnims.forEach { anim ->
                if (anim.ribbonIndex in ropeXs.indices) {
                    val p = lockBreakProgress.value
                    val pt = Offset(ropeXs[anim.ribbonIndex], m.firstSlotY + anim.slotIndex * m.slotStep)
                    val originCol = anim.originRibbonIndex
                    if (originCol != null && p < 0.65f) {
                        val originX = m.ropeX(originCol.coerceIn(0, ribbons.lastIndex))
                        val originPt = Offset(originX, m.rackTop - m.potHeight * 0.45f)
                        drawKeyUnlockTrail(originPt, pt, (p / 0.65f).coerceIn(0f, 1f))
                    }
                    if (p >= 0.45f) {
                        val bp = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        drawSparkleBurst(pt, bp, GoldGlow, m.flowerRadius * 2.2f, 12)
                    }
                    if (p < 0.85f) {
                        drawVineLockOverlay(
                            center = Offset(pt.x, pt.y + p * m.slotStep * 1.05f),
                            radius = m.flowerRadius * (1f - p * 0.55f),
                            keyColor = anim.keyColor,
                            pulsePhase = pulsePhase,
                        )
                    }
                }
            }

            // 10. Animated Hint dotted trajectory arrow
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

            // 11. EXACT 1:1 Pointer-Tracked Dragged Sub-Chain
            if (activeMove != null && activeMove.mode == MoveMode.DRAGGING && liftedChain.isNotEmpty()) {
                val anchor = activeMove.currentOffset - activeMove.grabOffset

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

            // 12. Animated Level 1 Tutorial Gloved Hand + Ghost Chain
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
    val innerLeft: Float,
    val innerWidth: Float,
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
    fun ropeX(idx: Int): Float = innerLeft + colWidth * (idx + 0.5f)
}

private fun resolveColumnHit(x: Float, m: BoardMetrics, ribbonCount: Int): Int? {
    if (ribbonCount <= 0) return null
    val leftBound = m.innerLeft - m.colWidth * 0.45f
    val rightBound = m.innerLeft + m.innerWidth + m.colWidth * 0.45f
    if (x < leftBound || x > rightBound) return null
    return ((x - m.innerLeft) / m.colWidth).toInt().coerceIn(0, ribbonCount - 1)
}

private fun computeBoardMetrics(w: Float, h: Float, ribbonCount: Int): BoardMetrics {
    val horizontalPad = w * 0.04f
    val rackWidth = w - horizontalPad * 2f
    val rackHeight = (h * 0.050f).coerceIn(22f, 40f)
    // Inner bounds keep every column strictly inside the brass shelf caps (zero overshoot!)
    val capInset = rackHeight * 0.58f
    val innerLeft = horizontalPad + capInset
    val innerWidth = (rackWidth - capInset * 2f).coerceAtLeast(100f)

    val eyeletRadius = (rackHeight * 0.34f).coerceIn(7f, 13f)
    val colWidth = innerWidth / ribbonCount.coerceAtLeast(1)
    val maxPotWidth = maxOf(58f, minOf(colWidth * 0.88f, w * 0.19f, 148f))
    val potWidth = (colWidth * 0.84f).coerceIn(58f, maxPotWidth)
    val maxPotHeight = maxOf(44f, minOf(h * 0.105f, 110f))
    val potHeight = (potWidth * 0.72f).coerceIn(44f, maxPotHeight)
    // Keep compact headroom above pots for blooming glow & bobbing "KEY" badge (eliminates empty vertical void!)
    val headroomAbovePot = (h * 0.044f).coerceIn(36f, 64f)
    val minRackTop = h * 0.108f
    val maxRackTop = maxOf(minRackTop, h * 0.155f)
    val rackTop = (potHeight + headroomAbovePot).coerceIn(minRackTop, maxRackTop)
    val ropeTopY = rackTop + rackHeight + eyeletRadius * 0.65f
    val ropeBottomMargin = (h * 0.068f).coerceIn(30f, 56f)
    val ropeBottomY = (h - ropeBottomMargin).coerceAtLeast(ropeTopY + 140f)
    val ropeLen = ropeBottomY - ropeTopY
    val slotStep = (ropeLen - h * 0.028f) / (RIBBON_CAPACITY + 0.22f)
    val firstSlotY = ropeTopY + slotStep * 0.62f
    val flowerRadius = minOf(colWidth * 0.39f, slotStep * 0.45f).coerceAtLeast(16f)
    val ropeWidth = (flowerRadius * 0.24f).coerceIn(8f, 15f)

    return BoardMetrics(
        rackLeft = horizontalPad,
        rackWidth = rackWidth,
        innerLeft = innerLeft,
        innerWidth = innerWidth,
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
