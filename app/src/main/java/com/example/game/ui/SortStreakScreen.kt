package com.example.game.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.AppScreen
import com.example.game.model.GameTab
import com.example.game.ui.components.BotanicalToastOverlay
import com.example.game.ui.components.BottomBoosterBar
import com.example.game.ui.components.ResetConfirmDialog
import com.example.game.ui.components.RulesGuideDialog
import com.example.game.ui.components.SettingsModal
import com.example.game.ui.components.TopHud
import com.example.game.ui.components.VictoryModal
import com.example.ui.theme.CreamCanvas
import com.example.ui.theme.DangerBg
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.InkDark
import com.example.ui.theme.WarmIvoryCard

@Composable
fun SortStreakScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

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
        viewModel.returnToHome()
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
    }
}

@Composable
private fun GamePlayContent(
    state: GameUiState,
    viewModel: GameViewModel,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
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
                onBackHome = viewModel::returnToHome,
                onOpenGuide = viewModel::onOpenGuide,
                onToggleSound = viewModel::onToggleSound,
                onRestart = viewModel::onRestartClicked,
            )

            // STRICT FIXED-HEIGHT (56.dp) OVERLAY ZONE: Zero vertical shift ever on wooden shelf!
            val hasLocks = state.activeRibbons.any { r -> r.flowers.any { it.isLocked } }
            BotanicalToastOverlay(
                toast = state.activeToast,
                modifier = Modifier.padding(horizontal = 16.dp),
                idleContent = {
                    if (state.activeTab == GameTab.DAILY || hasLocks) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.activeTab == GameTab.DAILY) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = WarmIvoryCard.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.2f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = ForestGreen, modifier = Modifier.size(13.dp))
                                        Text(stringResource(R.string.daily_banner_note), style = MaterialTheme.typography.labelSmall, color = ForestGreen)
                                    }
                                }
                            }
                            if (hasLocks) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFFFF8E1),
                                    border = BorderStroke(1.dp, Color(0xFFE9C46A)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.Lock, null, tint = Color(0xFF9C6605), modifier = Modifier.size(12.dp))
                                        Text(stringResource(R.string.err_locked_vine), style = MaterialTheme.typography.labelSmall, color = Color(0xFF8A5904))
                                    }
                                }
                            }
                        }
                    }
                },
            )

            // Main Interactive Drag-and-Drop Ribbon Board (NEVER shifts vertically!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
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
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Deadlock Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isStuck && !state.showVictoryModal,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DangerBg,
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f)),
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.WarningAmber, null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Text("No moves left — tap Undo or Restart", style = MaterialTheme.typography.labelLarge, color = DangerRed)
                        }
                    }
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
                    )
                }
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
            AlertDialog(
                onDismissRequest = viewModel::dismissRestartConfirm,
                containerColor = WarmIvoryCard,
                title = { Text(stringResource(R.string.restart_confirm_title), style = MaterialTheme.typography.titleLarge, color = InkDark) },
                text = { Text(stringResource(R.string.restart_confirm_body, state.streak), style = MaterialTheme.typography.bodyLarge, color = InkDark.copy(alpha = 0.8f)) },
                confirmButton = {
                    Button(onClick = viewModel::confirmRestart, colors = ButtonDefaults.buttonColors(containerColor = DangerRed)) {
                        Text(stringResource(R.string.restart_confirm_cta))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissRestartConfirm) {
                        Text(stringResource(R.string.cancel), color = ForestGreen)
                    }
                },
            )
        }
        if (state.showGuideDialog) {
            RulesGuideDialog(onDismiss = viewModel::onDismissGuide)
        }
    }
}
