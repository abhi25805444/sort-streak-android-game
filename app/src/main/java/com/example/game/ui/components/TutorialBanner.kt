package com.example.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenSoft
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.InkDark
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmIvoryCard
import kotlinx.coroutines.launch

private val TutorialCrimson = Color(0xFFD63038)
private val TutorialAmberGold = Color(0xFFD99400)
private val TutorialRoyalBlue = Color(0xFF2860DB)
private val TutorialCounterBg = Color(0xFFEFE6D4)
private val TutorialCounterBorder = Color(0xFFD7C8AE)

/**
 * Immutable snapshot so exit animations never collapse text or counter tab.
 */
private data class BannerPayload(
    val key: String,
    val text: AnnotatedString,
    val completedPots: Int,
    val totalPots: Int,
)

/**
 * Zero-shift tutorial instruction banner mounted directly over the top progress shelf area.
 * Fixed height guarantees the wooden rack and hanging ribbons NEVER move by even 1px.
 */
@Composable
fun TutorialBanner(
    tutorialStep: Int?,
    isPaused: Boolean,
    isDraggingOrSelectedSource: Boolean,
    completedPots: Int,
    totalPots: Int,
    modifier: Modifier = Modifier,
) {
    val activePayload = if (tutorialStep != null && !isPaused) {
        val text = buildTutorialAnnotatedText(tutorialStep, isDraggingOrSelectedSource)
        BannerPayload(
            key = "$tutorialStep-$isDraggingOrSelectedSource-$completedPots",
            text = text,
            completedPots = completedPots,
            totalPots = totalPots,
        )
    } else null

    var displayed by remember { mutableStateOf<BannerPayload?>(null) }
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.92f) }
    val offsetY = remember { Animatable(-6f) }

    LaunchedEffect(activePayload?.key) {
        if (activePayload != null) {
            val wasHidden = displayed == null
            displayed = activePayload
            if (wasHidden) {
                alpha.snapTo(0f)
                scale.snapTo(0.90f)
                offsetY.snapTo(-4f)
                launch { alpha.animateTo(1f, tween(160, easing = FastOutSlowInEasing)) }
                launch { scale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)) }
                launch { offsetY.animateTo(0f, tween(180, easing = FastOutSlowInEasing)) }
            } else {
                // Quick crisp swap when mid-drag text toggles ("Hold..." -> "Drop...")
                alpha.snapTo(1f)
                scale.snapTo(0.96f)
                scale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
            }
        } else if (displayed != null) {
            launch { offsetY.animateTo(-8f, tween(180, easing = FastOutSlowInEasing)) }
            alpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
            displayed = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        val current = displayed ?: return@Box
        Box(
            modifier = Modifier
                .graphicsLayer {
                    this.alpha = alpha.value
                    this.scaleX = scale.value
                    this.scaleY = scale.value
                    this.translationY = offsetY.value * density
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            // Main crisp rounded white card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, Color(0xFFE4DAC6)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth(0.92f),
            ) {
                Text(
                    text = current.text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        letterSpacing = 0.1.sp,
                    ),
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }

            // Warm-beige progress counter tab peeking slightly above top center edge (0/4 -> 1/4)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = TutorialCounterBg,
                border = BorderStroke(1.dp, TutorialCounterBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.offset(y = 0.dp),
            ) {
                Text(
                    text = "${current.completedPots}/${current.totalPots}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    ),
                    color = Color(0xFF5D4C35),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                )
            }
        }
    }
}

private fun buildTutorialAnnotatedText(step: Int, isHoldingTarget: Boolean): AnnotatedString = buildAnnotatedString {
    when (step) {
        0 -> if (isHoldingTarget) {
            append("Drop on the empty rope!")
        } else {
            append("Hold the ")
            withStyle(SpanStyle(color = TutorialCrimson)) { append("red") }
            append(" flower.")
        }
        1 -> {
            append("Connect ")
            withStyle(SpanStyle(color = TutorialAmberGold)) { append("yellow") }
            append(" to ")
            withStyle(SpanStyle(color = TutorialAmberGold)) { append("yellow") }
            append("!")
        }
        2 -> {
            append("Fill the ")
            withStyle(SpanStyle(color = TutorialRoyalBlue)) { append("blue") }
            append(" pot!")
        }
        3 -> {
            append("Match ")
            withStyle(SpanStyle(color = TutorialCrimson)) { append("red") }
            append(" to the ")
            withStyle(SpanStyle(color = TutorialCrimson)) { append("red") }
            append(" pot!")
        }
        else -> {
            append("Now fill the rest!")
        }
    }
}

/**
 * Clean 3-item visual rules card opened from the compact `?` button in Top HUD.
 */
@Composable
fun RulesGuideDialog(
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WarmIvoryCard,
            border = BorderStroke(1.5.dp, SubtleOutline),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.guide_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ForestGreen,
                )

                GuideRuleRow(
                    icon = Icons.Rounded.Swipe,
                    iconBg = Color(0xFFFFEFE6),
                    iconTint = TutorialCrimson,
                    text = stringResource(R.string.guide_rule_1),
                )
                GuideRuleRow(
                    icon = Icons.Rounded.LocalFlorist,
                    iconBg = Color(0xFFFFF6DC),
                    iconTint = TutorialAmberGold,
                    text = stringResource(R.string.guide_rule_2),
                )
                GuideRuleRow(
                    icon = Icons.Rounded.Yard,
                    iconBg = ForestGreenSoft,
                    iconTint = ForestGreen,
                    text = stringResource(R.string.guide_rule_3),
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.guide_got_it),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideRuleRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    text: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconBg, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = InkDark,
            modifier = Modifier.weight(1f),
        )
    }
}
