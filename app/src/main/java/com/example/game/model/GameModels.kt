package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BerryCenter
import com.example.ui.theme.BerryDark
import com.example.ui.theme.BerryLight
import com.example.ui.theme.BerryMid
import com.example.ui.theme.CoralCenter
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralLight
import com.example.ui.theme.CoralMid
import com.example.ui.theme.GoldFlowerCenter
import com.example.ui.theme.GoldFlowerDark
import com.example.ui.theme.GoldFlowerLight
import com.example.ui.theme.GoldFlowerMid
import com.example.ui.theme.LilacCenter
import com.example.ui.theme.LilacDark
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacMid
import com.example.ui.theme.MintCenter
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintLight
import com.example.ui.theme.MintMid
import com.example.ui.theme.SkyCenter
import com.example.ui.theme.SkyDark
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyMid

const val ROPE_CAPACITY = 5
const val MAX_UNDOS_PER_LEVEL = 5
const val MAX_EXTRA_ROPES = 1

enum class GameTab {
    LEVEL,
    DAILY,
}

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
    CORAL(
        displayName = "Coral Rose",
        lightColor = CoralLight,
        midColor = CoralMid,
        darkColor = CoralDark,
        centerColor = CoralCenter,
        potHighlight = Color(0xFFF39C94),
        potBase = Color(0xFFD9645B),
        potShadow = Color(0xFFA23E38),
    ),
    GOLD(
        displayName = "Marigold",
        lightColor = GoldFlowerLight,
        midColor = GoldFlowerMid,
        darkColor = GoldFlowerDark,
        centerColor = GoldFlowerCenter,
        potHighlight = Color(0xFFF8D87A),
        potBase = Color(0xFFDBA032),
        potShadow = Color(0xFF9F6A14),
    ),
    SKY(
        displayName = "Bluebell",
        lightColor = SkyLight,
        midColor = SkyMid,
        darkColor = SkyDark,
        centerColor = SkyCenter,
        potHighlight = Color(0xFF8CC9F3),
        potBase = Color(0xFF4291CF),
        potShadow = Color(0xFF235F95),
    ),
    LILAC(
        displayName = "Tulip",
        lightColor = LilacLight,
        midColor = LilacMid,
        darkColor = LilacDark,
        centerColor = LilacCenter,
        potHighlight = Color(0xFFCBB1F7),
        potBase = Color(0xFF8C62CA),
        potShadow = Color(0xFF5D3A94),
    ),
    MINT(
        displayName = "Clover",
        lightColor = MintLight,
        midColor = MintMid,
        darkColor = MintDark,
        centerColor = MintCenter,
        potHighlight = Color(0xFF84D6B2),
        potBase = Color(0xFF3A9D73),
        potShadow = Color(0xFF216A4B),
    ),
    BERRY(
        displayName = "Hibiscus",
        lightColor = BerryLight,
        midColor = BerryMid,
        darkColor = BerryDark,
        centerColor = BerryCenter,
        potHighlight = Color(0xFFF197C0),
        potBase = Color(0xFFC8548B),
        potShadow = Color(0xFF8C2D5B),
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

data class RopeState(
    val flowers: List<Flower> = emptyList(),
) {
    val isEmpty: Boolean get() = flowers.isEmpty()
    val isFull: Boolean get() = flowers.size >= ROPE_CAPACITY
    val bottomFlower: Flower? get() = flowers.lastOrNull()

    fun isReadyToHarvest(): Boolean {
        if (flowers.size != ROPE_CAPACITY) return false
        val firstColor = flowers.first().color
        return flowers.all { it.color == firstColor && !it.isLocked }
    }
}

data class PotState(
    val color: FlowerColor,
    val isBloomed: Boolean = false,
    val isKeyPot: Boolean = false,
)

data class BoardSnapshot(
    val ropes: List<RopeState>,
    val pots: List<PotState>,
    val moves: Int,
    val extraRopeAdded: Boolean,
)

data class HintMove(
    val fromRope: Int,
    val toRope: Int,
)

data class PuzzleLevel(
    val levelNumber: Int,
    val isDaily: Boolean,
    val dailyDateKey: String?,
    val colors: List<FlowerColor>,
    val initialRopes: List<RopeState>,
    val parMoves: Int,
    val keyPotColors: Set<FlowerColor>,
    val mysteryCount: Int,
    val lockCount: Int,
)

fun calculateStars(moves: Int, parMoves: Int): Int = when {
    moves <= parMoves -> 3
    moves <= parMoves + 4 -> 2
    else -> 1
}

/**
 * Validates whether the bottom-most flower on [fromIndex] can legally move to [toIndex].
 */
fun isMoveValid(ropes: List<RopeState>, fromIndex: Int, toIndex: Int): Boolean {
    if (fromIndex == toIndex) return false
    if (fromIndex !in ropes.indices || toIndex !in ropes.indices) return false
    val source = ropes[fromIndex]
    val dest = ropes[toIndex]
    val moving = source.bottomFlower ?: return false
    if (moving.isLocked) return false
    if (dest.isFull) return false
    val destBottom = dest.bottomFlower
    return destBottom == null || destBottom.color == moving.color
}

fun getValidDestinations(ropes: List<RopeState>, fromIndex: Int): Set<Int> {
    if (fromIndex !in ropes.indices) return emptySet()
    val result = mutableSetOf<Int>()
    for (to in ropes.indices) {
        if (isMoveValid(ropes, fromIndex, to)) {
            result.add(to)
        }
    }
    return result
}

fun hasAnyValidMove(ropes: List<RopeState>): Boolean {
    for (from in ropes.indices) {
        val source = ropes[from].bottomFlower ?: continue
        if (source.isLocked) continue
        for (to in ropes.indices) {
            if (isMoveValid(ropes, from, to)) return true
        }
    }
    return false
}
