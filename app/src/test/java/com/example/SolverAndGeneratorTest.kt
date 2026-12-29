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
import com.example.game.ui.tutorialSpecForStep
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
                Flower(3, FlowerColor.YELLOW),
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
                Flower(8, FlowerColor.PINK),
            ),
        )
        val greenTarget = RibbonSlot(
            4,
            PotKind.COLORED_TARGET,
            FlowerColor.GREEN,
            listOf(Flower(9, FlowerColor.GREEN)),
        )
        val ribbons = listOf(whiteBuffer, mixedSource, pinkTarget, greenTarget)

        assertEquals(DropValidationResult.VALID, validateSubChainDrop(ribbons, 1, 1, 0))
        assertEquals(DropValidationResult.CAPACITY_EXCEEDED, validateSubChainDrop(ribbons, 1, 1, 2))
        assertEquals(DropValidationResult.COLOR_MISMATCH, validateSubChainDrop(ribbons, 1, 1, 3))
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
    fun levelOneExactTutorialBoardAndChoreographySucceed() {
        val lvl1 = LevelGenerator.generateLevel(1)
        assertEquals(4, lvl1.totalTargetPots)
        assertEquals(0, lvl1.queuedPots.size)
        assertEquals(5, lvl1.initialActiveRibbons.size)
        assertTrue(lvl1.initialActiveRibbons[0].isWhiteBuffer)
        assertTrue(lvl1.initialActiveRibbons[0].isEmpty)

        // Play all 4 guided moves step by step
        val board = lvl1.initialActiveRibbons.toMutableList()

        // Step 0: Red Pot (1) idx 3 -> White Buffer (0)
        val s0 = tutorialSpecForStep(0)!!
        assertEquals(DropValidationResult.VALID, validateSubChainDrop(board, s0.sourceCol, s0.startIndex, s0.targetCol))
        applyMove(board, s0.sourceCol, s0.startIndex, s0.targetCol)

        // Step 1: Blue Pot (2) idx 3 -> White Buffer (0)
        val s1 = tutorialSpecForStep(1)!!
        assertEquals(DropValidationResult.VALID, validateSubChainDrop(board, s1.sourceCol, s1.startIndex, s1.targetCol))
        applyMove(board, s1.sourceCol, s1.startIndex, s1.targetCol)

        // Step 2: Red Pot (1) idx 0 -> Blue Pot (2) -> triggers Full Bloom on Blue Pot!
        val s2 = tutorialSpecForStep(2)!!
        assertEquals(DropValidationResult.VALID, validateSubChainDrop(board, s2.sourceCol, s2.startIndex, s2.targetCol))
        applyMove(board, s2.sourceCol, s2.startIndex, s2.targetCol)
        assertTrue("Blue Pot must reach Full Bloom at Step 2", board[2].isFullBloom())
        board.removeAt(2) // Simulate bloom clearing & re-centering pots left

        // Step 3: Yellow Pot (now col 2) idx 0 -> empty Red Pot (col 1)
        val s3 = tutorialSpecForStep(3)!!
        assertEquals(FlowerColor.YELLOW, board[s3.sourceCol].targetColor)
        assertEquals(FlowerColor.RED, board[s3.targetCol].targetColor)
        assertEquals(DropValidationResult.VALID, validateSubChainDrop(board, s3.sourceCol, s3.startIndex, s3.targetCol))
    }

    private fun applyMove(board: MutableList<RibbonSlot>, from: Int, startIdx: Int, to: Int) {
        val src = board[from]
        val dst = board[to]
        val moving = src.flowers.subList(startIdx, src.flowers.size)
        board[from] = src.copy(flowers = src.flowers.subList(0, startIdx))
        board[to] = dst.copy(flowers = dst.flowers + moving)
    }

    @Test
    fun generatedLevelsFollowProgressionTableAndExactInvariants() {
        val expectedTargets = mapOf(
            1 to (4 to 0),
            2 to (3 to 0),
            3 to (4 to 0),
            4 to (5 to 0),
            5 to (6 to 1),
            6 to (6 to 1),
            7 to (7 to 2),
            8 to (7 to 2),
            9 to (8 to 3),
            10 to (8 to 3),
        )

        for (lvl in 1..15) {
            val puzzle = LevelGenerator.generateLevel(lvl)
            expectedTargets[lvl]?.let { (total, queued) ->
                assertEquals("Level $lvl total targets", total, puzzle.totalTargetPots)
                assertEquals("Level $lvl queued pots", queued, puzzle.queuedPots.size)
            }
            if (lvl >= 11) {
                assertTrue("Level $lvl should have 9+ targets", puzzle.totalTargetPots >= 9)
                assertTrue("Level $lvl should have 4+ queued pots", puzzle.queuedPots.size >= 4)
                assertTrue(
                    "Level $lvl (9+ colors) should include an overflow White Buffer Pot late in queue",
                    puzzle.queuedPots.any { it.isWhiteBuffer && it.isEmpty }
                )
            }

            // White Buffer starts empty on shelf
            assertTrue("Level $lvl slot 0 must be empty White Buffer", puzzle.initialActiveRibbons[0].isWhiteBuffer && puzzle.initialActiveRibbons[0].isEmpty)

            // Every pot / ribbon obeys capacity 6 and NO pot starts already completed
            val allSlots = puzzle.initialActiveRibbons + puzzle.queuedPots
            allSlots.forEach { slot ->
                assertTrue("Level $lvl ribbon size <= 6", slot.flowers.size <= RIBBON_CAPACITY)
                if (slot.kind == PotKind.COLORED_TARGET) {
                    assertFalse("Level $lvl pot must not start full bloom", slot.isFullBloom())
                    assertTrue("Level $lvl colored pot must not start pure", slot.flowers.map { it.color }.distinct().size > 1)
                }
            }

            // Exact count invariant: 6 * occurrences per color across initial + queue
            val allFlowers = allSlots.flatMap { it.flowers }
            val actualCounts = allFlowers.groupingBy { it.color }.eachCount()
            val expectedPotCounts = puzzle.allTargetColors.groupingBy { it }.eachCount()
            assertEquals("Level $lvl total flower count == 6 * targets", puzzle.totalTargetPots * RIBBON_CAPACITY, allFlowers.size)
            expectedPotCounts.forEach { (color, potCount) ->
                assertEquals("Level $lvl color $color exact count", potCount * RIBBON_CAPACITY, actualCounts[color])
            }
            assertNotNull("Level $lvl must expose a valid Spider sub-chain hint", AStarSolver.findBestHint(puzzle.initialActiveRibbons))

            // Verify at least 2 immediate productive opening moves
            var validOpeningMoves = 0
            for (srcIdx in puzzle.initialActiveRibbons.indices) {
                val src = puzzle.initialActiveRibbons[srcIdx]
                if (src.isEmpty) continue
                for (fIdx in src.flowers.indices) {
                    if (src.flowers[fIdx].isLocked) continue
                    for (dstIdx in puzzle.initialActiveRibbons.indices) {
                        if (dstIdx != srcIdx && validateSubChainDrop(puzzle.initialActiveRibbons, srcIdx, fIdx, dstIdx) == DropValidationResult.VALID) {
                            validOpeningMoves++
                        }
                    }
                }
            }
            assertTrue("Level $lvl must have >= 2 valid opening moves", validOpeningMoves >= 2)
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
