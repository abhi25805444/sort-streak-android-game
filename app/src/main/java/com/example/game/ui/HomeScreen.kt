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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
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
import com.example.game.ui.canvas.drawSparkleBurst
import com.example.ui.theme.FlameBg
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.GoldFrameDark
import com.example.ui.theme.GoldFrameLight
import com.example.ui.theme.GoldFrameMid
import com.example.ui.theme.GoldStar
import com.example.ui.theme.GoldStarDeep
import com.example.ui.theme.InkDark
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
    val wingFlap by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wing_flap",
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

        // Fluttering animated Canvas butterfly gently drifting through the sunny sky
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bx = size.width * (0.20f + 0.62f * (0.5f + 0.5f * sin(butterflyT * 2f * PI.toFloat())))
            val by = size.height * (0.17f + 0.08f * sin(butterflyT * 4f * PI.toFloat()))
            val wingScaleX = 0.35f + 0.65f * wingFlap
            val heading = if (cos(butterflyT * 2f * PI.toFloat()) >= 0f) 14f else -14f
            withTransform({
                translate(bx, by)
                rotate(heading, Offset.Zero)
            }) {
                // Left & right golden-lavender wings
                drawOval(
                    color = Color(0xEEFFE17D),
                    topLeft = Offset(-22f * wingScaleX, -14f),
                    size = Size(20f * wingScaleX, 18f),
                )
                drawOval(
                    color = Color(0xEEFFA8D4),
                    topLeft = Offset(-16f * wingScaleX, 1f),
                    size = Size(14f * wingScaleX, 13f),
                )
                drawOval(
                    color = Color(0xEEFFE17D),
                    topLeft = Offset(2f, -14f),
                    size = Size(20f * wingScaleX, 18f),
                )
                drawOval(
                    color = Color(0xEEFFA8D4),
                    topLeft = Offset(2f, 1f),
                    size = Size(14f * wingScaleX, 13f),
                )
                // Tiny dark body
                drawOval(
                    color = Color(0xFF473321),
                    topLeft = Offset(-2.5f, -11f),
                    size = Size(5f, 22f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Coin counter + Streak + Settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = stringResource(R.string.cd_coins),
                                tint = GoldStar,
                                modifier = Modifier.size(19.dp),
                            )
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

            Spacer(modifier = Modifier.weight(0.55f))

            // Large Golden-Framed Hexagonal Mosaic ("Scene 1" - 25 triangular tiles)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                // Underlying Garden Temple artwork clipped inside regular hexagon
                val previewTemple = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_garden_temple_1798397419528)
                } else null
                AsyncImage(
                    model = R.drawable.img_garden_temple_1798397419528,
                    contentDescription = stringResource(R.string.cd_mosaic_temple),
                    placeholder = previewTemple,
                    error = previewTemple,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(HexagonShape),
                )

                // 25 Triangular Tile Cover + Golden Beveled Hexagon Frame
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
                        text = stringResource(R.string.scene_one_title),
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

            Spacer(modifier = Modifier.weight(0.95f))

            // Primary "Level X" Play CTA + Secondary Daily button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onPlayLevel,
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .shadow(8.dp, RoundedCornerShape(26.dp))
                        .testTag("home_play_level_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.home_play_level, state.levelNumber),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                OutlinedButton(
                    onClick = onPlayDaily,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, ForestGreenLight),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = WarmIvoryCard.copy(alpha = 0.94f),
                        contentColor = ForestGreen,
                    ),
                    modifier = Modifier
                        .height(60.dp)
                        .testTag("home_daily_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.daily_label),
                        style = MaterialTheme.typography.labelLarge,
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
