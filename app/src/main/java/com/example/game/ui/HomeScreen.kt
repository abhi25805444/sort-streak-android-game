package com.example.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.MOSAIC_TILE_COUNT
import com.example.game.ui.canvas.drawBreezeFoliageOverlay
import com.example.game.ui.canvas.drawDriftingButterfly
import com.example.game.ui.canvas.drawFourPointStar
import com.example.game.ui.canvas.drawSparkleBurst
import com.example.game.ui.canvas.drawSunlitMotes
import com.example.game.ui.canvas.drawTranslucentClouds
import com.example.game.ui.components.GoldFlowerCoinIcon
import com.example.ui.theme.FlameBg
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GoldFrameDark
import com.example.ui.theme.GoldFrameLight
import com.example.ui.theme.GoldFrameMid
import com.example.ui.theme.GoldStar
import com.example.ui.theme.GoldStarDeep
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmIvoryCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val HexagonShape: Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) * 0.48f
        val path = Path()
        for (i in 0 until 6) {
            // Pointy-top regular hexagon
            val angle = (i * 60.0 - 90.0) * PI / 180.0
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return Outline.Generic(path)
    }
}

@Composable
fun HomeScreen(
    state: GameUiState,
    onPlayLevel: () -> Unit,
    onPlayDaily: () -> Unit,
    onOpenSettings: () -> Unit,
    onTileUnlockAnimationFinished: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "home_ambient")
    val butterflyT by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "butterfly_path",
    )
    val butterfly2T by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(11200, easing = LinearEasing), RepeatMode.Restart),
        label = "butterfly2_path",
    )
    val wingFlap by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wing_flap",
    )
    val wingFlapFast by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(210, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wing_flap_fast",
    )
    val motePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "mote_phase",
    )
    val cloudPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(34000, easing = LinearEasing), RepeatMode.Restart),
        label = "cloud_phase",
    )
    val breezeSway by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "breeze_sway",
    )
    val glowBreath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_breath",
    )
    val ctaGlint by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "cta_glint",
    )
    val twinklePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "mosaic_twinkle",
    )

    // Animate newly unlocked triangular tile opening cleanly when returning Home
    val hasNewTile = state.mosaicTilesUnlocked > state.lastSeenMosaicTiles
    val unlockProgress = remember { Animatable(0f) }
    LaunchedEffect(state.mosaicTilesUnlocked, state.lastSeenMosaicTiles) {
        if (state.mosaicTilesUnlocked > state.lastSeenMosaicTiles) {
            unlockProgress.snapTo(0f)
            unlockProgress.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
            onTileUnlockAnimationFinished(state.mosaicTilesUnlocked)
        } else {
            unlockProgress.snapTo(1f)
        }
    }

    // Dynamic scene progression: Scene 1 (levels 1-25), Scene 2 (levels 26-50), etc.
    val currentScene = ((state.levelNumber - 1) / MOSAIC_TILE_COUNT) + 1
    val sceneDrawableRes = if (currentScene >= 2) R.drawable.img_scene_2_conservatory else R.drawable.img_garden_temple_1798397419528
    val sceneTitleText = stringResource(if (currentScene >= 2) R.string.scene_two_title else R.string.scene_one_title)

    Box(modifier = modifier.fillMaxSize()) {
        // Sunlit garden meadow backdrop with wooden picket fence & wildflowers
        val previewBg = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_home_garden_1798397419776)
        } else null
        AsyncImage(
            model = R.drawable.img_home_garden_1798397419776,
            contentDescription = stringResource(R.string.cd_home_backdrop),
            placeholder = previewBg,
            error = previewBg,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Lightweight 60fps ambient garden layer: drifting clouds, swaying flora, sunlit pollen motes & twin butterflies
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 1. Slow drifting translucent sky clouds behind logo
            drawTranslucentClouds(cloudPhase)

            // 2. Gentle pendulum breeze sway (±2°) on foreground grass tufts, wildflowers & corner vines
            drawBreezeFoliageOverlay(breezeSway)

            // 3. Drifting warm-gold sunlit pollen & dandelion motes
            drawSunlitMotes(phase = motePhase, isGreenhouse = false)

            // 4. First butterfly: golden-pink gliding across upper sunny sky
            val b1Angle = butterflyT * 2f * PI.toFloat()
            val b1x = size.width * (0.20f + 0.62f * (0.5f + 0.5f * sin(b1Angle)))
            val b1y = size.height * (0.17f + 0.06f * sin(b1Angle * 2f))
            val b1Wing = 0.32f + 0.68f * wingFlap
            val b1Heading = if (cos(b1Angle) >= 0f) 14f else -14f
            drawDriftingButterfly(
                position = Offset(b1x, b1y),
                headingDeg = b1Heading,
                wingScaleX = b1Wing,
                upperColor = Color(0xEEFFE17D),
                lowerColor = Color(0xEEFFA8D4),
                spotColor = Color(0xBBFFFFFF),
                scale = 1.0f,
            )

            // 5. Second contrasting butterfly: pastel sky-blue/lavender lower figure-8 path around mosaic & flowers
            val b2Angle = butterfly2T * 2f * PI.toFloat()
            val b2x = size.width * (0.50f + 0.38f * sin(b2Angle))
            val b2y = size.height * (0.66f + 0.085f * sin(b2Angle * 2f))
            val b2Wing = 0.28f + 0.72f * wingFlapFast
            val b2Heading = if (cos(b2Angle) >= 0f) -16f else 16f
            drawDriftingButterfly(
                position = Offset(b2x, b2y),
                headingDeg = b2Heading,
                wingScaleX = b2Wing,
                upperColor = Color(0xEE9CE0FF),
                lowerColor = Color(0xEED8B8FF),
                spotColor = Color(0xDDFFFBEA),
                scale = 0.80f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Coin counter + Streak + Settings button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Gold Coin Counter Pill
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = WarmIvoryCard.copy(alpha = 0.94f),
                        border = BorderStroke(1.5.dp, GoldFrameMid.copy(alpha = 0.65f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier.testTag("home_coins_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            GoldFlowerCoinIcon(size = 20.dp)
                            Text(
                                text = state.coins.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = GoldStarDeep,
                            )
                        }
                    }

                    // Streak Badge
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = FlameBg.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, FlameOrange.copy(alpha = 0.45f)),
                        shadowElevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Whatshot,
                                contentDescription = stringResource(R.string.cd_flame_icon),
                                tint = FlameOrange,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = state.streak.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = FlameOrange,
                            )
                        }
                    }
                }

                // Settings IconButton (48dp touch target)
                Surface(
                    shape = CircleShape,
                    color = WarmIvoryCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, SubtleOutline),
                    shadowElevation = 3.dp,
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = ForestGreen,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Game Logo Title
            Text(
                text = "Sort Streak",
                style = MaterialTheme.typography.displaySmall,
                color = ForestGreen,
            )

            // Flexible center area guarantees the bottom CTA bar is always 100% visible on all screen heights
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Large Golden-Framed Hexagonal Mosaic ("Scene 1" - 25 triangular tiles) with breathing sunlit glow
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 22.dp)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                // Faint breathing sunlit halo behind the golden hexagon frame
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val glowR = minOf(size.width, size.height) * (0.50f + 0.045f * glowBreath)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                Color(0x66FFF4B8).copy(alpha = 0.24f + 0.14f * glowBreath),
                                Color(0x28FFE066).copy(alpha = 0.12f + 0.08f * glowBreath),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = glowR,
                        ),
                        radius = glowR,
                        center = Offset(cx, cy),
                    )
                }

                // Underlying Scene Mosaic artwork clipped inside regular hexagon
                val previewArtwork = if (LocalInspectionMode.current) {
                    painterResource(sceneDrawableRes)
                } else null
                AsyncImage(
                    model = sceneDrawableRes,
                    contentDescription = sceneTitleText,
                    placeholder = previewArtwork,
                    error = previewArtwork,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(HexagonShape),
                )

                // 25 Triangular Tile Cover + Golden Beveled Hexagon Frame + Unlocked Tile Sparkles
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("hex_mosaic_canvas"),
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = minOf(size.width, size.height) * 0.455f

                    val tiles = buildHexagon25Triangles(cx, cy, r)
                    val unlockedNow = state.mosaicTilesUnlocked
                    val seenBefore = state.lastSeenMosaicTiles

                    tiles.forEachIndexed { idx, tri ->
                        val tileNumber = idx + 1 // 1..25
                        val isLocked = tileNumber > unlockedNow
                        val isAnimatingUnlock = hasNewTile && tileNumber in (seenBefore + 1)..unlockedNow

                        val path = Path().apply {
                            moveTo(tri.a.x, tri.a.y)
                            lineTo(tri.b.x, tri.b.y)
                            lineTo(tri.c.x, tri.c.y)
                            close()
                        }

                        if (isLocked) {
                            // Soft frosted sage-gold opaque tile concealing temple underneath
                            val tint = if (idx % 2 == 0) Color(0xEBE4ECDD) else Color(0xEBD4E2D0)
                            drawPath(path = path, color = tint)
                            drawPath(
                                path = path,
                                color = GoldFrameMid.copy(alpha = 0.55f),
                                style = Stroke(width = 2.4f),
                            )
                        } else if (isAnimatingUnlock) {
                            val p = unlockProgress.value
                            val alpha = (1f - p).coerceIn(0f, 1f)
                            val center = Offset((tri.a.x + tri.b.x + tri.c.x) / 3f, (tri.a.y + tri.b.y + tri.c.y) / 3f)
                            withTransform({
                                scale(1f - p * 0.45f, 1f - p * 0.45f, pivot = center)
                            }) {
                                drawPath(path = path, color = GoldFrameLight.copy(alpha = alpha * 0.92f))
                            }
                            drawSparkleBurst(center = center, progress = p, color = GoldStar, maxRadius = r * 0.25f, count = 8)
                        } else {
                            // Subtle golden mosaic seam line over revealed art
                            drawPath(
                                path = path,
                                color = GoldFrameLight.copy(alpha = 0.28f),
                                style = Stroke(width = 1.4f),
                            )
                        }
                    }

                    // Occasional twinkling star sparkle drifting across unlocked mosaic tiles
                    if (unlockedNow > 0) {
                        val sparkleSlots = minOf(unlockedNow, 3)
                        for (s in 0 until sparkleSlots) {
                            val localT = (twinklePhase + s * 0.34f) % 1f
                            if (localT < 0.38f) {
                                val fade = sin((localT / 0.38f) * PI.toFloat()).coerceIn(0f, 1f)
                                val cycleIndex = ((twinklePhase * 3f).toInt() + s * 5) % unlockedNow
                                val tri = tiles[cycleIndex]
                                val tx = (tri.a.x + tri.b.x + tri.c.x) / 3f
                                val ty = (tri.a.y + tri.b.y + tri.c.y) / 3f
                                drawFourPointStar(
                                    center = Offset(tx, ty),
                                    radius = r * 0.068f * (0.45f + 0.75f * fade),
                                    color = Color(0xFFFFFBE8).copy(alpha = fade * 0.92f),
                                )
                            }
                        }
                    }

                    // Ornate golden outer hexagon frame
                    val outerHex = Path().apply {
                        for (i in 0 until 6) {
                            val angle = (i * 60.0 - 90.0) * PI / 180.0
                            val px = cx + (r * cos(angle)).toFloat()
                            val py = cy + (r * sin(angle)).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    // Outer dark shadow border
                    drawPath(outerHex, color = GoldFrameDark, style = Stroke(width = 18f))
                    // Mid gleaming metallic gold rim
                    drawPath(
                        outerHex,
                        brush = Brush.linearGradient(
                            listOf(GoldFrameLight, GoldFrameMid, GoldFrameDark, GoldFrameLight),
                            Offset(cx - r, cy - r),
                            Offset(cx + r, cy + r),
                        ),
                        style = Stroke(width = 11f),
                    )
                    // Inner crisp highlight bevel
                    drawPath(outerHex, color = Color(0xCCFFF4C2), style = Stroke(width = 2.6f))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Scene 1 Title & Mosaic Counter Pill (X / 25)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WarmIvoryCard.copy(alpha = 0.95f),
                border = BorderStroke(1.5.dp, GoldFrameMid.copy(alpha = 0.7f)),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = sceneTitleText,
                        style = MaterialTheme.typography.titleMedium,
                        color = ForestGreen,
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(GoldFrameMid),
                    )
                    Text(
                        text = if (state.mosaicTilesUnlocked >= MOSAIC_TILE_COUNT) {
                            stringResource(R.string.scene_complete_badge)
                        } else {
                            stringResource(R.string.scene_mosaic_progress, state.mosaicTilesUnlocked)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = GoldStarDeep,
                    )
                }
            }

            }

            // High-Contrast Glossy 3D "▶ Level X" Primary CTA (~62%) + "Daily" Secondary CTA (~38%)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlossyPlayLevelButton(
                    levelNumber = state.levelNumber,
                    glintPhase = ctaGlint,
                    onClick = onPlayLevel,
                    modifier = Modifier
                        .weight(1.65f)
                        .height(56.dp)
                        .testTag("home_play_level_button"),
                )

                GlossyDailyButton(
                    onClick = onPlayDaily,
                    modifier = Modifier
                        .weight(1.0f)
                        .height(56.dp)
                        .testTag("home_daily_button"),
                )
            }
        }
    }
}

/**
 * Vibrant glossy sky-blue / azure 3D pill button with deep-blue bottom bevel (5.dp),
 * crisp white outer ring, curved top specular shine, periodic diagonal glint sweep, and press squish.
 */
@Composable
private fun GlossyPlayLevelButton(
    levelNumber: Int,
    glintPhase: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(28.dp)
    val bevelDp = 5.dp
    val pressOffsetY = if (isPressed) 2.dp else 0.dp
    val pressScale = if (isPressed) 0.98f else 1f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = if (isPressed) 4.dp else 10.dp,
                shape = shape,
                ambientColor = Color(0x660369A1),
                spotColor = Color(0x880284C7),
            )
            .clip(shape)
            .background(Color(0xFF0369A1))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        // Elevated glossy azure face leaving a crisp 5.dp deep-blue bottom bevel when unpressed
        Surface(
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, Color(0xCCFFFFFF)),
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = (bevelDp - pressOffsetY).coerceAtLeast(1.dp))
                .offset(y = pressOffsetY),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF38BDF8),
                                Color(0xFF0EA5E9),
                                Color(0xFF0284C7),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Curved top specular highlight pill + periodic diagonal glint sweep
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0x66FFFFFF), Color(0x12FFFFFF)),
                            startY = 0f,
                            endY = size.height * 0.46f,
                        ),
                        topLeft = Offset(size.width * 0.055f, size.height * 0.075f),
                        size = Size(size.width * 0.89f, size.height * 0.40f),
                        cornerRadius = CornerRadius(size.height * 0.22f, size.height * 0.22f),
                    )

                    if (glintPhase < 0.24f) {
                        val t = glintPhase / 0.24f
                        val x = -size.width * 0.30f + t * size.width * 1.60f
                        drawLine(
                            color = Color(0x66FFFFFF),
                            start = Offset(x, size.height + 8f),
                            end = Offset(x + size.height * 0.65f, -8f),
                            strokeWidth = size.height * 0.26f,
                            cap = StrokeCap.Butt,
                        )
                        drawLine(
                            color = Color(0x38FFFFFF),
                            start = Offset(x + size.height * 0.28f, size.height + 8f),
                            end = Offset(x + size.height * 0.93f, -8f),
                            strokeWidth = size.height * 0.09f,
                            cap = StrokeCap.Butt,
                        )
                    }
                }

                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color(0x88075985),
                            modifier = Modifier
                                .size(28.dp)
                                .offset(y = 1.5.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.home_play_level, levelNumber),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = Color(0x88075985),
                                offset = Offset(0f, 3f),
                                blurRadius = 4f,
                            ),
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * Warm glossy sunlit-cream / honey-gold 3D pill button for Daily challenge.
 */
@Composable
private fun GlossyDailyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(28.dp)
    val bevelDp = 5.dp
    val pressOffsetY = if (isPressed) 2.dp else 0.dp
    val pressScale = if (isPressed) 0.98f else 1f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = if (isPressed) 3.dp else 7.dp,
                shape = shape,
                ambientColor = Color(0x448A5A12),
                spotColor = Color(0x66B47B1B),
            )
            .clip(shape)
            .background(Color(0xFFD4A44C))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, Color(0xE6FFFFFF)),
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = (bevelDp - pressOffsetY).coerceAtLeast(1.dp))
                .offset(y = pressOffsetY),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFFFFDF7),
                                Color(0xFFFDEFC7),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0x88FFFFFF), Color(0x0DFFFFFF)),
                            startY = 0f,
                            endY = size.height * 0.46f,
                        ),
                        topLeft = Offset(size.width * 0.08f, size.height * 0.075f),
                        size = Size(size.width * 0.84f, size.height * 0.38f),
                        cornerRadius = CornerRadius(size.height * 0.22f, size.height * 0.22f),
                    )
                }

                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = Color(0xFFC27803),
                            modifier = Modifier.size(18.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier
                                .size(9.dp)
                                .offset(y = 2.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.daily_label),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFF6B4A12),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

private data class MosaicTriangle(val a: Offset, val b: Offset, val c: Offset)

/**
 * Exact 25-triangle decomposition of a regular pointy-top hexagon:
 * - 5 sectors × 4 congruent sub-triangles = 20 triangles
 * - Top crown sector split once more through its inner apex = 5 triangles
 * Total = 25 gap-free, razor-sharp interlocking triangular tiles!
 */
private fun buildHexagon25Triangles(cx: Float, cy: Float, r: Float): List<MosaicTriangle> {
    val center = Offset(cx, cy)
    val verts = List(6) { i ->
        val angle = (i * 60.0 - 90.0) * PI / 180.0
        Offset(cx + (r * cos(angle)).toFloat(), cy + (r * sin(angle)).toFloat())
    }
    fun mid(p: Offset, q: Offset) = Offset((p.x + q.x) / 2f, (p.y + q.y) / 2f)

    val outerTris = mutableListOf<MosaicTriangle>()
    val innerTris = mutableListOf<MosaicTriangle>()

    // Sectors 0..5 (sector 5->0 is top crown)
    for (s in 0 until 6) {
        val vL = verts[s]
        val vR = verts[(s + 1) % 6]
        val mL = mid(center, vL)
        val mR = mid(center, vR)
        val mO = mid(vL, vR)

        // Outer 3 triangles of sector
        outerTris.add(MosaicTriangle(mL, vL, mO))
        outerTris.add(MosaicTriangle(mL, mO, mR))
        outerTris.add(MosaicTriangle(mR, mO, vR))

        // Inner center triangle (split top sector into 2 halves to make EXACTLY 25 tiles!)
        if (s == 5) {
            val mMid = mid(mL, mR)
            innerTris.add(MosaicTriangle(center, mL, mMid))
            innerTris.add(MosaicTriangle(center, mMid, mR))
        } else {
            innerTris.add(MosaicTriangle(center, mL, mR))
        }
    }

    // Order outer -> inner so the golden temple roof reveals dramatically last!
    return outerTris + innerTris
}
