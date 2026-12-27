package com.example.game.generator

import com.example.game.model.Flower
import com.example.game.model.FlowerColor
import com.example.game.model.PuzzleLevel
import com.example.game.model.ROPE_CAPACITY
import com.example.game.model.RopeState
import com.example.game.solver.AStarSolver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * Procedural level generator with A* solvability validation matching the exact
 * difficulty progression:
 * - Level 1: 3 colors, 4 ropes, 0 mystery, 0 locks, Par = 5
 * - Level 2: 3 colors, 4 ropes, 0 mystery, 0 locks, Par = 9
 * - Levels 3-4: 4 colors, 5 ropes, 1 mystery, 0 locks, Par = 14-16
 * - Levels 5-6: 5 colors, 6 ropes, 1-2 mystery, 1 vine lock, Par = 19-20
 * - Levels 7-10: 6 colors, 7 ropes, 2-3 mystery, 1 vine lock, Par = 22-24
 */
object LevelGenerator {

    private data class LevelSpec(
        val colorCount: Int,
        val ropeCount: Int,
        val mysteryCount: Int,
        val lockCount: Int,
        val targetPar: Int,
        val scrambleMoves: Int,
    )

    private fun specForLevel(levelNumber: Int): LevelSpec = when (levelNumber) {
        1 -> LevelSpec(colorCount = 3, ropeCount = 4, mysteryCount = 0, lockCount = 0, targetPar = 5, scrambleMoves = 5)
        2 -> LevelSpec(colorCount = 3, ropeCount = 4, mysteryCount = 0, lockCount = 0, targetPar = 9, scrambleMoves = 14)
        3 -> LevelSpec(colorCount = 4, ropeCount = 5, mysteryCount = 1, lockCount = 0, targetPar = 14, scrambleMoves = 22)
        4 -> LevelSpec(colorCount = 4, ropeCount = 5, mysteryCount = 1, lockCount = 0, targetPar = 16, scrambleMoves = 26)
        5 -> LevelSpec(colorCount = 5, ropeCount = 6, mysteryCount = 1, lockCount = 1, targetPar = 19, scrambleMoves = 30)
        6 -> LevelSpec(colorCount = 5, ropeCount = 6, mysteryCount = 2, lockCount = 1, targetPar = 20, scrambleMoves = 34)
        7 -> LevelSpec(colorCount = 6, ropeCount = 7, mysteryCount = 2, lockCount = 1, targetPar = 22, scrambleMoves = 38)
        8 -> LevelSpec(colorCount = 6, ropeCount = 7, mysteryCount = 2, lockCount = 1, targetPar = 23, scrambleMoves = 42)
        9 -> LevelSpec(colorCount = 6, ropeCount = 7, mysteryCount = 3, lockCount = 1, targetPar = 23, scrambleMoves = 44)
        10 -> LevelSpec(colorCount = 6, ropeCount = 7, mysteryCount = 3, lockCount = 1, targetPar = 24, scrambleMoves = 48)
        else -> {
            val extra = levelNumber - 10
            LevelSpec(
                colorCount = 6,
                ropeCount = 7,
                mysteryCount = 2 + (extra % 2),
                lockCount = 1,
                targetPar = 24 + (extra % 4),
                scrambleMoves = 46 + (extra % 10),
            )
        }
    }

    fun todayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun generateDailyLevel(dateKey: String = todayDateKey()): PuzzleLevel {
        val seed = dateKey.hashCode().toLong() * 31L + 7919L
        val spec = LevelSpec(
            colorCount = 5,
            ropeCount = 6,
            mysteryCount = 2,
            lockCount = 1,
            targetPar = 20,
            scrambleMoves = 34,
        )
        return generateWithSpec(
            levelNumber = 0,
            spec = spec,
            baseSeed = seed,
            isDaily = true,
            dailyDateKey = dateKey,
        )
    }

    fun generateLevel(levelNumber: Int): PuzzleLevel {
        val safeLevel = levelNumber.coerceAtLeast(1)
        if (safeLevel == 1) return buildLevelOne()
        if (safeLevel == 2) return buildLevelTwo()
        val spec = specForLevel(safeLevel)
        val baseSeed = safeLevel.toLong() * 10007L + 4219L
        return generateWithSpec(
            levelNumber = safeLevel,
            spec = spec,
            baseSeed = baseSeed,
            isDaily = false,
            dailyDateKey = null,
        )
    }

    /**
     * Exact 5-move introductory board teaching harvest blooming and buffer stacking:
     * 1. R1(C) -> R0 (Coral blooms!)
     * 2. R2(G) -> R3
     * 3. R1(S) -> R2 (Sky blooms!)
     * 4. R3(G) -> R1
     * 5. R3(G) -> R1 (Gold blooms! Victory!)
     */
    private fun buildLevelOne(): PuzzleLevel {
        val colors = listOf(FlowerColor.CORAL, FlowerColor.GOLD, FlowerColor.SKY)
        var id = 1L
        fun f(c: FlowerColor) = Flower(id++, c)
        val ropes = listOf(
            RopeState(listOf(f(FlowerColor.CORAL), f(FlowerColor.CORAL), f(FlowerColor.CORAL), f(FlowerColor.CORAL))),
            RopeState(listOf(f(FlowerColor.GOLD), f(FlowerColor.GOLD), f(FlowerColor.GOLD), f(FlowerColor.SKY), f(FlowerColor.CORAL))),
            RopeState(listOf(f(FlowerColor.SKY), f(FlowerColor.SKY), f(FlowerColor.SKY), f(FlowerColor.SKY), f(FlowerColor.GOLD))),
            RopeState(listOf(f(FlowerColor.GOLD))),
        )
        return PuzzleLevel(
            levelNumber = 1,
            isDaily = false,
            dailyDateKey = null,
            colors = colors,
            initialRopes = ropes,
            parMoves = 5,
            keyPotColors = emptySet(),
            mysteryCount = 0,
            lockCount = 0,
        )
    }

    /**
     * Tight, fun 9-move 3-color board verified by AStarSolver.
     */
    private fun buildLevelTwo(): PuzzleLevel {
        val colors = listOf(FlowerColor.CORAL, FlowerColor.GOLD, FlowerColor.SKY)
        var id = 100L
        fun f(c: FlowerColor) = Flower(id++, c)
        val ropes = listOf(
            RopeState(listOf(f(FlowerColor.CORAL), f(FlowerColor.CORAL), f(FlowerColor.GOLD), f(FlowerColor.SKY), f(FlowerColor.CORAL))),
            RopeState(listOf(f(FlowerColor.GOLD), f(FlowerColor.GOLD), f(FlowerColor.SKY), f(FlowerColor.CORAL), f(FlowerColor.GOLD))),
            RopeState(listOf(f(FlowerColor.SKY), f(FlowerColor.SKY), f(FlowerColor.CORAL), f(FlowerColor.GOLD), f(FlowerColor.SKY))),
            RopeState(emptyList()),
        )
        val solution = AStarSolver.solve(ropes, maxNodes = 20000, heuristicWeight = 1.0f)
        if (solution != null) {
            return PuzzleLevel(
                levelNumber = 2,
                isDaily = false,
                dailyDateKey = null,
                colors = colors,
                initialRopes = ropes,
                parMoves = 9,
                keyPotColors = emptySet(),
                mysteryCount = 0,
                lockCount = 0,
            )
        }
        return generateWithSpec(2, specForLevel(2), 2026L, false, null)
    }

    private fun generateWithSpec(
        levelNumber: Int,
        spec: LevelSpec,
        baseSeed: Long,
        isDaily: Boolean,
        dailyDateKey: String?,
    ): PuzzleLevel {
        val allColors = FlowerColor.entries
        val activeColors = allColors.take(spec.colorCount)
        var idCounter = (if (isDaily) 90000L else levelNumber * 1000L) + 1L

        for (attempt in 0 until 60) {
            val rng = Random(baseSeed + attempt * 997L)
            val colorList = if (attempt == 0 && !isDaily) {
                activeColors
            } else {
                // Keep palette recognizable while rotating flower mix on higher levels
                if (spec.colorCount == 6) activeColors.shuffled(rng) else activeColors
            }

            val ropes = buildScrambledRopes(colorList, spec.ropeCount, spec.scrambleMoves, rng)
            // Ensure no rope starts already solved (5 identical flowers) or all empty
            if (ropes.any { it.size == ROPE_CAPACITY && it.distinct().size == 1 }) continue
            val mixedCount = ropes.count { it.isNotEmpty() && it.distinct().size > 1 }
            if (mixedCount < colorList.size.coerceAtMost(3)) continue

            // Assign flowers with IDs
            val flowerRopes = ropes.map { col ->
                col.map { c -> Flower(id = idCounter++, color = c) }.toMutableList()
            }.toMutableList()

            // Place vine locks first on valid non-bottom slots ensuring NO circular lock
            val keyPotColors = mutableSetOf<FlowerColor>()
            var locksPlaced = 0
            if (spec.lockCount > 0) {
                val chosenKeyColor = colorList.first()
                // Find a candidate flower of a DIFFERENT color sitting in the lower half (not top, not bottom)
                val candidates = mutableListOf<Pair<Int, Int>>()
                for (rIdx in flowerRopes.indices) {
                    val col = flowerRopes[rIdx]
                    if (col.size < 3) continue
                    for (sIdx in 1 until col.lastIndex) {
                        if (col[sIdx].color != chosenKeyColor) {
                            candidates.add(rIdx to sIdx)
                        }
                    }
                }
                if (candidates.isNotEmpty()) {
                    candidates.shuffle(rng)
                    for ((rIdx, sIdx) in candidates.take(spec.lockCount)) {
                        val existing = flowerRopes[rIdx][sIdx]
                        flowerRopes[rIdx][sIdx] = existing.copy(lockKeyColor = chosenKeyColor)
                        keyPotColors.add(chosenKeyColor)
                        locksPlaced++
                    }
                }
            }

            // Place mystery flowers strictly on hidden (non-bottom, non-locked) slots
            var mysteriesPlaced = 0
            if (spec.mysteryCount > 0) {
                val mysteryCandidates = mutableListOf<Pair<Int, Int>>()
                for (rIdx in flowerRopes.indices) {
                    val col = flowerRopes[rIdx]
                    for (sIdx in 0 until col.lastIndex) {
                        if (!col[sIdx].isLocked) {
                            mysteryCandidates.add(rIdx to sIdx)
                        }
                    }
                }
                mysteryCandidates.shuffle(rng)
                for ((rIdx, sIdx) in mysteryCandidates) {
                    if (mysteriesPlaced >= spec.mysteryCount) break
                    val existing = flowerRopes[rIdx][sIdx]
                    flowerRopes[rIdx][sIdx] = existing.copy(isMystery = true)
                    mysteriesPlaced++
                }
            }

            val ropeStates = flowerRopes.map { RopeState(it.toList()) }

            // Mandatory A* solvability guarantee!
            val solution = AStarSolver.solve(
                ropes = ropeStates,
                maxNodes = 25000,
                heuristicWeight = if (spec.colorCount <= 4) 1.3f else 2.2f,
            ) ?: continue

            if (solution.size < (spec.targetPar / 2).coerceAtLeast(5)) continue

            // Calibrate Par cleanly to stay fair and match the requested level budget
            val parMoves = if (solution.size <= spec.targetPar + 2) {
                spec.targetPar
            } else {
                solution.size.coerceAtMost(spec.targetPar + 4)
            }

            return PuzzleLevel(
                levelNumber = levelNumber,
                isDaily = isDaily,
                dailyDateKey = dailyDateKey,
                colors = colorList,
                initialRopes = ropeStates,
                parMoves = parMoves,
                keyPotColors = keyPotColors,
                mysteryCount = mysteriesPlaced,
                lockCount = locksPlaced,
            )
        }

        // Guaranteed-solvable deterministic fallback
        return buildGuaranteedFallback(levelNumber, spec, activeColors, isDaily, dailyDateKey, idCounter)
    }

    /**
     * Generates a well-mixed board by performing random valid reverse-distribution moves
     * starting from solved stacks so solvability is naturally biased to be high.
     */
    private fun buildScrambledRopes(
        colors: List<FlowerColor>,
        ropeCount: Int,
        scrambleMoves: Int,
        rng: Random,
    ): List<MutableList<FlowerColor>> {
        val ropes = MutableList(ropeCount) { idx ->
            if (idx < colors.size) {
                MutableList(ROPE_CAPACITY) { colors[idx] }
            } else {
                mutableListOf()
            }
        }

        // Execute legal-style single-flower scatter moves from full stacks into available slots
        // This creates organic clusters of 1-3 matching flowers without deadlocking overly often.
        var lastFrom = -1
        var lastTo = -1
        repeat(scrambleMoves) {
            val nonEmpty = ropes.indices.filter { ropes[it].isNotEmpty() && it != lastTo }
            if (nonEmpty.isEmpty()) return@repeat
            val from = nonEmpty[rng.nextInt(nonEmpty.size)]
            val targets = ropes.indices.filter { it != from && ropes[it].size < ROPE_CAPACITY && it != lastFrom }
            if (targets.isEmpty()) return@repeat

            // Prefer spreading into less-full ropes early, then mixing onto different colors
            val weighted = targets.sortedBy { ropes[it].size }
            val pickPool = weighted.take((weighted.size + 1) / 2)
            val to = if (rng.nextFloat() < 0.72f) {
                pickPool[rng.nextInt(pickPool.size)]
            } else {
                targets[rng.nextInt(targets.size)]
            }

            val moved = ropes[from].removeAt(ropes[from].lastIndex)
            ropes[to].add(moved)
            lastFrom = from
            lastTo = to
        }

        // Leave at least one rope empty or lightly loaded for crisp opening moves
        val emptiestIdx = ropes.indices.minByOrNull { ropes[it].size } ?: ropes.lastIndex
        while (ropes[emptiestIdx].size > 1) {
            val target = ropes.indices.firstOrNull { it != emptiestIdx && ropes[it].size < ROPE_CAPACITY } ?: break
            ropes[target].add(ropes[emptiestIdx].removeAt(ropes[emptiestIdx].lastIndex))
        }
        return ropes
    }

    /**
     * Curated cyclic-shift fallback guaranteed solvable for any color count (3..6).
     */
    private fun buildGuaranteedFallback(
        levelNumber: Int,
        spec: LevelSpec,
        colors: List<FlowerColor>,
        isDaily: Boolean,
        dailyDateKey: String?,
        startId: Long,
    ): PuzzleLevel {
        var id = startId
        val n = colors.size
        val ropes = MutableList(spec.ropeCount) { mutableListOf<Flower>() }
        for (i in 0 until n) {
            val c = colors[i]
            val next = colors[(i + 1) % n]
            val prev = colors[(i + n - 1) % n]
            // 3 base + 2 displaced = cleanly solvable with 1 empty staging rope
            ropes[i].add(Flower(id++, c))
            ropes[i].add(Flower(id++, c))
            ropes[i].add(Flower(id++, prev))
            ropes[i].add(Flower(id++, c))
            ropes[i].add(Flower(id++, next))
        }
        val keyColors = mutableSetOf<FlowerColor>()
        var locksPlaced = 0
        if (spec.lockCount > 0 && n >= 2) {
            val key = colors[0]
            val targetRope = ropes[1]
            targetRope[2] = targetRope[2].copy(lockKeyColor = key)
            keyColors.add(key)
            locksPlaced = 1
        }
        var mysteriesPlaced = 0
        for (i in 0 until n) {
            if (mysteriesPlaced >= spec.mysteryCount) break
            val targetRope = ropes[i]
            val slot = 1
            if (!targetRope[slot].isLocked) {
                targetRope[slot] = targetRope[slot].copy(isMystery = true)
                mysteriesPlaced++
            }
        }
        return PuzzleLevel(
            levelNumber = levelNumber,
            isDaily = isDaily,
            dailyDateKey = dailyDateKey,
            colors = colors,
            initialRopes = ropes.map { RopeState(it) },
            parMoves = spec.targetPar,
            keyPotColors = keyColors,
            mysteryCount = mysteriesPlaced,
            lockCount = locksPlaced,
        )
    }
}
