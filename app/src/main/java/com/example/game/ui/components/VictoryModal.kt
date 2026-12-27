package com.example.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ui.canvas.drawSparkleBurst
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenSoft
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldStar
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmIvoryCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VictoryModal(
    isDaily: Boolean,
    levelNumber: Int,
    starsEarned: Int,
    moves: Int,
    parMoves: Int,
    streak: Int,
    onNextLevel: () -> Unit,
    onShareResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardScale = remember { Animatable(0.76f) }
    val starScales = remember { listOf(Animatable(0f), Animatable(0f), Animatable(0f)) }
    val sparkleProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        for (i in 0..2) {
            delay(150L)
            launch {
                starScales[i].animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.48f,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
        }
        launch {
            sparkleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x6E1B2B20))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = WarmIvoryCard,
            border = BorderStroke(2.dp, ForestGreenSoft),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .scale(cardScale.value)
                .testTag("victory_modal"),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ForestGreenSoft,
                ) {
                    Text(
                        text = stringResource(
                            if (isDaily) R.string.daily_complete_title else R.string.victory_title
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3 sequential animated gold stars + sparkle bursts
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sp = sparkleProgress.value
                        if (sp > 0f && sp < 1f) {
                            drawSparkleBurst(
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                progress = sp,
                                color = GoldStar,
                                maxRadius = size.width * 0.42f,
                                count = 14,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (i in 0..2) {
                            val earned = i < starsEarned
                            val starSize = if (i == 1) 60.dp else 48.dp
                            Icon(
                                imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = stringResource(
                                    if (earned) R.string.cd_star_filled else R.string.cd_star_empty
                                ),
                                tint = if (earned) GoldStar else Color(0xFFD5CFC0),
                                modifier = Modifier
                                    .size(starSize)
                                    .scale(starScales[i].value.coerceAtLeast(0.01f))
                                    .background(
                                        color = if (earned && sparkleProgress.value < 0.7f) {
                                            GoldGlow.copy(alpha = 0.25f)
                                        } else {
                                            Color.Transparent
                                        },
                                        shape = RoundedCornerShape(30.dp),
                                    ),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.victory_headline),
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.victory_subtitle, moves, parMoves, streak),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onNextLevel,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("victory_next_level_button"),
                ) {
                    Text(
                        text = if (isDaily) {
                            stringResource(R.string.victory_play_again)
                        } else {
                            stringResource(R.string.victory_next_level, levelNumber + 1)
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onShareResult,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, SubtleOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("victory_share_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.victory_share),
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen,
                    )
                }
            }
        }
    }
}
