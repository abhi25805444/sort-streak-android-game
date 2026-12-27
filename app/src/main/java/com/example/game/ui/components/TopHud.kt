package com.example.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.FlowerColor
import com.example.game.model.GameTab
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
    onBackHome: () -> Unit,
    onToggleSound: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeText = formatTimer(elapsedSeconds)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Row 1: Home Back, Level Pill, Coins, Sound, Restart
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
                    IconButton(
                        onClick = onBackHome,
                        modifier = Modifier.testTag("game_home_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_home),
                            tint = ForestGreen,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ForestGreenSoft.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.3f)),
                ) {
                    Text(
                        text = if (activeTab == GameTab.DAILY) {
                            stringResource(R.string.daily_label)
                        } else {
                            stringResource(R.string.level_label, levelNumber)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Coins badge
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, GoldFrameMid.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, stringResource(R.string.cd_coins), tint = GoldStar, modifier = Modifier.size(15.dp))
                        Text(
                            text = coins.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = GoldStarDeep,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(5.dp))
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
                Spacer(modifier = Modifier.width(5.dp))
                Surface(
                    shape = CircleShape,
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, SubtleOutline),
                    shadowElevation = 2.dp,
                ) {
                    IconButton(onClick = onRestart, modifier = Modifier.testTag("restart_level_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_restart_level),
                            tint = InkDark,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Row 2: Top Progress Shelf displaying bloomed pots (e.g. 0/8 -> 1/8 ... 8/8) + Timer & Steps
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top bloomed-pot wooden shelf
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmIvoryCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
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
                            .height(34.dp),
                    ) {
                        val slots = totalTargetPots.coerceAtLeast(1)
                        val step = size.width / slots
                        val potW = minOf(step * 0.72f, 24f)
                        val potH = potW * 0.76f
                        val shelfY = size.height - 6f

                        // Tiny wooden shelf ledge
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
                                // Empty placeholder pot silhouette
                                drawRoundRect(
                                    color = Color(0x285D6E62),
                                    topLeft = Offset(cx - potW * 0.36f, shelfY - potH * 0.85f),
                                    size = Size(potW * 0.72f, potH * 0.82f),
                                    cornerRadius = CornerRadius(4f, 4f),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pots_progress_format, completedShelfPots.size, totalTargetPots),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ForestGreen,
                    )
                }
            }

            // Timer + Steps compact pill
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ParchmentChip.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, SubtleOutline),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Timer, null, tint = InkMuted, modifier = Modifier.size(14.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = InkDark,
                    )
                    Text(
                        text = "·",
                        color = InkMuted,
                    )
                    Text(
                        text = "$moves",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ForestGreen,
                    )
                }
            }
        }
    }
}

fun formatTimer(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val mins = s / 60
    val rem = s % 60
    return "%02d:%02d".format(mins, rem)
}
