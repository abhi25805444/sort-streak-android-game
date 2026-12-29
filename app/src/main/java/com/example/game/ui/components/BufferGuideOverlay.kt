package com.example.game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ui.canvas.drawCartoonGlovedHand
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val BubbleIvory = Color(0xFFFFFDF7)
private val BubbleMintBorder = Color(0xFFA7F3D0)
private val BubbleBodyText = Color(0xFF2D3A30)
private val BubbleEmeraldAccent = Color(0xFF047857)
private val BubbleCloseTint = Color(0xFF6B7B70)
private val HaloEmerald = Color(0xFF10B981)
private val HaloGold = Color(0xFFFFD84D)

/**
 * Non-blocking, one-time smart guide spotlighting the Buffer (+) booster button.
 * Uses root-to-overlay coordinate mapping so the pulsing halo, gloved pointing hand,
 * and botanical coach bubble stay pixel-aligned across phones and tablets without
 * shifting layout or intercepting board/booster touch input.
 */
@Composable
fun BufferGuideOverlay(
    visible: Boolean,
    bufferBoundsInRoot: Rect,
    overlayOriginInRoot: Offset,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible && bufferBoundsInRoot.width > 1f && bufferBoundsInRoot.height > 1f,
        enter = fadeIn(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(220)),
        modifier = modifier,
    ) {
        val infinite = rememberInfiniteTransition(label = "buffer_guide_pulse")
        val haloScale by infinite.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "buffer_halo_scale",
        )
        val haloAlpha by infinite.animateFloat(
            initialValue = 0.92f,
            targetValue = 0.48f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "buffer_halo_alpha",
        )
        val tapPhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "buffer_hand_tap",
        )

        var bubbleSize by remember { mutableStateOf(IntSize.Zero) }
        val density = LocalDensity.current

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val containerWidthPx = with(density) { maxWidth.toPx() }
            val sideMarginPx = with(density) { 16.dp.toPx() }
            val pointerHeightPx = with(density) { 11.dp.toPx() }
            val pointerHalfWidthPx = with(density) { 10.dp.toPx() }
            val bubbleGapAboveBtnPx = with(density) { 20.dp.toPx() }
            val cornerRadiusPx = with(density) { 20.dp.toPx() }
            val outerRingStrokePx = with(density) { 3.dp.toPx() }
            val innerRingStrokePx = with(density) { 2.5.dp.toPx() }
            val tapBouncePx = with(density) { 6.dp.toPx() }
            val handBaseScale = (density.density * 0.42f).coerceIn(0.75f, 1.45f)

            val localRect = Rect(
                left = bufferBoundsInRoot.left - overlayOriginInRoot.x,
                top = bufferBoundsInRoot.top - overlayOriginInRoot.y,
                right = bufferBoundsInRoot.right - overlayOriginInRoot.x,
                bottom = bufferBoundsInRoot.bottom - overlayOriginInRoot.y,
            )

            // Purely visual Canvas layer (zero pointer handlers so taps & drags pass right through)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = localRect.center

                // 1. Soft radial emerald-gold ambient aura behind the halo ring
                val glowRadius = maxOf(localRect.width, localRect.height) * (0.98f * haloScale)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HaloGold.copy(alpha = 0.28f * haloAlpha),
                            HaloEmerald.copy(alpha = 0.16f * haloAlpha),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = center,
                )

                // 2. Pulsing outer gold halo ring (1.0f -> 1.12f) around the Buffer button
                val outerPad = 5f * density.density * haloScale
                val outerLeft = localRect.left - outerPad
                val outerTop = localRect.top - outerPad
                val outerW = localRect.width + outerPad * 2f
                val outerH = localRect.height + outerPad * 2f
                val outerCorner = cornerRadiusPx + outerPad * 0.65f
                drawRoundRect(
                    color = HaloGold.copy(alpha = 0.88f * haloAlpha),
                    topLeft = Offset(outerLeft, outerTop),
                    size = Size(outerW, outerH),
                    cornerRadius = CornerRadius(outerCorner, outerCorner),
                    style = Stroke(width = outerRingStrokePx),
                )

                // 3. Inner emerald accent ring hugging the button rim
                val innerPad = 1.5f * density.density * haloScale
                drawRoundRect(
                    color = HaloEmerald.copy(alpha = 0.95f * (0.65f + 0.35f * haloAlpha)),
                    topLeft = Offset(localRect.left - innerPad, localRect.top - innerPad),
                    size = Size(localRect.width + innerPad * 2f, localRect.height + innerPad * 2f),
                    cornerRadius = CornerRadius(cornerRadiusPx + innerPad, cornerRadiusPx + innerPad),
                    style = Stroke(width = innerRingStrokePx),
                )

                // 4. Subtle expanding white tap-ripple ring synced with the 1.1s hand tap loop
                val tapAnchor = Offset(
                    x = localRect.right - localRect.width * 0.22f,
                    y = localRect.bottom - localRect.height * 0.20f,
                )
                val rippleAlpha = ((1f - tapPhase) * 0.72f).coerceIn(0f, 1f)
                val rippleRadius = (8f + 22f * tapPhase) * density.density
                drawCircle(
                    color = Color.White.copy(alpha = rippleAlpha),
                    radius = rippleRadius,
                    center = tapAnchor,
                    style = Stroke(width = 2.4f * density.density),
                )

                // 5. Animated white cartoon gloved hand tapping upward (0.dp -> -6.dp -> 0.dp)
                val bounceY = -sin(tapPhase * PI.toFloat()) * tapBouncePx
                val handTip = Offset(
                    x = tapAnchor.x + 2f * density.density,
                    y = tapAnchor.y + 6f * density.density + bounceY,
                )
                drawCartoonGlovedHand(
                    tipOffset = handTip,
                    scale = handBaseScale,
                    alpha = 1f,
                )
            }

            // Compute clamped position of the botanical coach bubble directly above Buffer
            val maxBubbleX = (containerWidthPx - bubbleSize.width - sideMarginPx).coerceAtLeast(sideMarginPx)
            val bubbleLeftPx = (localRect.center.x - bubbleSize.width * 0.5f)
                .coerceIn(sideMarginPx, maxBubbleX)
            val bubbleTopPx = (localRect.top - bubbleGapAboveBtnPx - pointerHeightPx - bubbleSize.height)
                .coerceAtLeast(sideMarginPx)

            // Aim downward pointer triangle precisely at the Buffer button's center X
            val cornerClampPx = with(density) { 20.dp.toPx() }
            val pointerCenterInBubbleX = (localRect.center.x - bubbleLeftPx)
                .coerceIn(
                    minimumValue = cornerClampPx.coerceAtMost((bubbleSize.width * 0.5f).coerceAtLeast(cornerClampPx)),
                    maximumValue = (bubbleSize.width - cornerClampPx).coerceAtLeast(cornerClampPx),
                )

            val coachCopy = remember {
                buildAnnotatedString {
                    append("Running low on space? Tap ")
                    withStyle(SpanStyle(color = BubbleEmeraldAccent, fontWeight = FontWeight.ExtraBold)) {
                        append("Buffer")
                    }
                    append(" to add an extra empty rope!")
                }
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(bubbleLeftPx.roundToInt(), bubbleTopPx.roundToInt()) }
                    .graphicsLayer { alpha = if (bubbleSize.width > 0) 1f else 0f },
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BubbleIvory,
                    border = BorderStroke(2.dp, BubbleMintBorder),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .widthIn(max = 240.dp)
                        .onSizeChanged { bubbleSize = it }
                        .testTag("buffer_guide_bubble"),
                ) {
                    Box(modifier = Modifier.padding(start = 14.dp, top = 11.dp, end = 6.dp, bottom = 11.dp)) {
                        Text(
                            text = coachCopy,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = BubbleBodyText,
                            modifier = Modifier
                                .padding(end = 34.dp)
                                .align(Alignment.CenterStart),
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-8).dp)
                                .testTag("buffer_guide_dismiss_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss Buffer tip",
                                tint = BubbleCloseTint,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                // Seamless downward pointer triangle aimed at the Buffer button's center X
                if (bubbleSize.width > 0) {
                    val seamOverlapPx = with(density) { 2.dp.toPx() }
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (pointerCenterInBubbleX - pointerHalfWidthPx).roundToInt(),
                                    y = (bubbleSize.height - seamOverlapPx).roundToInt(),
                                )
                            }
                            .size(width = 20.dp, height = 13.dp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val triFill = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(w * 0.5f, h)
                            close()
                        }
                        drawPath(path = triFill, color = BubbleIvory)

                        val triBorder = Path().apply {
                            moveTo(0f, seamOverlapPx * 0.4f)
                            lineTo(w * 0.5f, h)
                            lineTo(w, seamOverlapPx * 0.4f)
                        }
                        drawPath(
                            path = triBorder,
                            color = BubbleMintBorder,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }
        }
    }
}
