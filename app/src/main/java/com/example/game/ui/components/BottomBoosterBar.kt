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
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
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
    isSolvingHint: Boolean,
    undosRemaining: Int,
    canUndo: Boolean,
    extraRopesRemaining: Int,
    onHintClick: () -> Unit,
    onUndoClick: () -> Unit,
    onAddRopeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Hint booster with golden glow
        BoosterButton(
            label = stringResource(R.string.booster_hint),
            icon = Icons.Rounded.Lightbulb,
            iconTint = GoldStarDeep,
            bgColor = BoosterHintBg,
            glowColor = GoldGlow.copy(alpha = 0.55f),
            borderColor = Color(0xFFE7C766),
            enabled = !isSolvingHint,
            badgeCount = null,
            isLoading = isSolvingHint,
            testTag = "booster_hint_button",
            onClick = onHintClick,
        )

        // Undo booster with remaining badge
        BoosterButton(
            label = stringResource(R.string.booster_undo),
            icon = Icons.AutoMirrored.Rounded.Undo,
            iconTint = MysteryBlue,
            bgColor = BoosterUndoBg,
            glowColor = Color.Transparent,
            borderColor = Color(0xFFB3D3EC),
            enabled = canUndo,
            badgeCount = undosRemaining,
            isLoading = false,
            testTag = "booster_undo_button",
            onClick = onUndoClick,
        )

        // Extra Rope booster with remaining badge
        BoosterButton(
            label = stringResource(R.string.booster_rope),
            icon = Icons.Rounded.AddLink,
            iconTint = ForestGreen,
            bgColor = BoosterRopeBg,
            glowColor = Color.Transparent,
            borderColor = Color(0xFFA9D2B5),
            enabled = extraRopesRemaining > 0,
            badgeCount = extraRopesRemaining,
            isLoading = false,
            testTag = "booster_rope_button",
            onClick = onAddRopeClick,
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
    badgeCount: Int?,
    isLoading: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val contentAlpha by animateFloatAsState(if (enabled) 1f else 0.45f, label = "booster_alpha")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.alpha(contentAlpha),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, if (enabled) borderColor else SubtleOutline),
                modifier = Modifier
                    .size(64.dp)
                    .shadow(
                        elevation = if (enabled) 6.dp else 1.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = Color(0x35223026),
                        spotColor = Color(0x40223026),
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(enabled = enabled, onClick = onClick)
                    .testTag(testTag),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (glowColor != Color.Transparent && enabled) {
                        Modifier.background(
                            Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                            )
                        )
                    } else {
                        Modifier
                    },
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = iconTint,
                            strokeWidth = 3.dp,
                        )
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = iconTint,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }

            if (badgeCount != null) {
                Box(
                    modifier = Modifier
                        .offset(x = 6.dp, y = (-5).dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (badgeCount > 0) BoosterBadgeDark else Color(0xFF9EA8A0))
                        .padding(1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = InkDark,
            maxLines = 1,
        )
    }
}
