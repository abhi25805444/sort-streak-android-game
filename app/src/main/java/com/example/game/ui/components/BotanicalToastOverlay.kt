package com.example.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ui.ToastState
import com.example.game.ui.ToastTier
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldStar
import com.example.ui.theme.GoldStarDeep
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fixed-height (56.dp) non-shifting overlay displaying all 3 botanical notification tiers:
 * - Tier 1 (SMOOTH_MOVE): Frosted sunlit-ivory glass pill with double border, shimmer, sparkle icon
 * - Tier 2 (BLOOM_CELEBRATION): Playful 3D golden-emerald floating text with star & petal burst
 * - Tier 3 (INVALID_MOVE): Warm blossom-cream card with coral-rose accent stripe & micro-shake
 *
 * CRITICAL GUARANTEE: Never empties text or icon during exit transition — keeps last rendered
 * ToastState frozen until alpha reaches 0f, animating smoothly upward (-12.dp) and fading out.
 */
@Composable
fun BotanicalToastOverlay(
    toast: ToastState?,
    modifier: Modifier = Modifier,
    idleContent: @Composable () -> Unit = {},
) {
    var displayed by remember { mutableStateOf<ToastState?>(null) }
    val alpha = remember { Animatable(0f) }
    val offsetYDp = remember { Animatable(0f) }
    val scale = remember { Animatable(0.8f) }
    val shakeXDp = remember { Animatable(0f) }
    val fxProgress = remember { Animatable(0f) }

    LaunchedEffect(toast?.id) {
        if (toast != null) {
            displayed = toast
            offsetYDp.snapTo(0f)
            fxProgress.snapTo(0f)
            shakeXDp.snapTo(0f)

            when (toast.tier) {
                ToastTier.SMOOTH_MOVE -> {
                    alpha.snapTo(0f)
                    scale.snapTo(0.8f)
                    launch { alpha.animateTo(1f, tween(140)) }
                    launch { scale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)) }
                    launch { fxProgress.animateTo(1f, tween(820, easing = LinearEasing)) }
                }

                ToastTier.BLOOM_CELEBRATION -> {
                    alpha.snapTo(0f)
                    scale.snapTo(0.5f)
                    launch { alpha.animateTo(1f, tween(120)) }
                    launch {
                        scale.animateTo(1.12f, tween(180, easing = FastOutSlowInEasing))
                        scale.animateTo(1.0f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium))
                    }
                    launch { fxProgress.animateTo(1f, tween(880, easing = FastOutSlowInEasing)) }
                }

                ToastTier.INVALID_MOVE -> {
                    alpha.snapTo(0f)
                    scale.snapTo(0.92f)
                    launch { alpha.animateTo(1f, tween(110)) }
                    launch { scale.animateTo(1f, tween(140)) }
                    launch {
                        // Gentle horizontal micro-shake (+-4.dp)
                        for (target in listOf(-4f, 4f, -3f, 3f, 0f)) {
                            shakeXDp.animateTo(target, tween(42, easing = LinearEasing))
                        }
                    }
                }
            }
        } else if (displayed != null) {
            // Smooth exit keeping displayed text & icon FULLY rendered until alpha == 0f!
            launch { offsetYDp.animateTo(-12f, tween(240, easing = FastOutSlowInEasing)) }
            alpha.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
            displayed = null
        }
    }

    // Strict fixed-height container guarantees ZERO vertical layout shift on the wooden shelf!
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        val current = displayed
        if (current == null) {
            idleContent()
        } else {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        this.alpha = alpha.value
                        this.translationY = offsetYDp.value * density
                        this.translationX = shakeXDp.value * density
                        this.scaleX = scale.value
                        this.scaleY = scale.value
                    },
                contentAlignment = Alignment.Center,
            ) {
                when (current.tier) {
                    ToastTier.SMOOTH_MOVE -> SmoothMovePill(current, shimmer = fxProgress.value)
                    ToastTier.BLOOM_CELEBRATION -> BloomCelebrationBanner(current, fxProgress = fxProgress.value)
                    ToastTier.INVALID_MOVE -> InvalidMoveCard(current)
                }
            }
        }
    }
}

/** Tier 1: Frosted sunlit-ivory glass pill with double border, shimmer & golden/emerald sparkle. */
@Composable
private fun SmoothMovePill(toast: ToastState, shimmer: Float) {
    val accent = toast.accentColor ?: GoldStar
    Box(
        modifier = Modifier
            .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x28236642), spotColor = Color(0x28236642))
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF6FFFCF2))
            .padding(1.5.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF2FFFDF7),
            border = BorderStroke(1.2.dp, Color(0xFFC5CEB8)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Subtle diagonal sunlit shimmer sweep
                if (shimmer > 0f && shimmer < 1f) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val x = -size.width * 0.4f + shimmer * size.width * 1.8f
                        drawLine(
                            color = Color(0x55FFF3B8),
                            start = Offset(x, size.height),
                            end = Offset(x + 28f, 0f),
                            strokeWidth = 24f,
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(
                        imageVector = toast.icon ?: Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = toast.text,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        ),
                        color = ForestGreen,
                    )
                }
            }
        }
    }
}

/** Tier 2: Bold 3D floating celebration text with radiant golden glow + bursting stars & petals. */
@Composable
private fun BloomCelebrationBanner(toast: ToastState, fxProgress: Float) {
    val petalColor = toast.accentColor ?: Color(0xFFF27EB0)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.height(54.dp),
    ) {
        // Radiant golden glow & 8 twinkling stars + mini-petals bursting behind text
        Canvas(modifier = Modifier.width(240.dp).height(54.dp)) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(GoldGlow.copy(alpha = 0.65f * (1f - fxProgress * 0.35f)), Color.Transparent),
                    center,
                    size.width * 0.44f,
                ),
                radius = size.width * 0.44f,
                center = center,
            )
            drawTextBurstStarsAndPetals(center, fxProgress, petalColor)
        }

        // Rich emerald/chestnut outline layer (bottom 3D stroke + shadow)
        Text(
            text = toast.text,
            style = TextStyle(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                drawStyle = Stroke(width = 9f, join = StrokeJoin.Round),
            ),
            color = Color(0xFF1F5436),
            modifier = Modifier.offset { IntOffset(0, 3) },
        )
        // Warm golden-cream vertical gradient foreground text
        Text(
            text = toast.text,
            style = TextStyle(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFFDF0), Color(0xFFFFE57A), Color(0xFFF2B21D)),
                ),
            ),
        )
    }
}

private fun DrawScope.drawTextBurstStarsAndPetals(center: Offset, progress: Float, petalColor: Color) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    if (alpha <= 0.02f) return
    val count = 8
    for (i in 0 until count) {
        val angle = (i * (360f / count) + 12f) * PI / 180.0
        val rx = 104f * (0.35f + 0.72f * progress)
        val ry = 28f * (0.30f + 0.78f * progress)
        val px = center.x + (rx * cos(angle)).toFloat()
        val py = center.y + (ry * sin(angle)).toFloat()
        if (i % 2 == 0) {
            // Twinkling 4-point gold star
            val sr = (8.5f * (1f - progress * 0.45f)).coerceAtLeast(2f)
            val star = Path().apply {
                moveTo(px, py - sr)
                quadraticTo(px + sr * 0.2f, py - sr * 0.2f, px + sr, py)
                quadraticTo(px + sr * 0.2f, py + sr * 0.2f, px, py + sr)
                quadraticTo(px - sr * 0.2f, py + sr * 0.2f, px - sr, py)
                quadraticTo(px - sr * 0.2f, py - sr * 0.2f, px, py - sr)
                close()
            }
            drawPath(star, color = GoldStar.copy(alpha = alpha))
        } else {
            // Colored mini-petal
            drawCircle(color = petalColor.copy(alpha = alpha), radius = (5.5f * (1f - progress * 0.4f)).coerceAtLeast(1.8f), center = Offset(px, py))
        }
    }
}

/** Tier 3: Warm translucent blossom-cream card with soft coral-rose left accent stripe. */
@Composable
private fun InvalidMoveCard(toast: ToastState) {
    val coralAccent = Color(0xFFE05D54)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF5FFF6F3),
        border = BorderStroke(1.2.dp, coralAccent.copy(alpha = 0.45f)),
        shadowElevation = 5.dp,
    ) {
        Row(
            modifier = Modifier.height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(38.dp)
                    .background(coralAccent),
            )
            Row(
                modifier = Modifier.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = toast.icon ?: Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = coralAccent,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = toast.text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF7D2A24),
                )
            }
        }
    }
}
