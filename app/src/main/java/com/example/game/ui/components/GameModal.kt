package com.example.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.FlameBg
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldFrameDark
import com.example.ui.theme.GoldFrameLight
import com.example.ui.theme.GoldFrameMid
import com.example.ui.theme.GoldStar
import com.example.ui.theme.InkDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CozyWoodBorder = Color(0xFFC89B62)
private val CozyWoodDark = Color(0xFF8C6233)
private val CozyParchmentTop = Color(0xFFFFFDF7)
private val CozyParchmentBottom = Color(0xFFF6EEDB)

enum class GameRibbonTone {
    GOLDEN,
    SAGE,
    WARM_CORAL,
}

/**
 * Reusable cozy botanical game dialog frame matching the illustrated garden aesthetic:
 * - Soft dark-emerald translucent backdrop (#8C052212) with spring pop-in (0.88f -> 1.0f)
 * - Warm ivory parchment panel framed by thick 4.dp light-oak wood border & inner highlight
 * - Leaf accents peeking behind top corners
 * - Overlapping curved top ribbon banner + chunky glossy cream-and-wood close (x) badge
 */
@Composable
fun GameModal(
    title: String,
    ribbonTone: GameRibbonTone = GameRibbonTone.GOLDEN,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val popScale = remember { Animatable(0.88f) }
    LaunchedEffect(Unit) {
        popScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x8C052212))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 358.dp)
                    .fillMaxWidth()
                    .scale(popScale.value)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}, // absorb clicks inside modal
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                // Decorative leaf accents behind top corners
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .offset(y = 14.dp),
                ) {
                    val leftLeaf = Path().apply {
                        moveTo(22f, 36f)
                        cubicTo(-10f, 12f, 6f, -8f, 38f, 12f)
                        cubicTo(48f, 20f, 38f, 34f, 22f, 36f)
                        close()
                    }
                    val rightLeaf = Path().apply {
                        moveTo(size.width - 22f, 36f)
                        cubicTo(size.width + 10f, 12f, size.width - 6f, -8f, size.width - 38f, 12f)
                        cubicTo(size.width - 48f, 20f, size.width - 38f, 34f, size.width - 22f, 36f)
                        close()
                    }
                    drawPath(leftLeaf, Color(0xFF3E945B))
                    drawPath(rightLeaf, Color(0xFF3E945B))
                    drawLine(Color(0xFF69C181), Offset(28f, 28f), Offset(12f, 8f), 2.5f, StrokeCap.Round)
                    drawLine(Color(0xFF69C181), Offset(size.width - 28f, 28f), Offset(size.width - 12f, 8f), 2.5f, StrokeCap.Round)
                }

                // Warm parchment panel with thick rounded light-oak wood border
                Box(
                    modifier = Modifier
                        .padding(top = 24.dp)
                        .fillMaxWidth()
                        .shadow(20.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x66062614), spotColor = Color(0x66062614))
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.verticalGradient(listOf(CozyParchmentTop, CozyParchmentBottom)))
                        .border(4.dp, CozyWoodBorder, RoundedCornerShape(28.dp))
                        .padding(4.dp)
                        .border(1.2.dp, Color(0xB8FFFFFF), RoundedCornerShape(24.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 34.dp, bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = content,
                    )
                }

                // Overlapping curved wooden/golden top ribbon banner
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(46.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCozyModalRibbon(size.width, size.height, ribbonTone)
                    }
                    val titleColor = when (ribbonTone) {
                        GameRibbonTone.GOLDEN -> Color(0xFF5A3706)
                        GameRibbonTone.SAGE -> Color(0xFFFDFBF4)
                        GameRibbonTone.WARM_CORAL -> Color(0xFFFFF8F2)
                    }
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            letterSpacing = 1.4.sp,
                        ),
                        color = titleColor,
                        maxLines = 1,
                    )
                }

                // Chunky glossy cream-and-wood close (x) badge on top-right corner
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = 10.dp)
                        .size(48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        )
                        .testTag("modal_close_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFFFDF7),
                        border = BorderStroke(3.dp, CozyWoodBorder),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = CozyWoodDark,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawCozyModalRibbon(w: Float, h: Float, tone: GameRibbonTone) {
    val (light, mid, dark, outline) = when (tone) {
        GameRibbonTone.GOLDEN -> listOf(GoldFrameLight, GoldStar, GoldFrameMid, GoldFrameDark)
        GameRibbonTone.SAGE -> listOf(Color(0xFF5BB27B), Color(0xFF398C57), Color(0xFF286940), Color(0xFF1A4B2C))
        GameRibbonTone.WARM_CORAL -> listOf(Color(0xFFF58E7A), Color(0xFFE06452), Color(0xFFB84336), Color(0xFF7D271E))
    }
    val body = Path().apply {
        moveTo(w * 0.03f, h * 0.22f)
        quadraticTo(w * 0.5f, h * 0.02f, w * 0.97f, h * 0.22f)
        lineTo(w * 0.93f, h * 0.50f)
        lineTo(w * 0.97f, h * 0.84f)
        quadraticTo(w * 0.5f, h * 0.68f, w * 0.03f, h * 0.84f)
        lineTo(w * 0.07f, h * 0.50f)
        close()
    }
    // Shadow
    drawPath(
        Path().apply {
            addPath(body, Offset(0f, 3f))
        },
        color = Color(0x38281A0A),
    )
    drawPath(body, color = outline, style = Stroke(width = 4.5f))
    drawPath(body, brush = Brush.verticalGradient(listOf(light, mid, dark), 0f, h))
    drawPath(
        Path().apply {
            moveTo(w * 0.09f, h * 0.28f)
            quadraticTo(w * 0.5f, h * 0.12f, w * 0.91f, h * 0.28f)
        },
        color = Color(0x70FFFFFF),
        style = Stroke(width = 2.2f, cap = StrokeCap.Round),
    )
}

/**
 * Tactile 3D glossy emerald primary button with beveled bottom rim, top specular sheen & press squish.
 */
@Composable
fun CozyPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .height(height)
            .scale(if (pressed) 0.96f else 1f)
            .shadow(if (pressed) 2.dp else 7.dp, RoundedCornerShape(height / 2f), ambientColor = ForestGreen, spotColor = ForestGreen)
            .clip(RoundedCornerShape(height / 2f))
            .background(Color(0xFF047857))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - 5.dp)
                .clip(RoundedCornerShape(height / 2f))
                .background(Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF10B981), Color(0xFF059669)))),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp, start = 18.dp, end = 18.dp)
                    .fillMaxWidth()
                    .height(11.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color.Transparent))),
            )
            Text(
                text = label,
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

/**
 * Tactile 3D glossy warm-amber or muted-coral secondary button matching CozyPrimaryButton depth.
 */
@Composable
fun CozySecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructiveCoral: Boolean = false,
    height: Dp = 46.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val rimColor = if (isDestructiveCoral) Color(0xFF9F2E28) else Color(0xFFB57718)
    val gradTop = if (isDestructiveCoral) Color(0xFFEF8076) else Color(0xFFFAD375)
    val gradMid = if (isDestructiveCoral) Color(0xFFD95A4E) else Color(0xFFF0B43B)
    val gradBot = if (isDestructiveCoral) Color(0xFFBF4036) else Color(0xFFD69422)
    val textColor = if (isDestructiveCoral) Color.White else Color(0xFF5A3706)

    Box(
        modifier = modifier
            .height(height)
            .scale(if (pressed) 0.96f else 1f)
            .shadow(if (pressed) 1.dp else 5.dp, RoundedCornerShape(height / 2f))
            .clip(RoundedCornerShape(height / 2f))
            .background(rimColor)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - 4.5.dp)
                .clip(RoundedCornerShape(height / 2f))
                .background(Brush.verticalGradient(listOf(gradTop, gradMid, gradBot))),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 3.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color.Transparent))),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                ),
                color = textColor,
            )
        }
    }
}

/**
 * Consistent illustrated Gold Flower Coin icon used across the entire app (no $ dollar signs!).
 */
@Composable
fun GoldFlowerCoinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        // Shadow edge
        drawCircle(Color(0x458A5904), r, c + Offset(0f, r * 0.12f))
        // Outer metallic gold rim
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFFFF4A8), Color(0xFFF5B71E), Color(0xFFC27E06)),
                Offset(c.x - r, c.y - r),
                Offset(c.x + r, c.y + r),
            ),
            radius = r,
            center = c,
        )
        // Inner recessed face
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFEB85), Color(0xFFEBA517), Color(0xFFB87405)),
                c + Offset(-r * 0.2f, -r * 0.2f),
                r * 1.1f,
            ),
            radius = r * 0.78f,
            center = c,
        )
        drawCircle(Color(0x88FFFBE0), r * 0.78f, c, style = Stroke(width = (r * 0.10f).coerceAtLeast(1f)))
        // Embossed 5-petal cream-gold botanical flower emblem in center
        val petalOrbit = r * 0.29f
        val petalR = r * 0.20f
        for (i in 0 until 5) {
            val a = (i * 72f - 90f) * PI / 180.0
            drawCircle(
                color = Color(0xFFFFFBE0),
                radius = petalR,
                center = Offset(c.x + (petalOrbit * cos(a)).toFloat(), c.y + (petalOrbit * sin(a)).toFloat()),
            )
        }
        drawCircle(Color(0xFFD98F06), r * 0.16f, c)
        // Specular glint
        drawCircle(Color(0x99FFFFFF), r * 0.16f, Offset(c.x - r * 0.36f, c.y - r * 0.36f))
    }
}

/**
 * Charming Back / Leave Level confirmation dialog with wooden garden gate illustration.
 */
@Composable
fun LeaveLevelDialog(
    streak: Int,
    onKeepPlaying: () -> Unit,
    onLeaveToGarden: () -> Unit,
) {
    GameModal(
        title = "LEAVE LEVEL?",
        ribbonTone = GameRibbonTone.GOLDEN,
        onDismiss = onKeepPlaying,
    ) {
        // Cozy wooden garden gate + potted sprout illustration
        Canvas(
            modifier = Modifier
                .size(width = 136.dp, height = 84.dp)
                .padding(bottom = 4.dp),
        ) {
            val w = size.width
            val h = size.height
            // Soft sunlit meadow mound
            drawOval(Color(0xFFCDE9C1), Offset(w * 0.08f, h * 0.68f), Size(w * 0.84f, h * 0.30f))
            // Wooden garden gate posts & arch
            val postColor = Color(0xFFBA8751)
            val postDark = Color(0xFF8C5D2F)
            drawRoundRect(postDark, Offset(w * 0.20f, h * 0.28f), Size(14f, h * 0.56f), CornerRadius(5f, 5f))
            drawRoundRect(postDark, Offset(w * 0.80f - 14f, h * 0.28f), Size(14f, h * 0.56f), CornerRadius(5f, 5f))
            drawRoundRect(postColor, Offset(w * 0.20f, h * 0.42f), Size(w * 0.60f, 9f), CornerRadius(4f, 4f))
            drawRoundRect(postColor, Offset(w * 0.20f, h * 0.64f), Size(w * 0.60f, 9f), CornerRadius(4f, 4f))
            for (i in 0..3) {
                val px = w * 0.33f + i * (w * 0.11f)
                drawRoundRect(Color(0xFFD6A873), Offset(px, h * 0.33f), Size(9f, h * 0.46f), CornerRadius(4f, 4f))
            }
            // Cute terracotta pot with blooming sprout right in front of gate
            val potX = w * 0.5f
            val potTopY = h * 0.58f
            val potPath = Path().apply {
                moveTo(potX - 18f, potTopY)
                lineTo(potX + 18f, potTopY)
                lineTo(potX + 12f, h * 0.85f)
                lineTo(potX - 12f, h * 0.85f)
                close()
            }
            drawPath(potPath, Color(0xFFE07A52))
            drawRoundRect(Color(0xFFED9672), Offset(potX - 21f, potTopY - 7f), Size(42f, 9f), CornerRadius(4f, 4f))
            // Sprout stem & two emerald leaves
            drawLine(Color(0xFF2D854A), Offset(potX, potTopY - 7f), Offset(potX, potTopY - 30f), 4.5f, StrokeCap.Round)
            drawOval(Color(0xFF45B36A), Offset(potX - 20f, potTopY - 34f), Size(20f, 12f))
            drawOval(Color(0xFF56C97C), Offset(potX, potTopY - 36f), Size(20f, 12f))
            drawCircle(Color(0xFFFFE57F), 7f, Offset(potX, potTopY - 35f))
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Your flowers are still blooming!\nLeaving now will reset this board.",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = InkDark,
            textAlign = TextAlign.Center,
        )

        if (streak > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FlameBg,
                border = BorderStroke(1.dp, FlameOrange.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Whatshot, null, tint = FlameOrange, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Active Streak: $streak",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FlameOrange,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        CozyPrimaryButton(
            label = "Keep Playing",
            onClick = onKeepPlaying,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("leave_keep_playing_button"),
        )
        Spacer(modifier = Modifier.height(10.dp))
        CozySecondaryButton(
            label = "Leave to Garden",
            onClick = onLeaveToGarden,
            isDestructiveCoral = false,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("leave_to_garden_button"),
        )
    }
}

/**
 * Cozy Restart Level confirmation dialog wrapped in GameModal.
 */
@Composable
fun RestartConfirmDialog(
    streak: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    GameModal(
        title = "RESTART?",
        ribbonTone = GameRibbonTone.WARM_CORAL,
        onDismiss = onDismiss,
    ) {
        Text(
            text = "Restarting this board will reset your current win streak of $streak back to 0.",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = InkDark,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        CozyPrimaryButton(
            label = "Keep Playing",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        CozySecondaryButton(
            label = "Restart Level",
            onClick = onConfirm,
            isDestructiveCoral = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Cozy Out of Moves dialog wrapped in GameModal.
 */
@Composable
fun OutOfMovesDialog(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    GameModal(
        title = "OUT OF MOVES",
        ribbonTone = GameRibbonTone.WARM_CORAL,
        onDismiss = onDismiss,
    ) {
        Text(
            text = "No matching moves remain on the ribbons. Try stepping back with Undo or starting fresh!",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = InkDark,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (canUndo) {
            CozyPrimaryButton(
                label = "Undo Last Move",
                onClick = onUndo,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        CozySecondaryButton(
            label = "Restart Level",
            onClick = onRestart,
            isDestructiveCoral = !canUndo,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Unskippable Force Update dialog displayed when Remote Config min_required_version_code > local version.
 */
@Composable
fun ForceUpdateDialog(
    title: String,
    message: String,
    onUpdateClick: () -> Unit,
) {
    GameModal(
        title = title.uppercase(),
        ribbonTone = GameRibbonTone.GOLDEN,
        onDismiss = {}, // Non-dismissible
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = InkDark,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        CozyPrimaryButton(
            label = "Update Now",
            onClick = onUpdateClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

