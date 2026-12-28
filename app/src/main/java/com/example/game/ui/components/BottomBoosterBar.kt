package com.example.game.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BoosterBadgeDark
import com.example.ui.theme.BoosterHintBg
import com.example.ui.theme.BoosterRopeBg
import com.example.ui.theme.BoosterUndoBg
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldStarDeep
import com.example.ui.theme.InkDark
import com.example.ui.theme.MysteryBlue
import com.example.ui.theme.SubtleOutline

@Composable
fun BottomBoosterBar(
    undosRemaining: Int,
    canUndo: Boolean,
    extraBuffersRemaining: Int,
    areBoostersLockedLv2: Boolean = false,
    onHintClick: () -> Unit,
    onUndoClick: () -> Unit,
    onAddBufferClick: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoosterButton(
            label = stringResource(R.string.booster_undo),
            icon = Icons.AutoMirrored.Rounded.Undo,
            iconTint = MysteryBlue,
            bgColor = BoosterUndoBg,
            glowColor = Color.Transparent,
            borderColor = Color(0xFFB3D3EC),
            enabled = !areBoostersLockedLv2 && canUndo,
            lockedLv2 = areBoostersLockedLv2,
            badgeCount = if (areBoostersLockedLv2) null else undosRemaining,
            testTag = "booster_undo_button",
            onClick = onUndoClick,
        )

        BoosterButton(
            label = stringResource(R.string.booster_hint),
            icon = Icons.Rounded.Lightbulb,
            iconTint = GoldStarDeep,
            bgColor = BoosterHintBg,
            glowColor = GoldGlow.copy(alpha = 0.55f),
            borderColor = Color(0xFFE7C766),
            enabled = !areBoostersLockedLv2,
            lockedLv2 = areBoostersLockedLv2,
            badgeCount = null,
            testTag = "booster_hint_button",
            onClick = onHintClick,
        )

        BoosterButton(
            label = stringResource(R.string.booster_rope),
            icon = Icons.Rounded.AddCircleOutline,
            iconTint = ForestGreen,
            bgColor = BoosterRopeBg,
            glowColor = Color.Transparent,
            borderColor = Color(0xFFA9D2B5),
            enabled = !areBoostersLockedLv2 && extraBuffersRemaining > 0,
            lockedLv2 = areBoostersLockedLv2,
            badgeCount = if (areBoostersLockedLv2) null else extraBuffersRemaining,
            testTag = "booster_buffer_button",
            onClick = onAddBufferClick,
        )

        // Reset is ALWAYS unlocked even during Level 1 free-play handoff (Step 4)
        BoosterButton(
            label = stringResource(R.string.booster_reset),
            icon = Icons.Rounded.Refresh,
            iconTint = Color(0xFF8C5327),
            bgColor = Color(0xFFFFF1E3),
            glowColor = Color.Transparent,
            borderColor = Color(0xFFE2BE9C),
            enabled = true,
            lockedLv2 = false,
            badgeCount = null,
            testTag = "booster_reset_button",
            onClick = onResetClick,
        )
    }
}

@Composable
private fun BoosterButton(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    bgColor: Color,
    glowColor: Color,
    borderColor: Color,
    enabled: Boolean,
    lockedLv2: Boolean,
    badgeCount: Int?,
    testTag: String,
    onClick: () -> Unit,
) {
    val contentAlpha by animateFloatAsState(
        targetValue = when {
            lockedLv2 -> 0.72f
            enabled -> 1f
            else -> 0.45f
        },
        label = "booster_alpha",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.alpha(contentAlpha),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, if (enabled) borderColor else SubtleOutline),
                modifier = Modifier
                    .size(56.dp)
                    .shadow(if (enabled) 5.dp else 1.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = enabled, onClick = onClick)
                    .testTag(testTag),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (glowColor != Color.Transparent && enabled) {
                        Modifier.background(Brush.radialGradient(listOf(glowColor, Color.Transparent)))
                    } else Modifier,
                ) {
                    Icon(icon, label, tint = iconTint, modifier = Modifier.size(26.dp))

                    // Subtle frosted Lv.2 lock overlay on Level 1
                    if (lockedLv2) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color(0xB8F5F3EE)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.booster_locked_lv2),
                                    tint = Color(0xFF5D655F),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.booster_locked_lv2),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = Color(0xFF47504A),
                                )
                            }
                        }
                    }
                }
            }
            if (badgeCount != null) {
                Box(
                    modifier = Modifier
                        .offset(x = 5.dp, y = (-4).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (badgeCount > 0) BoosterBadgeDark else Color(0xFF9EA8A0)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(badgeCount.toString(), style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = InkDark, maxLines = 1)
    }
}
