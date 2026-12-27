package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BotanicalLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = ForestGreenSoft,
    onPrimaryContainer = ForestGreen,
    secondary = GoldStar,
    onSecondary = InkDark,
    secondaryContainer = BoosterHintBg,
    onSecondaryContainer = GoldStarDeep,
    tertiary = FlameOrange,
    onTertiary = Color.White,
    tertiaryContainer = FlameBg,
    onTertiaryContainer = FlameOrange,
    background = CreamCanvas,
    onBackground = InkDark,
    surface = WarmIvoryCard,
    onSurface = InkDark,
    surfaceVariant = ParchmentChip,
    onSurfaceVariant = InkMuted,
    outline = SubtleOutline,
    error = DangerRed,
    errorContainer = DangerBg,
    onError = Color.White,
)

private val BotanicalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SortStreakTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BotanicalLightColorScheme,
        typography = SortStreakTypography,
        shapes = BotanicalShapes,
        content = content,
    )
}
