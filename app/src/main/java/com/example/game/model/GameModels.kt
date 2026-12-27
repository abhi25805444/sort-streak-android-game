package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.DarkBlueCenter
import com.example.ui.theme.DarkBlueDark
import com.example.ui.theme.DarkBlueLight
import com.example.ui.theme.DarkBlueMid
import com.example.ui.theme.GreenFlowerCenter
import com.example.ui.theme.GreenFlowerDark
import com.example.ui.theme.GreenFlowerLight
import com.example.ui.theme.GreenFlowerMid
import com.example.ui.theme.LightBlueCenter
import com.example.ui.theme.LightBlueDark
import com.example.ui.theme.LightBlueLight
import com.example.ui.theme.LightBlueMid
import com.example.ui.theme.OrangeFlowerCenter
import com.example.ui.theme.OrangeFlowerDark
import com.example.ui.theme.OrangeFlowerLight
import com.example.ui.theme.OrangeFlowerMid
import com.example.ui.theme.PinkFlowerCenter
import com.example.ui.theme.PinkFlowerDark
import com.example.ui.theme.PinkFlowerLight
import com.example.ui.theme.PinkFlowerMid
import com.example.ui.theme.PurpleFlowerCenter
import com.example.ui.theme.PurpleFlowerDark
import com.example.ui.theme.PurpleFlowerLight
import com.example.ui.theme.PurpleFlowerMid
import com.example.ui.theme.RedFlowerCenter
import com.example.ui.theme.RedFlowerDark
import com.example.ui.theme.RedFlowerLight
import com.example.ui.theme.RedFlowerMid
import com.example.ui.theme.YellowFlowerCenter
import com.example.ui.theme.YellowFlowerDark
import com.example.ui.theme.YellowFlowerLight
import com.example.ui.theme.YellowFlowerMid

const val RIBBON_CAPACITY = 6
const val MAX_UNDOS_PER_LEVEL = 5
const val MAX_EXTRA_BUFFERS = 1
const val MOSAIC_TILE_COUNT = 25
const val CHEST_INTERVAL_LEVELS = 10
const val CHEST_BONUS_COINS = 150
const val LEVEL_WIN_COINS = 25

enum class AppScreen {
    HOME,
    GAME,
}

enum class GameTab {
    LEVEL,
    DAILY,
}

enum class PotKind {
    WHITE_BUFFER,
    COLORED_TARGET,
}

enum class DropValidationResult {
    VALID,
    COLOR_MISMATCH,
    CAPACITY_EXCEEDED,
    LOCKED,
    SAME_RIBBON,
}

/**
 * All 8 custom botanical flower species with distinct petal geometry & radial palettes.
 */
enum class FlowerColor(
    val displayName: String,
    val lightColor: Color,
    val midColor: Color,
    val darkColor: Color,
    val centerColor: Color,
    val potHighlight: Color,
    val potBase: Color,
    val potShadow: Color,
) {
    LIGHT_BLUE(
        displayName = "Sky Daisy",
        lightColor = LightBlueLight,
        midColor = LightBlueMid,
        darkColor = LightBlueDark,
        centerColor = LightBlueCenter,
        potHighlight = Color(0xFF9EDBFF),
        potBase = Color(0xFF4CA8E6),
        potShadow = Color(0xFF216CA4),
    ),
    DARK_BLUE(
        displayName = "Royal Blossom",
        lightColor = DarkBlueLight,
        midColor = DarkBlueMid,
        darkColor = DarkBlueDark,
        centerColor = DarkBlueCenter,
        potHighlight = Color(0xFF7B9AF2),
        potBase = Color(0xFF3358C4),
        potShadow = Color(0xFF1A317A),
    ),
    GREEN(
        displayName = "Emerald Bloom",
        lightColor = GreenFlowerLight,
        midColor = GreenFlowerMid,
        darkColor = GreenFlowerDark,
        centerColor = GreenFlowerCenter,
        potHighlight = Color(0xFF79DB9A),
        potBase = Color(0xFF2C9C59),
        potShadow = Color(0xFF165F35),
    ),
    ORANGE(
        displayName = "Tangerine",
        lightColor = OrangeFlowerLight,
        midColor = OrangeFlowerMid,
        darkColor = OrangeFlowerDark,
        centerColor = OrangeFlowerCenter,
        potHighlight = Color(0xFFFFC175),
        potBase = Color(0xFFE67822),
        potShadow = Color(0xFFA6490A),
    ),
    RED(
        displayName = "Crimson Hibiscus",
        lightColor = RedFlowerLight,
        midColor = RedFlowerMid,
        darkColor = RedFlowerDark,
        centerColor = RedFlowerCenter,
        potHighlight = Color(0xFFFF8F96),
        potBase = Color(0xFFD63B47),
        potShadow = Color(0xFF8C1824),
    ),
    PINK(
        displayName = "Cherry Blossom",
        lightColor = PinkFlowerLight,
        midColor = PinkFlowerMid,
        darkColor = PinkFlowerDark,
        centerColor = PinkFlowerCenter,
        potHighlight = Color(0xFFFFCEE2),
        potBase = Color(0xFFEB73A6),
        potShadow = Color(0xFFB33E70),
    ),
    PURPLE(
        displayName = "Violet Bloom",
        lightColor = PurpleFlowerLight,
        midColor = PurpleFlowerMid,
        darkColor = PurpleFlowerDark,
        centerColor = PurpleFlowerCenter,
        potHighlight = Color(0xFFD1B0FC),
        potBase = Color(0xFF854CD1),
        potShadow = Color(0xFF4B2287),
    ),
    YELLOW(
        displayName = "Sunflower",
        lightColor = YellowFlowerLight,
        midColor = YellowFlowerMid,
        darkColor = YellowFlowerDark,
        centerColor = YellowFlowerCenter,
        potHighlight = Color(0xFFFFE57A),
        potBase = Color(0xFFE3AA1A),
        potShadow = Color(0xFF9F6E08),
    ),
}

data class Flower(
    val id: Long,
    val color: FlowerColor,
    val isMystery: Boolean = false,
    val lockKeyColor: FlowerColor? = null,
) {
    val isLocked: Boolean get() = lockKeyColor != null
}

/**
 * Represents a single hanging ribbon paired directly with its overhead ceramic pot
 * (either a permanent White Buffer Pot or a Colored Target Pot).
 */
data class RibbonSlot(
    val id: Long,
    val kind: PotKind,
    val targetColor: FlowerColor?,
    val flowers: List<Flower> = emptyList(),
    val isKeyPot: Boolean = false,
) {
    val isEmpty: Boolean get() = flowers.isEmpty()
    val isFull: Boolean get() = flowers.size >= RIBBON_CAPACITY
    val isWhiteBuffer: Boolean get() = kind == PotKind.WHITE_BUFFER
    val bottomFlower: Flower? get() = flowers.lastOrNull()

    /**
     * Colored Target Pots clear ("Full Bloom") when holding 6 matching unlocked flowers
     * of their designated color. White Buffer Pots never clear.
     */
    fun isFullBloom(): Boolean {
        if (kind != PotKind.COLORED_TARGET || targetColor == null) return false
        if (flowers.size != RIBBON_CAPACITY) return false
        return flowers.all { it.color == targetColor && !it.isLocked }
    }
}

data class GameBoardSnapshot(
    val activeRibbons: List<RibbonSlot>,
    val queuedPots: List<RibbonSlot>,
    val completedShelfPots: List<FlowerColor>,
    val moves: Int,
    val extraBufferAdded: Boolean,
    val bloomComboCount: Int,
)

data class HintSubChainMove(
    val fromRibbon: Int,
    val fromIndex: Int,
    val toRibbon: Int,
)

data class PuzzleLevel(
    val levelNumber: Int,
    val isDaily: Boolean,
    val dailyDateKey: String?,
    val allTargetColors: List<FlowerColor>,
    val initialActiveRibbons: List<RibbonSlot>,
    val queuedPots: List<RibbonSlot>,
    val totalTargetPots: Int,
    val keyPotColors: Set<FlowerColor>,
)

/**
 * Validates picking up the tail sub-chain starting at [startIndex] on [ribbon].
 * Returns true if the index is valid and NO flower in the tail is vine-locked.
 */
fun canPickupSubChain(ribbon: RibbonSlot, startIndex: Int): Boolean {
    if (startIndex !in ribbon.flowers.indices) return false
    val tail = ribbon.flowers.subList(startIndex, ribbon.flowers.size)
    return tail.none { it.isLocked }
}

/**
 * Exact Spider-Solitaire Sub-Chain Drop Validation:
 * - Let draggedTopColor = subChain.first().color
 * - Empty ribbon: ALWAYS valid for any sub-chain (length 1..6), White Buffer or Colored Target.
 * - Non-empty ribbon: Valid ONLY if:
 *     1. target.flowers.last().color == draggedTopColor
 *     2. target.flowers.size + subChain.size <= 6
 */
fun validateSubChainDrop(
    ribbons: List<RibbonSlot>,
    fromRibbonIndex: Int,
    startIndex: Int,
    toRibbonIndex: Int,
): DropValidationResult {
    if (fromRibbonIndex == toRibbonIndex) return DropValidationResult.SAME_RIBBON
    if (fromRibbonIndex !in ribbons.indices || toRibbonIndex !in ribbons.indices) {
        return DropValidationResult.COLOR_MISMATCH
    }
    val source = ribbons[fromRibbonIndex]
    val target = ribbons[toRibbonIndex]
    if (!canPickupSubChain(source, startIndex)) return DropValidationResult.LOCKED

    val subChain = source.flowers.subList(startIndex, source.flowers.size)
    if (subChain.isEmpty()) return DropValidationResult.COLOR_MISMATCH

    // Empty ribbon ALWAYS accepts any sub-chain of length 1..6
    if (target.isEmpty) {
        return if (subChain.size <= RIBBON_CAPACITY) DropValidationResult.VALID
        else DropValidationResult.CAPACITY_EXCEEDED
    }

    val draggedTopColor = subChain.first().color
    val targetBottomColor = target.flowers.last().color
    if (targetBottomColor != draggedTopColor) return DropValidationResult.COLOR_MISMATCH
    if (target.flowers.size + subChain.size > RIBBON_CAPACITY) {
        return DropValidationResult.CAPACITY_EXCEEDED
    }
    return DropValidationResult.VALID
}

fun getValidDropTargets(
    ribbons: List<RibbonSlot>,
    fromRibbonIndex: Int,
    startIndex: Int,
): Set<Int> {
    val result = mutableSetOf<Int>()
    for (to in ribbons.indices) {
        if (validateSubChainDrop(ribbons, fromRibbonIndex, startIndex, to) == DropValidationResult.VALID) {
            result.add(to)
        }
    }
    return result
}

fun hasAnyValidSubChainMove(ribbons: List<RibbonSlot>): Boolean {
    for (from in ribbons.indices) {
        val r = ribbons[from]
        for (idx in r.flowers.indices) {
            if (!canPickupSubChain(r, idx)) continue
            for (to in ribbons.indices) {
                if (validateSubChainDrop(ribbons, from, idx, to) == DropValidationResult.VALID) {
                    return true
                }
            }
        }
    }
    return false
}

fun fullBloomBannerText(comboCount: Int): String = when (comboCount) {
    1 -> "Full Bloom"
    2 -> "Nice!"
    3 -> "Great!"
    4 -> "Excellent!"
    else -> "Amazing!"
}
