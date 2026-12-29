package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.AppScreen
import com.example.game.model.GameTab
import com.example.game.ui.canvas.drawCornerFernSilhouette
import com.example.game.ui.canvas.drawFourPointStar
import com.example.game.ui.canvas.drawMiniShelfPot
import com.example.game.ui.canvas.drawSunlitMotes
import com.example.game.ui.components.BotanicalToastOverlay
import com.example.game.ui.components.BottomBoosterBar
import com.example.game.ui.components.BufferGuideOverlay
import com.example.ui.theme.GoldGlow
import kotlinx.coroutines.delay
import com.example.game.ui.components.LeaveLevelDialog
import com.example.game.ui.components.OutOfMovesDialog
import com.example.game.ui.components.ResetConfirmDialog
import com.example.game.ui.components.RestartConfirmDialog
import com.example.game.ui.components.RulesGuideDialog
import com.example.game.ui.components.SettingsModal
import com.example.game.ui.components.TopHud
import com.example.game.ui.components.VictoryModal
import com.example.ui.theme.CreamCanvas
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GoldFrameMid
import com.example.ui.theme.GoldStarDeep
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SortStreakScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier,
    onLevelCompleteMilestone: (Int) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.showVictoryModal) {
        if (state.showVictoryModal) {
            onLevelCompleteMilestone(state.levelNumber)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.haptics.collect { event ->
            when (event) {
                GameHapticEvent.LightTap -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                GameHapticEvent.ErrorBuzz -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                GameHapticEvent.FullBloom -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                GameHapticEvent.Victory -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    BackHandler(enabled = state.currentScreen == AppScreen.GAME) {
        viewModel.requestLeaveLevel()
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.currentScreen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "screen_switch",
        ) { screen ->
            when (screen) {
                AppScreen.HOME -> {
                    HomeScreen(
                        state = state,
                        onPlayLevel = { viewModel.playFromHome(isDaily = false) },
                        onPlayDaily = { viewModel.playFromHome(isDaily = true) },
                        onOpenSettings = viewModel::onOpenSettings,
                        onTileUnlockAnimationFinished = viewModel::onMosaicUnlockAnimationFinished,
                    )
                }

                AppScreen.GAME -> {
                    GamePlayContent(state = state, viewModel = viewModel)
                }
            }
        }

        if (state.showSettingsModal) {
            SettingsModal(
                soundEnabled = state.soundEnabled,
                vibrationEnabled = state.vibrationEnabled,
                onToggleSound = viewModel::onToggleSound,
                onToggleVibration = viewModel::onToggleVibration,
                onRequestReset = viewModel::onRequestResetProgress,
                onDismiss = viewModel::onDismissSettings,
            )
        }

        if (state.showResetConfirm) {
            ResetConfirmDialog(
                onConfirm = viewModel::onConfirmResetProgress,
                onDismiss = viewModel::onDismissResetConfirm,
            )
        }

        if (state.showLeaveConfirm) {
            LeaveLevelDialog(
                streak = state.streak,
                onKeepPlaying = viewModel::dismissLeaveConfirm,
                onLeaveToGarden = viewModel::returnToHome,
            )
        }
    }
}

@Composable
private fun GamePlayContent(
    state: GameUiState,
    viewModel: GameViewModel,
) {
    val infinite = rememberInfiniteTransition(label = "greenhouse_ambient")
    val dustPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart),
        label = "greenhouse_dust",
    )
    val fernSway by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5800, easing = LinearEasing), RepeatMode.Restart),
        label = "greenhouse_fern_sway",
    )

    var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var shelfBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var bufferButtonBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var bloomLaunchAnchor by remember { mutableStateOf<BloomPotLaunchAnchor?>(null) }
    val flyingPotProgress = remember { Animatable(0f) }

    LaunchedEffect(state.fullBloomAnim?.id) {
        if (state.fullBloomAnim != null) {
            flyingPotProgress.snapTo(0f)
            delay(BLOOM_HANDOFF_MS.toLong())
            flyingPotProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = BLOOM_TOTAL_DURATION_MS - BLOOM_HANDOFF_MS.toInt(),
                    easing = FastOutSlowInEasing,
                ),
            )
        } else {
            flyingPotProgress.snapTo(0f)
            bloomLaunchAnchor = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> overlayOriginInRoot = coords.positionInRoot() }
            .background(CreamCanvas),
    ) {
        val previewPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_botanical_backdrop_1798386559237)
        } else null
        AsyncImage(
            model = R.drawable.img_botanical_backdrop_1798386559237,
            contentDescription = stringResource(R.string.cd_garden_backdrop),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Ultra-lightweight ambient greenhouse life: soft sunlit dust motes + gentle ±2° swaying corner ferns
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawSunlitMotes(phase = dustPhase, isGreenhouse = true)
            val swayDeg = sin(fernSway * 2f * PI.toFloat()) * 2.0f
            val swayDegAlt = sin((fernSway + 0.42f) * 2f * PI.toFloat()) * 1.9f
            drawCornerFernSilhouette(
                anchor = androidx.compose.ui.geometry.Offset(-10f * density, size.height * 0.14f),
                mirrorX = false,
                angleDeg = swayDeg,
                alpha = 0.16f,
                scale = 0.92f,
            )
            drawCornerFernSilhouette(
                anchor = androidx.compose.ui.geometry.Offset(size.width + 10f * density, size.height * 0.16f),
                mirrorX = true,
                angleDeg = -swayDegAlt,
                alpha = 0.14f,
                scale = 0.88f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 640.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val tutorialSpec = state.tutorialSpec
            val isHoldingTutorialSource = state.activeMove != null &&
                tutorialSpec != null &&
                state.activeMove.sourceCol == tutorialSpec.sourceCol &&
                state.activeMove.startIndex == tutorialSpec.startIndex

            TopHud(
                activeTab = state.activeTab,
                levelNumber = state.levelNumber,
                completedShelfPots = state.completedShelfPots,
                totalTargetPots = state.totalTargetPots,
                elapsedSeconds = state.elapsedSeconds,
                moves = state.moves,
                coins = state.coins,
                soundEnabled = state.soundEnabled,
                tutorialStep = state.tutorialStep,
                tutorialBannerPaused = state.tutorialBannerPaused,
                isHoldingTutorialSource = isHoldingTutorialSource,
                onBackHome = viewModel::requestLeaveLevel,
                onOpenGuide = viewModel::onOpenGuide,
                onToggleSound = viewModel::onToggleSound,
                onShelfCanvasBoundsChanged = { shelfBoundsInRoot = it },
            )

            // STRICT FIXED-HEIGHT (68.dp) OVERLAY ZONE at zIndex(50f): Zero shift & rising pots NEVER overlap text!
            val hasLocks = state.activeRibbons.any { r -> r.flowers.any { it.isLocked } }
            BotanicalToastOverlay(
                toast = state.activeToast,
                modifier = Modifier
                    .zIndex(50f)
                    .padding(horizontal = 16.dp),
                idleContent = {
                    // Unified single centered frosted-gold pill for Key Pot / Daily challenge
                    if (hasLocks || state.activeTab == GameTab.DAILY) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xECFFF7DC),
                            border = BorderStroke(1.2.dp, GoldFrameMid.copy(alpha = 0.72f)),
                            shadowElevation = 3.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (hasLocks) Icons.Rounded.VpnKey else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = GoldStarDeep,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (hasLocks) "Bloom the glowing Key Pot to unlock!" else stringResource(R.string.daily_banner_note),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF6B4306),
                                )
                            }
                        }
                    }
                },
            )

            // Main Interactive Drag-and-Drop Ribbon Board (NEVER shifts vertically!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .zIndex(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = ForestGreen)
                } else {
                    GameBoardCanvas(
                        state = state,
                        onStartDragging = viewModel::startDragging,
                        onUpdateDrag = viewModel::updateDrag,
                        onFinishDrag = viewModel::finishDrag,
                        onTapSelectFlower = viewModel::onTapSelectFlower,
                        onAttemptDrop = viewModel::attemptDrop,
                        onCancelMove = viewModel::clearActiveMove,
                        onBloomPotAnchorCaptured = { anchor -> bloomLaunchAnchor = anchor },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Reserved bottom booster bar slot guarantees zero vertical shift when revealed at Step 4
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.showBoosterBar,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut(),
                ) {
                    BottomBoosterBar(
                        undosRemaining = state.undosRemaining,
                        canUndo = state.canUndo,
                        extraBuffersRemaining = state.extraBuffersRemaining,
                        areBoostersLockedLv2 = state.areBoostersLockedLv2,
                        onHintClick = viewModel::onHintClicked,
                        onUndoClick = viewModel::onUndoClicked,
                        onAddBufferClick = viewModel::onAddBufferClicked,
                        onResetClick = viewModel::onRestartClicked,
                        onBufferButtonBoundsChanged = { bufferButtonBoundsInRoot = it },
                    )
                }
            }
        }

        // Non-blocking, one-time smart Buffer Booster Guide overlay (zIndex 45f: zero shift, zero drag block)
        BufferGuideOverlay(
            visible = state.bufferGuideStep == BufferGuideStep.PROMPT &&
                !state.showVictoryModal &&
                !state.showRestartConfirm &&
                !state.showGuideDialog &&
                !state.showLeaveConfirm &&
                !state.showSettingsModal &&
                !state.isStuck,
            bufferBoundsInRoot = bufferButtonBoundsInRoot,
            overlayOriginInRoot = overlayOriginInRoot,
            onDismiss = viewModel::onDismissBufferGuide,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(45f),
        )

        // Top-level UNCLIPPED flying bloomed pot overlay (zIndex 60f: above board, banner & TopHud!)
        val activeBloom = state.fullBloomAnim
        val launchAnchor = bloomLaunchAnchor
        val flightT = flyingPotProgress.value
        if (activeBloom != null &&
            launchAnchor != null &&
            launchAnchor.animId == activeBloom.id &&
            flightT > 0f &&
            flightT < 1f &&
            shelfBoundsInRoot.width > 1f
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(60f),
            ) {
                val startPt = Offset(
                    x = launchAnchor.centerXInRoot - overlayOriginInRoot.x,
                    y = launchAnchor.bottomYInRoot - overlayOriginInRoot.y,
                )
                val slots = state.totalTargetPots.coerceAtLeast(1)
                val nextSlotIdx = state.completedShelfPots.size.coerceIn(0, slots - 1)
                val step = shelfBoundsInRoot.width / slots
                val endPt = Offset(
                    x = (shelfBoundsInRoot.left + step * (nextSlotIdx + 0.5f)) - overlayOriginInRoot.x,
                    y = (shelfBoundsInRoot.bottom - 8f) - overlayOriginInRoot.y,
                )
                val arcPull = if (startPt.x > endPt.x) 42f else -42f
                val ctrlPt = Offset(
                    x = (startPt.x + endPt.x) * 0.5f + arcPull,
                    y = minOf(startPt.y, endPt.y) - 64f,
                )
                fun bezier(t: Float): Offset {
                    val inv = 1f - t
                    return Offset(
                        x = inv * inv * startPt.x + 2f * inv * t * ctrlPt.x + t * t * endPt.x,
                        y = inv * inv * startPt.y + 2f * inv * t * ctrlPt.y + t * t * endPt.y,
                    )
                }

                // 5 tiny twinkling golden/petal sparkles trailing along the curved arc path
                for (i in 1..5) {
                    val tt = (flightT - i * 0.075f).coerceIn(0f, 1f)
                    if (tt <= 0f) continue
                    val sp = bezier(tt)
                    val fade = (1f - i / 6f) * (1f - flightT * 0.25f)
                    drawFourPointStar(
                        center = Offset(sp.x, sp.y - launchAnchor.potHeight * 0.28f),
                        radius = (11f - i * 1.4f).coerceAtLeast(3.5f),
                        color = if (i % 2 == 0) activeBloom.color.lightColor.copy(alpha = fade) else GoldGlow.copy(alpha = fade),
                    )
                }

                val cur = bezier(flightT)
                val scale = 1.0f + (0.45f - 1.0f) * flightT
                drawMiniShelfPot(
                    centerX = cur.x,
                    bottomY = cur.y,
                    potWidth = launchAnchor.potWidth * scale,
                    potHeight = launchAnchor.potHeight * scale,
                    color = activeBloom.color,
                )
            }
        }

        if (state.showVictoryModal) {
            VictoryModal(
                headline = state.victoryHeadline,
                starsEarned = state.victoryStars,
                bloomedPots = state.completedShelfPots,
                elapsedSeconds = state.elapsedSeconds,
                steps = state.moves,
                streak = state.streak,
                earnedCoins = state.lastEarnedCoins,
                prevMosaicTiles = state.prevMosaicTilesBeforeWin,
                newMosaicTiles = state.mosaicTilesUnlocked,
                onNextLevel = viewModel::onNextLevelFromVictory,
                onHomeClick = viewModel::returnToHome,
                onReplayClick = viewModel::onReplayCurrentLevel,
            )
        }

        if (state.showRestartConfirm) {
            RestartConfirmDialog(
                streak = state.streak,
                onConfirm = viewModel::confirmRestart,
                onDismiss = viewModel::dismissRestartConfirm,
            )
        }

        if (state.isStuck && !state.showVictoryModal && !state.showRestartConfirm && !state.showLeaveConfirm) {
            OutOfMovesDialog(
                canUndo = state.canUndo,
                onUndo = viewModel::onUndoClicked,
                onRestart = viewModel::confirmRestart,
                onDismiss = viewModel::dismissOutOfMovesDialog,
            )
        }

        if (state.showGuideDialog) {
            RulesGuideDialog(onDismiss = viewModel::onDismissGuide)
        }
    }
}
