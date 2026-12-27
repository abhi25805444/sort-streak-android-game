package com.example.game.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.example.game.model.GameTab
import com.example.game.ui.components.BottomBoosterBar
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
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Trigger tactile haptics aligned with synthesized audio cues
    LaunchedEffect(viewModel) {
        viewModel.haptics.collect { event ->
            when (event) {
                GameHapticEvent.LightTap -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                GameHapticEvent.ErrorBuzz -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                GameHapticEvent.PotBloom -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                GameHapticEvent.Victory -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CreamCanvas),
    ) {
        // Painted sunlit botanical conservatory backdrop
        val previewPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_botanical_backdrop_1798386559237)
        } else {
            null
        }
        AsyncImage(
            model = R.drawable.img_botanical_backdrop_1798386559237,
            contentDescription = stringResource(R.string.cd_garden_backdrop),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Centered responsive playfield container for phones, foldables, and tablets
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 640.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopHud(
                activeTab = state.activeTab,
                levelNumber = state.levelNumber,
                isDailyCompleted = state.isDailyCompletedToday,
                streak = state.streak,
                moves = state.moves,
                parMoves = state.parMoves,
                bloomedPots = state.bloomedCount,
                totalPots = state.totalPots,
                soundEnabled = state.soundEnabled,
                onSelectTab = viewModel::selectTab,
                onToggleSound = viewModel::onToggleSound,
                onRestart = viewModel::onRestartClicked,
            )

            // Subtle contextual chip for Daily Challenge or active special mechanics
            val hasLocks = state.ropes.any { r -> r.flowers.any { it.isLocked } }
            if (state.activeTab == GameTab.DAILY || hasLocks) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp),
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
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = ForestGreen,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.daily_banner_note),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ForestGreen,
                                )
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
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF9C6605),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = stringResource(R.string.msg_lock_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF8A5904),
                                )
                            }
                        }
                    }
                }
            }

            // Main Interactive Game Board Stage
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
                        onRopeTapped = viewModel::onRopeTapped,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Floating Deadlock Warning Pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isStuck && !state.showVictoryModal,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp),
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
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = DangerRed,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "No moves left — tap Undo or Restart",
                                style = MaterialTheme.typography.labelLarge,
                                color = DangerRed,
                            )
                        }
                    }
                }

                // Ephemeral Feedback Toast Pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.toastMessage != null && !state.isStuck && !state.showVictoryModal,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = InkDark.copy(alpha = 0.88f),
                        shadowElevation = 6.dp,
                    ) {
                        Text(
                            text = state.toastMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // Bottom Booster Toolbar
            BottomBoosterBar(
                isSolvingHint = state.isSolvingHint,
                undosRemaining = state.undosRemaining,
                canUndo = state.canUndo,
                extraRopesRemaining = state.extraRopesRemaining,
                onHintClick = viewModel::onHintClicked,
                onUndoClick = viewModel::onUndoClicked,
                onAddRopeClick = viewModel::onAddRopeClicked,
            )
        }

        // Animated Victory Modal Overlay
        if (state.showVictoryModal) {
            val shareStars = "★".repeat(state.victoryStars) + "☆".repeat((3 - state.victoryStars).coerceAtLeast(0))
            val modeLabel = if (state.activeTab == GameTab.DAILY) {
                "Daily"
            } else {
                "Level ${state.levelNumber}"
            }
            val shareText = stringResource(
                R.string.share_result_text,
                state.totalPots,
                modeLabel,
                state.moves,
                shareStars,
                state.streak,
            )
            VictoryModal(
                isDaily = state.activeTab == GameTab.DAILY,
                levelNumber = state.levelNumber,
                starsEarned = state.victoryStars,
                moves = state.moves,
                parMoves = state.parMoves,
                streak = state.streak,
                onNextLevel = viewModel::onNextLevelClicked,
                onShareResult = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, null)
                    context.startActivity(shareIntent)
                },
            )
        }

        // Restart Confirmation Dialog when win streak is active
        if (state.showRestartConfirm) {
            AlertDialog(
                onDismissRequest = viewModel::dismissRestartConfirm,
                containerColor = WarmIvoryCard,
                title = {
                    Text(
                        text = stringResource(R.string.restart_confirm_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDark,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.restart_confirm_body, state.streak),
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkDark.copy(alpha = 0.8f),
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::confirmRestart,
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    ) {
                        Text(text = stringResource(R.string.restart_confirm_cta))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissRestartConfirm) {
                        Text(text = stringResource(R.string.cancel), color = ForestGreen)
                    }
                },
            )
        }
    }
}
