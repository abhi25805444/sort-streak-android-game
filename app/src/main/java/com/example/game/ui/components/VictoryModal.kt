package com.example.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.CHEST_INTERVAL_LEVELS
import com.example.game.model.FlowerColor
import com.example.game.ui.canvas.drawMiniShelfPot
import com.example.game.ui.canvas.drawSparkleBurst
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenSoft
import com.example.ui.theme.GoldFrameLight
import com.example.ui.theme.GoldFrameMid
import com.example.ui.theme.GoldStar
import com.example.ui.theme.GoldStarDeep
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ParchmentChip
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmIvoryCard
import com.example.ui.theme.WoodDark
import com.example.ui.theme.WoodMid
import com.example.ui.theme.WoodTop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val xFrac: Float,
    val speed: Float,
    val phase: Float,
    val size: Float,
    val color: Color,
    val swayAmp: Float,
)

@Composable
fun VictoryModal(
    bloomedPots: List<FlowerColor>,
    elapsedSeconds: Int,
    steps: Int,
    streak: Int,
    earnedCoins: Int,
    chestProgress: Int,
    chestUnlocked: Boolean,
    onNextLevel: () -> Unit,
    onHomeClick: () -> Unit,
    onShareResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardScale = remember { Animatable(0.76f) }
    val cartRollProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        cardScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMediumLow),
        )
    }
    LaunchedEffect(Unit) {
        cartRollProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
        )
    }

    val infinite = rememberInfiniteTransition(label = "victory_celebration")
    val confettiTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "confetti_t",
    )
    val fireworkPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "firework_p",
    )

    val confetti = remember {
        val rng = Random(42)
        val palette = FlowerColor.entries.map { it.midColor } + GoldStar
        List(36) {
            ConfettiPiece(
                xFrac = rng.nextFloat(),
                speed = 0.65f + rng.nextFloat() * 0.85f,
                phase = rng.nextFloat(),
                size = 7f + rng.nextFloat() * 8f,
                color = palette[rng.nextInt(palette.size)],
                swayAmp = 14f + rng.nextFloat() * 20f,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x881A2E20)),
        contentAlignment = Alignment.Center,
    ) {
        // Full-screen celebratory Canvas confetti & fireworks
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Fireworks in top corners
            drawSparkleBurst(
                center = Offset(size.width * 0.22f, size.height * 0.16f),
                progress = fireworkPulse,
                color = Color(0xFFFF9FC2),
                maxRadius = size.width * 0.22f,
                count = 12,
            )
            val shifted = (fireworkPulse + 0.5f) % 1f
            drawSparkleBurst(
                center = Offset(size.width * 0.78f, size.height * 0.14f),
                progress = shifted,
                color = Color(0xFF7CE89E),
                maxRadius = size.width * 0.22f,
                count = 12,
            )

            // Falling tumbling confetti ribbons
            confetti.forEach { piece ->
                val yFrac = (confettiTime * piece.speed + piece.phase) % 1f
                val cx = size.width * piece.xFrac + sin((yFrac * 6.0 + piece.phase * 10.0)).toFloat() * piece.swayAmp
                val cy = -20f + yFrac * (size.height + 40f)
                withTransform({
                    translate(cx, cy)
                    rotate(degrees = (yFrac * 360f + piece.phase * 180f))
                }) {
                    drawRoundRect(
                        color = piece.color.copy(alpha = 0.88f),
                        topLeft = Offset(-piece.size * 0.6f, -piece.size * 0.35f),
                        size = Size(piece.size * 1.2f, piece.size * 0.7f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            }
        }

        // Victory Card with Rolling 3-Tier Wooden Flower Cart
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = WarmIvoryCard,
            border = BorderStroke(2.5.dp, GoldFrameMid.copy(alpha = 0.7f)),
            shadowElevation = 20.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .scale(cardScale.value)
                .testTag("victory_modal"),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Celebratory "IMPRESSIVE!" headline + coin gain badge
                Text(
                    text = stringResource(R.string.victory_impressive),
                    style = MaterialTheme.typography.displaySmall,
                    color = ForestGreen,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFF5D1),
                    border = BorderStroke(1.dp, GoldFrameMid.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = GoldStar, modifier = Modifier.size(16.dp))
                        Text(
                            text = "+$earnedCoins",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = GoldStarDeep,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Animated 3-Tier Wooden Garden Flower Cart rolling onto sunny grass!
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(162.dp)
                        .testTag("victory_flower_cart"),
                ) {
                    val w = size.width
                    val h = size.height
                    val groundY = h - 22f

                    // Lush rolling grassy ground hill
                    drawOval(
                        brush = Brush.verticalGradient(listOf(Color(0xFF81C773), Color(0xFF4F9648)), groundY - 12f, h + 16f),
                        topLeft = Offset(-w * 0.1f, groundY - 8f),
                        size = Size(w * 1.2f, 44f),
                    )

                    val rollT = cartRollProgress.value
                    val cartWidth = minOf(w * 0.64f, 220f)
                    val targetCartCenterX = w * 0.5f
                    val startCartCenterX = -cartWidth * 0.65f
                    val cartCenterX = startCartCenterX + (targetCartCenterX - startCartCenterX) * rollT
                    val wheelRotation = rollT * 420f

                    val cartLeft = cartCenterX - cartWidth / 2f
                    val wheelR = 22f
                    val wheelY = groundY - wheelR * 0.78f
                    val chassisY = wheelY - wheelR * 0.35f

                    // Cart push handle curved off the left side
                    drawLine(
                        color = WoodDark,
                        start = Offset(cartLeft - 24f, chassisY - 38f),
                        end = Offset(cartLeft + 8f, chassisY - 4f),
                        strokeWidth = 7f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = WoodTop, radius = 6f, center = Offset(cartLeft - 24f, chassisY - 38f))

                    // Vertical side wooden frame beams holding the 3 tiers
                    val tierYs = listOf(chassisY - 86f, chassisY - 44f, chassisY - 4f)
                    listOf(cartLeft + 18f, cartLeft + cartWidth - 18f).forEach { postX ->
                        drawLine(
                            color = WoodDark,
                            start = Offset(postX, tierYs.first() - 6f),
                            end = Offset(postX, chassisY + 4f),
                            strokeWidth = 7f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Canopy roof over cart top
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF4CA86B), Color(0xFF287344))),
                        topLeft = Offset(cartLeft - 6f, tierYs.first() - 26f),
                        size = Size(cartWidth + 12f, 14f),
                        cornerRadius = CornerRadius(7f, 7f),
                    )

                    // Distribute bloomed pots across the 3 wooden tiers!
                    val tierBuckets = List(3) { mutableListOf<FlowerColor>() }
                    bloomedPots.forEachIndexed { idx, color ->
                        tierBuckets[idx % 3].add(color)
                    }

                    tierYs.forEachIndexed { tierIdx, shelfY ->
                        // Wooden tier shelf plank
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(WoodTop, WoodMid, WoodDark), shelfY - 4f, shelfY + 6f),
                            topLeft = Offset(cartLeft + 6f, shelfY - 2f),
                            size = Size(cartWidth - 12f, 9f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                        val potsHere = tierBuckets[tierIdx]
                        if (potsHere.isNotEmpty()) {
                            val slotW = (cartWidth - 36f) / potsHere.size.coerceAtLeast(1)
                            val potW = minOf(slotW * 0.72f, 34f)
                            val potH = potW * 0.74f
                            potsHere.forEachIndexed { pIdx, c ->
                                val px = cartLeft + 18f + slotW * (pIdx + 0.5f)
                                drawMiniShelfPot(px, shelfY - 1f, potW, potH, c)
                            }
                        }
                    }

                    // Spinning spoked wooden wheels (left & right)
                    listOf(cartLeft + cartWidth * 0.24f, cartLeft + cartWidth * 0.76f).forEach { wx ->
                        drawCircle(color = WoodDark, radius = wheelR, center = Offset(wx, wheelY))
                        drawCircle(color = Color(0xFFE3C899), radius = wheelR - 4.5f, center = Offset(wx, wheelY))
                        for (s in 0 until 6) {
                            val rad = (s * 60f + wheelRotation) * PI / 180.0
                            drawLine(
                                color = WoodDark,
                                start = Offset(wx, wheelY),
                                end = Offset(
                                    wx + ((wheelR - 4f) * cos(rad)).toFloat(),
                                    wheelY + ((wheelR - 4f) * sin(rad)).toFloat(),
                                ),
                                strokeWidth = 3f,
                            )
                        }
                        drawCircle(color = GoldFrameMid, radius = 5.5f, center = Offset(wx, wheelY))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3 Stat Cards: Time, Steps, Win Streak
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VictoryStatCard(
                        label = stringResource(R.string.victory_stat_time),
                        value = formatTimer(elapsedSeconds),
                        icon = Icons.Rounded.Timer,
                        tint = ForestGreen,
                        modifier = Modifier.weight(1f),
                    )
                    VictoryStatCard(
                        label = stringResource(R.string.victory_stat_steps),
                        value = steps.toString(),
                        icon = Icons.Rounded.TouchApp,
                        tint = Color(0xFF298BD6),
                        modifier = Modifier.weight(1f),
                    )
                    VictoryStatCard(
                        label = stringResource(R.string.victory_stat_streak),
                        value = streak.toString(),
                        icon = Icons.Rounded.Whatshot,
                        tint = FlameOrange,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 10-Level Gift Chest Progress Bar
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (chestUnlocked) Color(0xFFFFF5D1) else ParchmentChip,
                    border = BorderStroke(1.dp, if (chestUnlocked) GoldFrameMid else SubtleOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = stringResource(R.string.cd_gift_chest),
                            tint = if (chestUnlocked) GoldStarDeep else FlameOrange,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.victory_chest_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkDark,
                                )
                                Text(
                                    text = if (chestUnlocked) {
                                        stringResource(R.string.victory_chest_reward, 150)
                                    } else {
                                        stringResource(R.string.victory_chest_progress, chestProgress)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (chestUnlocked) GoldStarDeep else ForestGreen,
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { (chestProgress.toFloat() / CHEST_INTERVAL_LEVELS).coerceIn(0f, 1f) },
                                color = if (chestUnlocked) GoldStar else ForestGreen,
                                trackColor = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Actions: Home icon, Next CTA button, Share icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ForestGreenSoft,
                        border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.25f)),
                    ) {
                        IconButton(
                            onClick = onHomeClick,
                            modifier = Modifier.testTag("victory_home_button"),
                        ) {
                            Icon(Icons.Rounded.Home, stringResource(R.string.cd_home), tint = ForestGreen)
                        }
                    }

                    Button(
                        onClick = onNextLevel,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("victory_next_level_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.victory_next),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(20.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = WarmIvoryCard,
                        border = BorderStroke(1.dp, SubtleOutline),
                    ) {
                        IconButton(
                            onClick = onShareResult,
                            modifier = Modifier.testTag("victory_share_button"),
                        ) {
                            Icon(Icons.Rounded.Share, stringResource(R.string.victory_share), tint = ForestGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryStatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ParchmentChip.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, SubtleOutline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = InkDark,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
            )
        }
    }
}
