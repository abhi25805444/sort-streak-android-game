package com.example.game.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.GameTab
import com.example.ui.theme.FlameBg
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ParchmentChip
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmIvoryCard

@Composable
fun TopHud(
    activeTab: GameTab,
    levelNumber: Int,
    isDailyCompleted: Boolean,
    streak: Int,
    moves: Int,
    parMoves: Int,
    bloomedPots: Int,
    totalPots: Int,
    soundEnabled: Boolean,
    onSelectTab: (GameTab) -> Unit,
    onToggleSound: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Primary Top HUD Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Rounded Level / Daily segmented tab pill
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = WarmIvoryCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, SubtleOutline),
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val levelSelected = activeTab == GameTab.LEVEL
                    val levelBg by animateColorAsState(
                        if (levelSelected) ForestGreen else Color.Transparent,
                        label = "tab_level_bg",
                    )
                    val levelText by animateColorAsState(
                        if (levelSelected) Color.White else InkMuted,
                        label = "tab_level_text",
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .background(levelBg)
                            .clickable { onSelectTab(GameTab.LEVEL) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("tab_level"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.level_label, levelNumber),
                            style = MaterialTheme.typography.labelLarge,
                            color = levelText,
                            maxLines = 1,
                        )
                    }

                    val dailySelected = activeTab == GameTab.DAILY
                    val dailyBg by animateColorAsState(
                        if (dailySelected) ForestGreen else Color.Transparent,
                        label = "tab_daily_bg",
                    )
                    val dailyText by animateColorAsState(
                        if (dailySelected) Color.White else InkMuted,
                        label = "tab_daily_text",
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .background(dailyBg)
                            .clickable { onSelectTab(GameTab.DAILY) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("tab_daily"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = dailyText,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(R.string.daily_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = dailyText,
                                maxLines = 1,
                            )
                            if (isDailyCompleted) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (dailySelected) Color(0xFF9DF0B8) else ForestGreen),
                                )
                            }
                        }
                    }
                }
            }

            // Right: Sound Toggle & Restart buttons (full 48dp touch targets)
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = WarmIvoryCard.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SubtleOutline),
                    shadowElevation = 2.dp,
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("sound_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(
                                if (soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                            ),
                            tint = if (soundEnabled) ForestGreen else InkMuted,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = WarmIvoryCard.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SubtleOutline),
                    shadowElevation = 2.dp,
                ) {
                    IconButton(
                        onClick = onRestart,
                        modifier = Modifier.testTag("restart_level_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_restart_level),
                            tint = InkDark,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }
        }

        // Subheader metrics row: Flame streak chip, Move/Par counter, and Pot progress pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Flame Win Streak Chip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = FlameBg.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, FlameOrange.copy(alpha = 0.35f)),
                shadowElevation = 1.dp,
                modifier = Modifier.testTag("streak_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Whatshot,
                        contentDescription = stringResource(R.string.cd_flame_icon),
                        tint = FlameOrange,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.streak_label, streak),
                        style = MaterialTheme.typography.labelMedium,
                        color = FlameOrange,
                        maxLines = 1,
                    )
                }
            }

            // Moves / Par badge
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ParchmentChip.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, SubtleOutline),
                shadowElevation = 1.dp,
                modifier = Modifier.testTag("moves_par_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.moves_par_format, moves, parMoves),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (moves <= parMoves) InkDark else Color(0xFFB55B14),
                        maxLines = 1,
                    )
                }
            }

            // Pot Progress Pill (X / Total Pots)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ForestGreenSoft.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.28f)),
                shadowElevation = 1.dp,
                modifier = Modifier.testTag("pot_progress_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFlorist,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.pots_progress_format, bloomedPots, totalPots),
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestGreen,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
