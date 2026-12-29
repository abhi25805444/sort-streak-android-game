package com.example.game.solver

import com.example.game.model.DropValidationResult
import com.example.game.model.FlowerColor
import com.example.game.model.HintSubChainMove
import com.example.game.model.PotKind
import com.example.game.model.RIBBON_CAPACITY
import com.example.game.model.RibbonSlot
import com.example.game.model.canPickupSubChain
import com.example.game.model.validateSubChainDrop

/**
 * Smart Spider-Solitaire sub-chain hint engine for CAPACITY = 6 ribbons.
 * Evaluates all legal tail sub-chain transfers (including mixed-color tails)
 * and selects the move with highest tactical value toward blooming target pots.
 */
object AStarSolver {

    fun findBestHint(ribbons: List<RibbonSlot>): HintSubChainMove? {
        var bestMove: HintSubChainMove? = null
        var bestScore = Int.MIN_VALUE

        for (from in ribbons.indices) {
            val src = ribbons[from]
            if (src.isEmpty) continue

            // Consider picking up any valid tail starting at startIndex
            for (startIndex in src.flowers.indices) {
                if (!canPickupSubChain(src, startIndex)) continue

                val subChain = src.flowers.subList(startIndex, src.flowers.size)
                val headColor = subChain.first().color
                val isFullSubMatching = subChain.all { it.color == headColor }
                val prevMatchesHead = startIndex > 0 && src.flowers[startIndex - 1].color == headColor

                // Skip splitting a pure matching target-pot foundation unnecessarily
                if (startIndex == 0 && src.kind == PotKind.COLORED_TARGET &&
                    src.targetColor == headColor && isFullSubMatching
                ) {
                    continue
                }

                for (to in ribbons.indices) {
                    if (validateSubChainDrop(ribbons, from, startIndex, to) != DropValidationResult.VALID) {
                        continue
                    }
                    val dst = ribbons[to]

                    // Skip pointless move of a clean foundation into an empty buffer
                    if (dst.isEmpty && startIndex == 0 && isFullSubMatching && src.isWhiteBuffer) {
                        continue
                    }
                    // Skip moving a flower from a colored pot's pure head matching its own targetColor onto an empty ribbon
                    if (dst.isEmpty && startIndex == 0 && src.kind == PotKind.COLORED_TARGET &&
                        src.flowers.first().color == src.targetColor && isFullSubMatching
                    ) {
                        continue
                    }

                    val score = scoreMove(
                        src = src,
                        dst = dst,
                        startIndex = startIndex,
                        subChain = subChain.map { it.color },
                        headColor = headColor,
                        prevMatchesHead = prevMatchesHead,
                        ribbons = ribbons,
                    )

                    if (score > bestScore) {
                        bestScore = score
                        bestMove = HintSubChainMove(
                            fromRibbon = from,
                            fromIndex = startIndex,
                            toRibbon = to,
                        )
                    }
                }
            }
        }
        return bestMove
    }

    /**
     * Counts distinct legal non-looping, productive (positive-score) sub-chain moves.
     * Used by the one-time smart Buffer guide to detect genuinely tight boards.
     */
    fun countProductiveMoves(ribbons: List<RibbonSlot>): Int {
        var count = 0
        for (from in ribbons.indices) {
            val src = ribbons[from]
            if (src.isEmpty) continue
            for (startIndex in src.flowers.indices) {
                if (!canPickupSubChain(src, startIndex)) continue
                val subChain = src.flowers.subList(startIndex, src.flowers.size)
                val headColor = subChain.first().color
                val isFullSubMatching = subChain.all { it.color == headColor }
                val prevMatchesHead = startIndex > 0 && src.flowers[startIndex - 1].color == headColor
                if (startIndex == 0 && src.kind == PotKind.COLORED_TARGET &&
                    src.targetColor == headColor && isFullSubMatching
                ) {
                    continue
                }
                for (to in ribbons.indices) {
                    if (validateSubChainDrop(ribbons, from, startIndex, to) != DropValidationResult.VALID) {
                        continue
                    }
                    val dst = ribbons[to]
                    if (dst.isEmpty && startIndex == 0 && isFullSubMatching && src.isWhiteBuffer) continue
                    if (dst.isEmpty && startIndex == 0 && src.kind == PotKind.COLORED_TARGET &&
                        src.flowers.first().color == src.targetColor && isFullSubMatching
                    ) continue
                    val score = scoreMove(
                        src = src,
                        dst = dst,
                        startIndex = startIndex,
                        subChain = subChain.map { it.color },
                        headColor = headColor,
                        prevMatchesHead = prevMatchesHead,
                        ribbons = ribbons,
                    )
                    if (score > 0) count++
                }
            }
        }
        return count
    }

    private fun scoreMove(
        src: RibbonSlot,
        dst: RibbonSlot,
        startIndex: Int,
        subChain: List<FlowerColor>,
        headColor: FlowerColor,
        prevMatchesHead: Boolean,
        ribbons: List<RibbonSlot>,
    ): Int {
        var score = 0
        val newDstSize = dst.flowers.size + subChain.size
        val matchingHeadCount = subChain.takeWhile { it == headColor }.size

        // 1. HUGE priority: completes a Full Bloom on a Colored Target Pot!
        if (dst.kind == PotKind.COLORED_TARGET && dst.targetColor == headColor && newDstSize == RIBBON_CAPACITY) {
            val allMatchTarget = dst.flowers.all { it.color == headColor } &&
                subChain.all { it == headColor }
            if (allMatchTarget) return 10000
        }

        // 2. Strongly reward placing matching flowers directly into their designated Colored Target Pot
        if (dst.kind == PotKind.COLORED_TARGET && dst.targetColor == headColor) {
            if (dst.isEmpty || dst.flowers.all { it.color == headColor }) {
                score += 220 + matchingHeadCount * 55
                if (subChain.all { it == headColor }) score += 80
            } else {
                score += 40
            }
        }

        // 3. Reward connecting onto same color anywhere (classic Spider stacking)
        if (dst.flowers.isNotEmpty() && dst.flowers.last().color == headColor) {
            score += 95 + matchingHeadCount * 28
            // Extra bonus if we connect onto a clean same-color run
            if (dst.flowers.distinct().size == 1) score += 45
        }

        // 4. Reward exposing a buried flower matching src's target pot color or uncovering a mystery flower
        if (startIndex > 0) {
            val exposed = src.flowers[startIndex - 1]
            if (exposed.isMystery) score += 65
            if (src.kind == PotKind.COLORED_TARGET && exposed.color == src.targetColor) score += 85
            if (ribbons.any { it.kind == PotKind.COLORED_TARGET && it.targetColor == exposed.color && it.isEmpty }) {
                score += 70
            }
        } else if (src.kind == PotKind.COLORED_TARGET && src.targetColor != headColor) {
            // Freeing a wrong-colored flower out of a target pot onto an empty buffer
            score += 90
        }

        // 5. Reward using an empty White Buffer strategically (avoid wasting empty slots for 1-flower sideways hops)
        if (dst.isEmpty) {
            if (dst.isWhiteBuffer) {
                score += if (startIndex > 0 && !prevMatchesHead) 45 else -15
            } else {
                // Dropping non-matching head color onto an empty target pot is less ideal than matching it
                score += if (dst.targetColor == headColor) 160 else -25
            }
        }

        // 6. Discourage breaking an already-matching adjacent pair unless completing a target pot
        if (prevMatchesHead) {
            score -= 110
        }

        // 7. Discourage dumping a mixed-color tail directly onto a pure matching target foundation
        if (dst.kind == PotKind.COLORED_TARGET && dst.targetColor == headColor &&
            dst.flowers.all { it.color == headColor } && subChain.any { it != headColor }
        ) {
            score -= 35
        }

        // 8. Slight preference for shorter clean chains when scores tie
        score += (if (subChain.all { it == headColor }) 18 else 0)
        return score
    }
}
