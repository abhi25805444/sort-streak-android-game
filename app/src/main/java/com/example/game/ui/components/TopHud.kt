package com.example.game.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.FlowerColor
import com.example.game.model.GameTab
import com.example.game.ui.canvas.drawGreyPotSilhouette
import com.example.game.ui.canvas.drawMiniShelfPot
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenSoft
import com.example.ui.theme.GoldFrameMid
import com.example.ui.theme.GoldStar
import com.example.ui.theme.GoldStarDeep
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ParchmentChip
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmIvoryCard
import com.example.ui.theme.WoodMid

@Composable
fun TopHud(
    activeTab: GameTab,
    levelNumber: Int,
    completedShelfPots: List<FlowerColor>,
    totalTargetPots: Int,
    elapsedSeconds: Int,
    moves: Int,
    coins: Int,
    soundEnabled: Boolean,
    tutorialStep: Int? = null,
    tutorialBannerPaused: Boolean = false,
    isHoldingTutorialSource: Boolean = false,
    onBackHome: () -> Unit,
    onOpenGuide: () -> Unit,
    onToggleSound: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeText = formatTimer(elapsedSeconds)
    val showingTutorialBanner = tutorialStep != null && !tutorialBannerPaused
    val shelfAlpha by animateFloatAsState(
        targetValue = if (showingTutorialBanner) 0f else 1f,
        animationSpec = tween(180),
        label = "shelf_alpha",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Row 1: Home Back, Level Pill, Coins, ? Guide, Sound, Restart
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, SubtleOutline),
                    shadowElevation = 2.dp,
                ) {
                    IconButton(onClick = onBackHome, modifier = Modifier.testTag("game_home_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_home), tint = ForestGreen, modifier = Modifier.size(21.dp))
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ForestGreenSoft.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.3f)),
                ) {
                    Text(
                        text = if (activeTab == GameTab.DAILY) stringResource(R.string.daily_label) else stringResource(R.string.level_label, levelNumber),
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, GoldFrameMid.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, stringResource(R.string.cd_coins), tint = GoldStar, modifier = Modifier.size(15.dp))
                        Text(coins.toString(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = GoldStarDeep)
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, SubtleOutline),
                    shadowElevation = 2.dp,
                ) {
                    IconButton(onClick = onOpenGuide, modifier = Modifier.testTag("guide_rules_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.cd_guide),
                            tint = ForestGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, SubtleOutline),
                    shadowElevation = 2.dp,
                ) {
                    IconButton(onClick = onToggleSound, modifier = Modifier.testTag("sound_toggle_button")) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(if (soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
                            tint = if (soundEnabled) ForestGreen else InkMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, SubtleOutline),
                    shadowElevation = 2.dp,
                ) {
                    IconButton(onClick = onRestart, modifier = Modifier.testTag("restart_level_button")) {
                        Icon(Icons.Rounded.Refresh, stringResource(R.string.cd_restart_level), tint = InkDark, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Row 2: Fixed-height (56.dp) overlay slot holding the Top Progress Shelf AND
        // the Level 1 TutorialBanner directly over it so the wooden shelf NEVER shifts vertically!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = shelfAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, SubtleOutline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("top_progress_shelf"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                        ) {
                            val slots = totalTargetPots.coerceAtLeast(1)
                            val step = size.width / slots
                            val potW = minOf(step * 0.72f, 25f)
                            val potH = potW * 0.76f
                            val shelfY = size.height - 6f

                            // Tiny oak ledge beneath the progress pots
                            drawRoundRect(
                                color = WoodMid.copy(alpha = 0.55f),
                                topLeft = Offset(0f, shelfY),
                                size = Size(size.width, 4f),
                                cornerRadius = CornerRadius(2f, 2f),
                            )

                            for (i in 0 until slots) {
                                val cx = step * (i + 0.5f)
                                if (i < completedShelfPots.size) {
                                    drawMiniShelfPot(cx, shelfY, potW, potH, completedShelfPots[i])
                                } else {
                                    drawGreyPotSilhouette(cx, shelfY, potW, potH)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pots_progress_format, completedShelfPots.size, totalTargetPots),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ForestGreen,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ParchmentChip.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, SubtleOutline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.Timer, null, tint = InkMuted, modifier = Modifier.size(14.dp))
                        Text(timeText, style = MaterialTheme.typography.labelMedium, color = InkDark)
                        Text("·", color = InkMuted)
                        Text("$moves", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = ForestGreen)
                    }
                }
            }

            // Absolute zero-shift Tutorial Banner layered right over Row 2
            TutorialBanner(
                tutorialStep = tutorialStep,
                isPaused = tutorialBannerPaused,
                isDraggingOrSelectedSource = isHoldingTutorialSource,
                completedPots = completedShelfPots.size,
                totalPots = totalTargetPots,
            )
        }
    }
}

fun formatTimer(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}
