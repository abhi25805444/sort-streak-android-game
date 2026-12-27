package com.example

import com.example.game.generator.LevelGenerator
import com.example.game.model.Flower
import com.example.game.model.FlowerColor
import com.example.game.model.RopeState
import com.example.game.model.calculateStars
import com.example.game.model.isMoveValid
import com.example.game.solver.AStarSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverAndGeneratorTest {

    @Test
    fun levelOneSolvesInExactlyFiveMoves() {
        val level1 = LevelGenerator.generateLevel(1)
        assertEquals(3, level1.colors.size)
        assertEquals(4, level1.initialRopes.size)
        assertEquals(5, level1.parMoves)
        assertEquals(0, level1.mysteryCount)
        assertEquals(0, level1.lockCount)

        val solution = AStarSolver.solve(level1.initialRopes, maxNodes = 10000, heuristicWeight = 1.0f)
        assertNotNull("Level 1 must be solvable", solution)
        assertEquals("Level 1 optimal moves should be 5", 5, solution!!.size)
    }

    @Test
    fun levelsOneThroughTenAndDailyAreSolvable() {
        for (lvl in 1..10) {
            val puzzle = LevelGenerator.generateLevel(lvl)
            val sol = AStarSolver.solve(puzzle.initialRopes, maxNodes = 40000, heuristicWeight = 2.0f)
            assertNotNull("Level $lvl must have a valid A* solution", sol)
            assertTrue("Level $lvl solution must be non-empty", sol!!.isNotEmpty())
        }
        val daily = LevelGenerator.generateDailyLevel("2026-12-27")
        val dailySol = AStarSolver.solve(daily.initialRopes, maxNodes = 40000, heuristicWeight = 2.0f)
        assertNotNull("Daily puzzle must have a valid A* solution", dailySol)
    }

    @Test
    fun lockedFlowerCannotBeMoved() {
        val ropes = listOf(
            RopeState(listOf(Flower(1, FlowerColor.GOLD, lockKeyColor = FlowerColor.CORAL))),
            RopeState(emptyList()),
        )
        assertFalse(isMoveValid(ropes, 0, 1))
    }

    @Test
    fun starRatingFollowsParBudget() {
        assertEquals(3, calculateStars(moves = 10, parMoves = 10))
        assertEquals(3, calculateStars(moves = 8, parMoves = 10))
        assertEquals(2, calculateStars(moves = 11, parMoves = 10))
        assertEquals(2, calculateStars(moves = 14, parMoves = 10))
        assertEquals(1, calculateStars(moves = 15, parMoves = 10))
    }
}
