package com.example.game.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BoosterHintBg
import com.example.ui.theme.BoosterRopeBg
import com.example.ui.theme.BoosterUndoBg
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldStarDeep
import com.example.ui.theme.MysteryBlue

// Solid 100%-opaque disabled & active colors (zero alpha bleed over background ferns)
private val DisabledTileBg = Color(0xFFEFECE4)
private val DisabledTileBorder = Color(0xFFD9D4C8)
private val DisabledIconTint = Color(0xFFA3A8AD)
private val DisabledBadgeBg = Color(0xFF8C9197)
private val EnabledBadgeBg = Color(0xFF2C3531)
private val DisabledLabelColor = Color(0xFF7E867E)
private val EnabledLabelColor = Color(0xFF2D3A30)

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
    onBufferButtonBoundsChanged: (Rect) -> Unit = {},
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
            onTileBoundsChanged = onBufferButtonBoundsChanged,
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
    onTileBoundsChanged: ((Rect) -> Unit)? = null,
) {
    val transitionSpec = tween<Color>(durationMillis = 200)
    val animatedBg by animateColorAsState(
        targetValue = if (enabled) bgColor else DisabledTileBg,
        animationSpec = transitionSpec,
        label = "booster_bg",
    )
    val animatedBorder by animateColorAsState(
        targetValue = if (enabled) borderColor else DisabledTileBorder,
        animationSpec = transitionSpec,
        label = "booster_border",
    )
    val animatedIconTint by animateColorAsState(
        targetValue = if (enabled) iconTint else DisabledIconTint,
        animationSpec = transitionSpec,
        label = "booster_icon_tint",
    )
    val animatedBadgeBg by animateColorAsState(
        targetValue = if (enabled && (badgeCount ?: 0) > 0) EnabledBadgeBg else DisabledBadgeBg,
        animationSpec = transitionSpec,
        label = "booster_badge_bg",
    )
    val animatedLabelColor by animateColorAsState(
        targetValue = if (enabled) EnabledLabelColor else DisabledLabelColor,
        animationSpec = transitionSpec,
        label = "booster_label_color",
    )

    // ZERO whole-container Modifier.alpha(...) — every tile, badge, and label stays 100% opaque!
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = animatedBg,
                border = BorderStroke(1.5.dp, animatedBorder),
                modifier = Modifier
                    .size(56.dp)
                    .shadow(
                        elevation = if (enabled) 5.dp else 2.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = Color(0x2E2A261E),
                        spotColor = Color(0x2E2A261E),
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                        if (onTileBoundsChanged != null) {
                            Modifier.onGloballyPositioned { coords -> onTileBoundsChanged(coords.boundsInRoot()) }
                        } else Modifier
                    )
                    .clickable(enabled = enabled, onClick = onClick)
                    .testTag(testTag),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (glowColor != Color.Transparent && enabled) {
                        Modifier.background(Brush.radialGradient(listOf(glowColor, Color.Transparent)))
                    } else {
                        Modifier
                    },
                ) {
                    // Subtle soft inner top highlight preserving tactile tile depth in both states
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(16.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(if (enabled) 0x5CFFFFFF else 0x48FFFFFF), Color.Transparent),
                                ),
                            ),
                    )

                    Icon(icon, label, tint = animatedIconTint, modifier = Modifier.size(26.dp))

                    // Solid frosted Lv.2 lock overlay on Level 1 (fully opaque so ferns never bleed through)
                    if (lockedLv2) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color(0xF0EFECE4)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.booster_locked_lv2),
                                    tint = Color(0xFF6B7176),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.booster_locked_lv2),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = Color(0xFF4E555A),
                                )
                            }
                        }
                    }
                }
            }

            // 100%-opaque solid count badge with crisp rim so button corner never shows through
            if (badgeCount != null) {
                Box(
                    modifier = Modifier
                        .offset(x = 5.dp, y = (-4).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(animatedBadgeBg)
                        .border(1.2.dp, Color(0xFFFFFDF7), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = animatedLabelColor,
            maxLines = 1,
        )
    }
}
