package com.example

import com.example.game.generator.LevelGenerator
import com.example.game.model.DropValidationResult
import com.example.game.model.Flower
import com.example.game.model.FlowerColor
import com.example.game.model.PotKind
import com.example.game.model.RIBBON_CAPACITY
import com.example.game.model.RibbonSlot
import com.example.game.model.fullBloomBannerText
import com.example.game.model.validateSubChainDrop
import com.example.game.solver.AStarSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverAndGeneratorTest {

    @Test
    fun allEightFlowerSpeciesAreDefined() {
        assertEquals(8, FlowerColor.entries.size)
        assertEquals(6, RIBBON_CAPACITY)
    }

    @Test
    fun mixedSubChainDropValidationEnforcesSpiderRules() {
        val whiteBuffer = RibbonSlot(1, PotKind.WHITE_BUFFER, null, emptyList())
        val mixedSource = RibbonSlot(
            2,
            PotKind.COLORED_TARGET,
            FlowerColor.PINK,
            listOf(
                Flower(1, FlowerColor.LIGHT_BLUE),
                Flower(2, FlowerColor.PINK),
                Flower(3, FlowerColor.YELLOW), // mixed tail starting at index 1 has head PINK!
            ),
        )
        val pinkTarget = RibbonSlot(
            3,
            PotKind.COLORED_TARGET,
            FlowerColor.PINK,
            listOf(
                Flower(4, FlowerColor.PINK),
                Flower(5, FlowerColor.PINK),
                Flower(6, FlowerColor.PINK),
                Flower(7, FlowerColor.PINK),
                Flower(8, FlowerColor.PINK), // size = 5 -> adding 2 exceeds capacity 6!
            ),
        )
        val greenTarget = RibbonSlot(
            4,
            PotKind.COLORED_TARGET,
            FlowerColor.GREEN,
            listOf(Flower(9, FlowerColor.GREEN)),
        )
        val ribbons = listOf(whiteBuffer, mixedSource, pinkTarget, greenTarget)

        // Dropping mixed sub-chain [PINK, YELLOW] onto EMPTY White Buffer is ALWAYS valid
        assertEquals(DropValidationResult.VALID, validateSubChainDrop(ribbons, 1, 1, 0))
        // Dropping [PINK, YELLOW] onto PINK ribbon with size 5 -> 5 + 2 = 7 > 6 -> CAPACITY_EXCEEDED
        assertEquals(DropValidationResult.CAPACITY_EXCEEDED, validateSubChainDrop(ribbons, 1, 1, 2))
        // Dropping [PINK, YELLOW] onto GREEN bottom -> COLOR_MISMATCH
        assertEquals(DropValidationResult.COLOR_MISMATCH, validateSubChainDrop(ribbons, 1, 1, 3))
        // Dropping single [YELLOW] onto empty White Buffer -> VALID
        assertEquals(DropValidationResult.VALID, validateSubChainDrop(ribbons, 1, 2, 0))
    }

    @Test
    fun whiteBufferNeverTriggersFullBloomEvenWithSixMatching() {
        val sixPink = List(6) { i -> Flower(i.toLong(), FlowerColor.PINK) }
        val buffer = RibbonSlot(1, PotKind.WHITE_BUFFER, null, sixPink)
        val target = RibbonSlot(2, PotKind.COLORED_TARGET, FlowerColor.PINK, sixPink)
        val wrongTarget = RibbonSlot(3, PotKind.COLORED_TARGET, FlowerColor.YELLOW, sixPink)

        assertFalse(buffer.isFullBloom())
        assertTrue(target.isFullBloom())
        assertFalse(wrongTarget.isFullBloom())
    }

    @Test
    fun generatedLevelsHaveExactSixFlowersPerColorAndInitialHint() {
        for (lvl in 1..10) {
            val puzzle = LevelGenerator.generateLevel(lvl)
            val allFlowers = (puzzle.initialActiveRibbons + puzzle.queuedPots).flatMap { it.flowers }
            val counts = allFlowers.groupingBy { it.color }.eachCount()

            puzzle.allTargetColors.forEach { color ->
                assertEquals("Level $lvl color $color must appear exactly 6 times", 6, counts[color])
            }
            assertEquals(puzzle.allTargetColors.size, puzzle.totalTargetPots)
            assertNotNull("Level $lvl must expose a valid Spider sub-chain hint", AStarSolver.findBestHint(puzzle.initialActiveRibbons))
        }
    }

    @Test
    fun escalatingFullBloomBannersMatchSpec() {
        assertEquals("Full Bloom", fullBloomBannerText(1))
        assertEquals("Nice!", fullBloomBannerText(2))
        assertEquals("Great!", fullBloomBannerText(3))
        assertEquals("Excellent!", fullBloomBannerText(4))
        assertEquals("Amazing!", fullBloomBannerText(5))
    }
}
