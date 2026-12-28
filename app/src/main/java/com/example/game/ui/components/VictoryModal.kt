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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.FlowerColor
import com.example.game.model.MOSAIC_TILE_COUNT
import com.example.game.ui.canvas.drawMiniShelfPot
import com.example.game.ui.canvas.drawSparkleBurst
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenSoft
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldFrameDark
import com.example.ui.theme.GoldFrameLight
import com.example.ui.theme.GoldFrameMid
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldStar
import com.example.ui.theme.GoldStarDeep
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmIvoryCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class FallingPetal(
    val xFrac: Float,
    val speed: Float,
    val phase: Float,
    val size: Float,
    val color: Color,
    val isStar: Boolean,
    val swayAmp: Float,
)

@Composable
fun VictoryModal(
    headline: String,
    starsEarned: Int,
    bloomedPots: List<FlowerColor>,
    elapsedSeconds: Int,
    steps: Int,
    streak: Int,
    earnedCoins: Int,
    prevMosaicTiles: Int,
    newMosaicTiles: Int,
    onNextLevel: () -> Unit,
    onHomeClick: () -> Unit,
    onReplayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardScale = remember { Animatable(0.78f) }
    val starScales = remember { listOf(Animatable(0f), Animatable(0f), Animatable(0f)) }
    val starSparkles = remember { listOf(Animatable(0f), Animatable(0f), Animatable(0f)) }
    val potPopProgress = remember(bloomedPots.size) { List(bloomedPots.size) { Animatable(0f) } }
    val countProgress = remember { Animatable(0f) }
    val mosaicBarProgress = remember { Animatable(prevMosaicTiles.toFloat() / MOSAIC_TILE_COUNT) }

    LaunchedEffect(Unit) {
        launch {
            cardScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
        }
        // Staggered 3 golden floral stars (150ms stagger)
        launch {
            for (i in 0..2) {
                delay(150L)
                launch {
                    starScales[i].animateTo(1f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
                }
                if (i < starsEarned) {
                    launch { starSparkles[i].animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
                }
            }
        }
        // Staggered flower pots popping onto the oak display cart (100ms stagger)
        launch {
            delay(240L)
            potPopProgress.forEachIndexed { idx, anim ->
                delay(100L)
                launch {
                    anim.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium))
                }
            }
        }
        // Counting up stats smoothly from 0
        launch {
            delay(280L)
            countProgress.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        }
        // Mosaic progress bar smoothly fills from old -> new tile count
        launch {
            delay(480L)
            mosaicBarProgress.animateTo(
                targetValue = (newMosaicTiles.toFloat() / MOSAIC_TILE_COUNT).coerceIn(0f, 1f),
                animationSpec = tween(720, easing = FastOutSlowInEasing),
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "victory_fx")
    val particleT by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "particle_t",
    )
    val shimmerSweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "coin_shimmer",
    )
    val ctaBreath by infinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cta_breath",
    )

    val particles = remember {
        val rng = Random(108)
        val palette = listOf(
            Color(0xFFFFC2DC), Color(0xFFFFE57A), Color(0xFF9EE4FF), Color(0xFFD6B5FF), Color(0xFF95EBB3),
        )
        List(32) { i ->
            FallingPetal(
                xFrac = rng.nextFloat(),
                speed = 0.55f + rng.nextFloat() * 0.70f,
                phase = rng.nextFloat(),
                size = 7f + rng.nextFloat() * 7f,
                color = if (i % 4 == 0) GoldStar else palette[rng.nextInt(palette.size)],
                isStar = i % 4 == 0,
                swayAmp = 14f + rng.nextFloat() * 20f,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x73052212)),
        contentAlignment = Alignment.Center,
    ) {
        // Radiant sunlit golden glow + drifting pastel petals & star confetti behind modal
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x55FFE88F), Color(0x22FFE88F), Color.Transparent),
                    center,
                    minOf(size.width, size.height) * 0.62f,
                ),
                radius = minOf(size.width, size.height) * 0.62f,
                center = center,
            )

            particles.forEach { p ->
                val yf = (particleT * p.speed + p.phase) % 1f
                val px = size.width * p.xFrac + sin(yf * 6.0 + p.phase * 11.0).toFloat() * p.swayAmp
                val py = -20f + yf * (size.height + 40f)
                withTransform({
                    translate(px, py)
                    rotate(yf * 320f + p.phase * 180f, Offset.Zero)
                }) {
                    if (p.isStar) {
                        val r = p.size * 0.65f
                        drawCircle(GoldGlow.copy(alpha = 0.90f), r, Offset.Zero)
                    } else {
                        drawOval(
                            color = p.color.copy(alpha = 0.85f),
                            topLeft = Offset(-p.size * 0.65f, -p.size * 0.36f),
                            size = Size(p.size * 1.3f, p.size * 0.72f),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .padding(horizontal = 18.dp)
                .widthIn(max = 382.dp)
                .fillMaxWidth()
                .scale(cardScale.value),
            contentAlignment = Alignment.TopCenter,
        ) {
            // Main botanical modal card body
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = WarmIvoryCard,
                border = BorderStroke(2.2.dp, GoldFrameMid.copy(alpha = 0.72f)),
                shadowElevation = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 56.dp)
                    .testTag("victory_modal"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 46.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Lush Full-Width Illustrated Garden Hero Showcase (176.dp, warm light-oak inner border)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(3.dp, Color(0xFFC89B62)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .testTag("victory_flower_cart"),
                        ) {
                            drawLushGardenCartHero(
                                bloomedPots = bloomedPots,
                                popProgress = { idx -> potPopProgress.getOrNull(idx)?.value ?: 1f },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3-column Frosted-Cream Stat Cards with smooth count-up numbers
                    val cp = countProgress.value
                    val shownSecs = (elapsedSeconds * cp).roundToInt()
                    val shownSteps = (steps * cp).roundToInt()
                    val shownStreak = (streak * cp).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FrostedStatTile(
                            label = stringResource(R.string.victory_stat_time),
                            value = formatTimer(shownSecs),
                            icon = Icons.Rounded.Timer,
                            tint = ForestGreen,
                            modifier = Modifier.weight(1f),
                        )
                        FrostedStatTile(
                            label = stringResource(R.string.victory_stat_steps),
                            value = shownSteps.toString(),
                            icon = Icons.Rounded.TouchApp,
                            tint = Color(0xFF298BD6),
                            modifier = Modifier.weight(1f),
                        )
                        FrostedStatTile(
                            label = stringResource(R.string.victory_stat_streak),
                            value = shownStreak.toString(),
                            icon = Icons.Rounded.Whatshot,
                            tint = FlameOrange,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Coin Reward Badge with shine sweep + Animated Mosaic Tile Progress Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFFFF5D1),
                            border = BorderStroke(1.2.dp, GoldFrameMid),
                        ) {
                            Box {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val sx = -size.width * 0.5f + shimmerSweep * size.width * 2f
                                    drawLine(Color(0x66FFFFFF), Offset(sx, size.height), Offset(sx + 18f, 0f), 14f)
                                }
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    GoldFlowerCoinIcon(size = 20.dp)
                                    Text(
                                        text = "+$earnedCoins",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = GoldStarDeep,
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF3F6EE),
                            border = BorderStroke(1.dp, SubtleOutline),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Scene 1 Mosaic", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = InkDark)
                                    Text(
                                        "$newMosaicTiles / $MOSAIC_TILE_COUNT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ForestGreen,
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                // Taller 14.dp recessed track with glossy emerald-to-lime animated fill
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFFDFE6D8)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(mosaicBarProgress.value.coerceIn(0f, 1f))
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF1F7A46), Color(0xFF34B368), Color(0xFF83D95E)),
                                                )
                                            ),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color(0x55FFFFFF)),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tactile Action Footer: Glossy 3D Emerald Pill CTA + subtle Home & Replay
                    GlossyEmeraldButton(
                        label = "Next Level",
                        scaleBreath = ctaBreath,
                        onClick = onNextLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("victory_next_level_button"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFF1F4EE),
                            border = BorderStroke(1.dp, SubtleOutline),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable(onClick = onHomeClick)
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("victory_home_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Home, stringResource(R.string.cd_home), tint = ForestGreen, modifier = Modifier.size(18.dp))
                                Text("Home", style = MaterialTheme.typography.labelLarge, color = InkDark)
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFF1F4EE),
                            border = BorderStroke(1.dp, SubtleOutline),
                        ) {
                            IconButton(
                                onClick = onReplayClick,
                                modifier = Modifier.testTag("victory_replay_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, "Replay", tint = ForestGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Overlapping Hero Stars + Curved Golden-Botanical Ribbon Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // 3 Glossy Golden Floral Stars popping in sequentially with sparkle rings
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.height(52.dp).fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        for (i in 0..2) {
                            val earned = i < starsEarned
                            val starSize = if (i == 1) 50.dp else 40.dp
                            val liftY = if (i == 1) (-6).dp else 0.dp
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.offset(y = liftY)) {
                                if (earned && starSparkles[i].value in 0.05f..0.95f) {
                                    Canvas(modifier = Modifier.size(56.dp)) {
                                        drawSparkleBurst(center, starSparkles[i].value, GoldStar, 30f, 6)
                                    }
                                }
                                Icon(
                                    imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = null,
                                    tint = if (earned) GoldStar else Color(0xFFC9C4B4),
                                    modifier = Modifier
                                        .size(starSize)
                                        .scale(starScales[i].value.coerceAtLeast(0.01f)),
                                )
                            }
                        }
                    }
                }

                // Curved Golden-Botanical Ribbon Banner overlapping card top edge
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(48.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCurvedRibbonBanner(size.width, size.height)
                    }
                    Box(contentAlignment = Alignment.Center) {
                        // Subtle cream bevel halo behind dark-chestnut text for crisp legibility
                        Text(
                            text = headline.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                letterSpacing = 2.sp,
                            ),
                            color = Color(0xAAFFF8DC),
                            modifier = Modifier.offset(y = 1.dp),
                        )
                        Text(
                            text = headline.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                letterSpacing = 2.sp,
                            ),
                            color = Color(0xFF4F2E05),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-width illustrated sunlit garden & conservatory hero scene featuring the wooden
 * flower display cart, striped pastel awning, spoked wheels, daisies, and exact bloomed pots.
 */
private fun DrawScope.drawLushGardenCartHero(
    bloomedPots: List<FlowerColor>,
    popProgress: (Int) -> Float,
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.64f

    // 1. Warm pastel sunlit sky
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFCDEEFF), Color(0xFFEFF8E7), Color(0xFFFFF6D6)),
            startY = 0f,
            endY = horizonY,
        ),
        size = Size(w, horizonY + 12f),
    )

    // 2. Arched conservatory glass panes in background
    val archCount = 3
    val archW = w * 0.28f
    val archStartX = (w - archW * archCount) / 2f
    for (i in 0 until archCount) {
        val ax = archStartX + i * archW
        drawRoundRect(
            color = Color(0x55FFFFFF),
            topLeft = Offset(ax + 6f, h * 0.08f),
            size = Size(archW - 12f, horizonY - h * 0.04f),
            cornerRadius = CornerRadius(archW * 0.45f, archW * 0.45f),
        )
        drawRoundRect(
            color = Color(0x55A8C7AF),
            topLeft = Offset(ax + 6f, h * 0.08f),
            size = Size(archW - 12f, horizonY - h * 0.04f),
            cornerRadius = CornerRadius(archW * 0.45f, archW * 0.45f),
            style = Stroke(width = 2.5f),
        )
    }

    // Soft diagonal sunlit beams
    val beam = Path().apply {
        moveTo(w * 0.14f, 0f)
        lineTo(w * 0.34f, 0f)
        lineTo(w * 0.62f, h)
        lineTo(w * 0.36f, h)
        close()
    }
    drawPath(beam, Color(0x28FFF8C8))
    val beam2 = Path().apply {
        moveTo(w * 0.56f, 0f)
        lineTo(w * 0.72f, 0f)
        lineTo(w * 0.96f, h)
        lineTo(w * 0.74f, h)
        close()
    }
    drawPath(beam2, Color(0x1EFFF8C8))

    // 3. Cozy wooden picket fence along horizon
    val picketCount = 14
    val picketStep = w / picketCount
    drawRect(Color(0xFFDFD2BE), Offset(0f, horizonY - 20f), Size(w, 6f))
    drawRect(Color(0xFFDFD2BE), Offset(0f, horizonY - 6f), Size(w, 6f))
    for (i in 0..picketCount) {
        val px = i * picketStep - 4f
        val picket = Path().apply {
            moveTo(px, horizonY + 8f)
            lineTo(px, horizonY - 28f)
            lineTo(px + 5.5f, horizonY - 36f)
            lineTo(px + 11f, horizonY - 28f)
            lineTo(px + 11f, horizonY + 8f)
            close()
        }
        drawPath(picket, Color(0xFFF3ECE0))
        drawPath(picket, Color(0x448C785C), style = Stroke(width = 1.2f))
    }

    // 4. Rolling emerald lawn mound
    drawOval(
        brush = Brush.verticalGradient(listOf(Color(0xFF8BD477), Color(0xFF539F4D)), horizonY - 10f, h + 30f),
        topLeft = Offset(-w * 0.10f, horizonY - 4f),
        size = Size(w * 1.20f, h * 0.58f),
    )
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF69B55C), Color(0xFF42823E)), horizonY + 12f, h),
        topLeft = Offset(0f, horizonY + 18f),
        size = Size(w, h - horizonY),
    )

    // 5. Chunky Wooden Garden Flower Cart + Striped Pastel Canopy Awning
    val groundY = h - 22f
    val cartW = minOf(w * 0.68f, 240f)
    val cartLeft = (w - cartW) / 2f
    val wheelR = 23f
    val wheelY = groundY - wheelR * 0.66f
    val chassisY = wheelY - wheelR * 0.18f

    val oakLight = Color(0xFFEBC999)
    val oakMid = Color(0xFFC8965E)
    val oakDark = Color(0xFF8A5A2D)

    // Ground contact shadow beneath cart
    drawOval(Color(0x36224F20), Offset(cartLeft - 10f, groundY - 5f), Size(cartW + 20f, 16f))

    // Curved oak handle
    val handle = Path().apply {
        moveTo(cartLeft + 10f, chassisY - 2f)
        cubicTo(cartLeft - 18f, chassisY - 6f, cartLeft - 24f, chassisY - 36f, cartLeft - 30f, chassisY - 44f)
    }
    drawPath(handle, oakDark, style = Stroke(width = 7f, cap = StrokeCap.Round))
    drawCircle(oakLight, 6f, Offset(cartLeft - 30f, chassisY - 44f))
    drawCircle(oakDark, 6f, Offset(cartLeft - 30f, chassisY - 44f), style = Stroke(width = 2f))

    val tierYs = listOf(chassisY - 82f, chassisY - 40f)
    val awningBottomY = tierYs.first() - 34f
    val awningTopY = awningBottomY - 26f

    // Cart back vertical wooden posts
    listOf(cartLeft + 16f, cartLeft + cartW - 16f).forEach { px ->
        drawRoundRect(oakDark, Offset(px - 4.5f, awningBottomY - 4f), Size(9f, chassisY - awningBottomY + 10f), CornerRadius(4f, 4f))
    }

    // Main wooden cart bed
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(oakLight, oakMid, oakDark), chassisY - 8f, chassisY + 12f),
        topLeft = Offset(cartLeft - 4f, chassisY - 6f),
        size = Size(cartW + 8f, 18f),
        cornerRadius = CornerRadius(7f, 7f),
    )
    drawRoundRect(oakDark, Offset(cartLeft - 4f, chassisY - 6f), Size(cartW + 8f, 18f), CornerRadius(7f, 7f), style = Stroke(width = 2f))

    // Shelves + EXACT bloomed pots rendered LARGE & overflowing with bouquets!
    val buckets = List(2) { mutableListOf<Pair<Int, FlowerColor>>() }
    bloomedPots.forEachIndexed { idx, c -> buckets[idx % 2].add(idx to c) }

    tierYs.forEachIndexed { tierIdx, shelfY ->
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(oakLight, oakMid, oakDark), shelfY - 4f, shelfY + 8f),
            topLeft = Offset(cartLeft + 6f, shelfY - 2f),
            size = Size(cartW - 12f, 10f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        val potsHere = buckets[tierIdx]
        if (potsHere.isNotEmpty()) {
            val slotW = (cartW - 28f) / potsHere.size
            val basePotW = minOf(slotW * 0.78f, 46f)
            potsHere.forEachIndexed { localIdx, (globalIdx, color) ->
                val sc = popProgress(globalIdx)
                if (sc > 0.02f) {
                    val px = cartLeft + 14f + slotW * (localIdx + 0.5f)
                    val pw = basePotW * sc
                    val ph = pw * 0.76f
                    drawMiniShelfPot(px, shelfY - 1f, pw, ph, color)
                    if (sc in 0.2f..0.95f) {
                        drawSparkleBurst(Offset(px, shelfY - ph), sc, color.lightColor, pw * 1.0f, 6)
                    }
                }
            }
        }
    }

    // Striped pastel canopy / awning on top
    val awningLeft = cartLeft - 14f
    val awningW = cartW + 28f
    val stripeCount = 8
    val stripeW = awningW / stripeCount
    for (s in 0 until stripeCount) {
        val sx = awningLeft + s * stripeW
        val isPastelStripe = s % 2 == 0
        val stripeColor = if (isPastelStripe) Color(0xFF4BB574) else Color(0xFFFFF8E8)
        val scallopR = stripeW / 2f
        val roof = Path().apply {
            moveTo(sx + stripeW * 0.08f, awningTopY)
            lineTo(sx + stripeW * 0.92f, awningTopY)
            lineTo(sx + stripeW, awningBottomY)
            lineTo(sx, awningBottomY)
            close()
        }
        drawPath(roof, stripeColor)
        drawCircle(stripeColor, scallopR, Offset(sx + scallopR, awningBottomY))
        drawCircle(Color(0x30235E3A), scallopR, Offset(sx + scallopR, awningBottomY), style = Stroke(width = 1.4f))
    }
    drawLine(Color(0x36FFFFFF), Offset(awningLeft + 10f, awningTopY + 5f), Offset(awningLeft + awningW - 10f, awningTopY + 5f), 3f, StrokeCap.Round)

    // Large spoked wooden wheels resting on grass
    listOf(cartLeft + cartW * 0.22f, cartLeft + cartW * 0.78f).forEach { wx ->
        drawCircle(Color(0xFF5D3A1A), wheelR, Offset(wx, wheelY))
        drawCircle(oakMid, wheelR - 3f, Offset(wx, wheelY))
        drawCircle(Color(0xFF83C972), wheelR - 8f, Offset(wx, wheelY))
        for (s in 0 until 8) {
            val rad = s * 45.0 * PI / 180.0
            drawLine(
                oakDark,
                Offset(wx, wheelY),
                Offset(wx + ((wheelR - 4f) * cos(rad)).toFloat(), wheelY + ((wheelR - 4f) * sin(rad)).toFloat()),
                3.2f,
                StrokeCap.Round,
            )
        }
        drawCircle(GoldFrameMid, 6f, Offset(wx, wheelY))
        drawCircle(GoldFrameLight, 3f, Offset(wx - 1f, wheelY - 1f))
    }

    // Tiny white daisies dotting the lawn foreground
    listOf(0.10f to 0.88f, 0.20f to 0.92f, 0.84f to 0.90f, 0.92f to 0.86f, 0.50f to 0.93f).forEach { (fx, fy) ->
        val dc = Offset(w * fx, h * fy)
        for (p in 0 until 5) {
            val a = p * 72.0 * PI / 180.0
            drawCircle(Color.White, 3.6f, Offset(dc.x + (4.2f * cos(a)).toFloat(), dc.y + (4.2f * sin(a)).toFloat()))
        }
        drawCircle(Color(0xFFFFD54F), 2.8f, dc)
    }

    // Corner botanical framing leaves
    drawPath(
        Path().apply {
            moveTo(-4f, h * 0.16f)
            cubicTo(24f, h * 0.04f, 44f, h * 0.18f, 12f, h * 0.34f)
            close()
        },
        Color(0xFF3E945B),
    )
    drawPath(
        Path().apply {
            moveTo(w + 4f, h * 0.14f)
            cubicTo(w - 28f, h * 0.02f, w - 44f, h * 0.20f, w - 10f, h * 0.34f)
            close()
        },
        Color(0xFF32824F),
    )
}

private fun DrawScope.drawCurvedRibbonBanner(w: Float, h: Float) {
    // Soft emerald leaf flourishes peeking from both ends
    val leftLeaf = Path().apply {
        moveTo(w * 0.09f, h * 0.56f)
        cubicTo(w * 0.02f, h * 0.14f, w * 0.09f, h * 0.06f, w * 0.16f, h * 0.42f)
        close()
    }
    val rightLeaf = Path().apply {
        moveTo(w * 0.91f, h * 0.56f)
        cubicTo(w * 0.98f, h * 0.14f, w * 0.91f, h * 0.06f, w * 0.84f, h * 0.42f)
        close()
    }
    drawPath(leftLeaf, Color(0xFF3E945B))
    drawPath(rightLeaf, Color(0xFF3E945B))

    // Golden ribbon main curved body
    val body = Path().apply {
        moveTo(w * 0.05f, h * 0.24f)
        quadraticTo(w * 0.5f, h * 0.02f, w * 0.95f, h * 0.24f)
        lineTo(w * 0.91f, h * 0.50f)
        lineTo(w * 0.95f, h * 0.82f)
        quadraticTo(w * 0.5f, h * 0.68f, w * 0.05f, h * 0.82f)
        lineTo(w * 0.09f, h * 0.50f)
        close()
    }
    drawPath(body, color = GoldFrameDark, style = Stroke(width = 4f))
    drawPath(
        body,
        brush = Brush.verticalGradient(listOf(GoldFrameLight, GoldStar, GoldFrameMid), 0f, h),
    )
    // Specular highlight ribbon stripe
    drawPath(
        Path().apply {
            moveTo(w * 0.10f, h * 0.30f)
            quadraticTo(w * 0.5f, h * 0.12f, w * 0.90f, h * 0.30f)
        },
        color = Color(0x99FFF8CF),
        style = Stroke(width = 2.5f, cap = StrokeCap.Round),
    )
}

@Composable
private fun FrostedStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF6F5EE),
        border = BorderStroke(1.2.dp, Color(0xFFE4E0D3)),
        shadowElevation = 2.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold),
                color = InkDark,
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
        }
    }
}

@Composable
private fun GlossyEmeraldButton(
    label: String,
    scaleBreath: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = if (pressed) 0.96f else scaleBreath

    Box(
        modifier = modifier
            .height(54.dp)
            .scale(scale)
            .shadow(if (pressed) 2.dp else 9.dp, RoundedCornerShape(27.dp), ambientColor = ForestGreen, spotColor = ForestGreen)
            .clip(RoundedCornerShape(27.dp))
            .background(Color(0xFF194E32)) // Beveled bottom shadow rim
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(49.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF47BC75), ForestGreen, Color(0xFF1E5D3B)))
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Top glossy specular reflection
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp, start = 20.dp, end = 20.dp)
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color.Transparent))),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    color = Color.White,
                )
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}
