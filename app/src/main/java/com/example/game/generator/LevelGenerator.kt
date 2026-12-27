package com.example.game.generator

import com.example.game.model.Flower
import com.example.game.model.FlowerColor
import com.example.game.model.PotKind
import com.example.game.model.PuzzleLevel
import com.example.game.model.RIBBON_CAPACITY
import com.example.game.model.RibbonSlot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * Generates guaranteed softlock-free levels featuring Spider-Solitaire sub-chain sorting,
 * White Buffer pots, Colored Target pots, sliding queued pots pre-loaded with mixed stacks,
 * all 8 custom flower species, mystery flowers, and vine locks.
 *
 * ZERO-SOFTLOCK INVARIANT:
 * - Active colored pots hold all 6 flowers of each initial active color mixed across them,
 *   while the White Buffer starts completely empty (6 free slots!).
 * - Queued pots are partitioned into balanced waves (each color appears EXACTLY 6 times
 *   inside its wave), so every time pots slide in from the right, all colors stay solvable.
 */
object LevelGenerator {

    private data class QueueLevelConfig(
        val totalTargets: Int,
        val initialActiveTargets: Int,
        val mysteryCount: Int,
        val lockCount: Int,
    )

    private fun configForLevel(levelNumber: Int): QueueLevelConfig = when (levelNumber) {
        1 -> QueueLevelConfig(totalTargets = 3, initialActiveTargets = 3, mysteryCount = 0, lockCount = 0)
        2 -> QueueLevelConfig(totalTargets = 4, initialActiveTargets = 3, mysteryCount = 0, lockCount = 0)
        3 -> QueueLevelConfig(totalTargets = 5, initialActiveTargets = 3, mysteryCount = 1, lockCount = 0)
        4 -> QueueLevelConfig(totalTargets = 6, initialActiveTargets = 3, mysteryCount = 1, lockCount = 0)
        5 -> QueueLevelConfig(totalTargets = 6, initialActiveTargets = 4, mysteryCount = 2, lockCount = 1)
        6 -> QueueLevelConfig(totalTargets = 7, initialActiveTargets = 4, mysteryCount = 2, lockCount = 1)
        7 -> QueueLevelConfig(totalTargets = 8, initialActiveTargets = 4, mysteryCount = 2, lockCount = 1)
        8 -> QueueLevelConfig(totalTargets = 8, initialActiveTargets = 4, mysteryCount = 3, lockCount = 1)
        else -> {
            val cycle = (levelNumber - 1) % 3
            QueueLevelConfig(
                totalTargets = if (cycle == 0) 6 else 8,
                initialActiveTargets = 4,
                mysteryCount = 2 + (levelNumber % 2),
                lockCount = if (levelNumber >= 5) 1 else 0,
            )
        }
    }

    fun todayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun generateDailyLevel(dateKey: String = todayDateKey()): PuzzleLevel {
        val seed = dateKey.hashCode().toLong() * 37L + 9187L
        val cfg = QueueLevelConfig(
            totalTargets = 6,
            initialActiveTargets = 3,
            mysteryCount = 2,
            lockCount = 1,
        )
        return buildLevel(
            levelNumber = 0,
            config = cfg,
            seed = seed,
            isDaily = true,
            dailyDateKey = dateKey,
        )
    }

    fun generateLevel(levelNumber: Int): PuzzleLevel {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val cfg = configForLevel(safeLevel)
        val seed = safeLevel.toLong() * 11047L + 2719L
        return buildLevel(
            levelNumber = safeLevel,
            config = cfg,
            seed = seed,
            isDaily = false,
            dailyDateKey = null,
        )
    }

    private fun buildLevel(
        levelNumber: Int,
        config: QueueLevelConfig,
        seed: Long,
        isDaily: Boolean,
        dailyDateKey: String?,
    ): PuzzleLevel {
        val rng = Random(seed)
        var flowerId = (if (isDaily) 80000L else levelNumber * 1000L) + 1L
        var slotId = (if (isDaily) 8000L else levelNumber * 100L) + 1L

        // Pick distinct flower species from all 8 custom species
        val allSpecies = FlowerColor.entries.toList()
        val chosenColors = if (levelNumber == 1 && !isDaily) {
            listOf(FlowerColor.LIGHT_BLUE, FlowerColor.PINK, FlowerColor.YELLOW)
        } else {
            allSpecies.shuffled(rng).take(config.totalTargets)
        }

        val initialColors = chosenColors.take(config.initialActiveTargets)
        val queuedColors = chosenColors.drop(config.initialActiveTargets)

        // 1. Build initial active wave: all 6 flowers of each initial target color, mixed richly!
        val initialStacks = buildMixedStacks(
            colors = initialColors,
            rng = rng,
            levelDifficulty = if (isDaily) 4 else levelNumber,
        )

        // Always provide 1 empty White Buffer Pot at slot 0 (far left) for effortless sub-chain staging
        val activeRibbons = mutableListOf<RibbonSlot>()
        activeRibbons.add(
            RibbonSlot(
                id = slotId++,
                kind = PotKind.WHITE_BUFFER,
                targetColor = null,
                flowers = emptyList(),
            )
        )

        initialColors.forEachIndexed { idx, targetColor ->
            val flList = initialStacks[idx].map { c -> Flower(id = flowerId++, color = c) }
            activeRibbons.add(
                RibbonSlot(
                    id = slotId++,
                    kind = PotKind.COLORED_TARGET,
                    targetColor = targetColor,
                    flowers = flList,
                )
            )
        }

        // 2. Build sliding queued pots pre-loaded with mixed stacks (balanced by wave -> zero softlock!)
        val queuedPots = mutableListOf<RibbonSlot>()
        var qCursor = 0
        while (qCursor < queuedColors.size) {
            val remaining = queuedColors.size - qCursor
            val waveSize = when {
                remaining >= 4 -> 2
                remaining == 3 -> 3
                remaining == 2 -> 2
                else -> 1
            }
            val waveColors = queuedColors.subList(qCursor, qCursor + waveSize)
            val waveStacks = buildMixedStacks(
                colors = waveColors,
                rng = rng,
                levelDifficulty = if (isDaily) 4 else levelNumber,
            )
            waveColors.forEachIndexed { idx, targetColor ->
                val flList = waveStacks[idx].map { c -> Flower(id = flowerId++, color = c) }
                queuedPots.add(
                    RibbonSlot(
                        id = slotId++,
                        kind = PotKind.COLORED_TARGET,
                        targetColor = targetColor,
                        flowers = flList,
                    )
                )
            }
            qCursor += waveSize
        }

        // 3. Place optional vine lock strictly on an initial active colored pot (key color in initialColors!)
        val keyPotColors = mutableSetOf<FlowerColor>()
        if (config.lockCount > 0 && initialColors.size >= 2) {
            val keyColor = initialColors.first()
            val lockCandidates = mutableListOf<Pair<Int, Int>>()
            for (rIdx in activeRibbons.indices) {
                val r = activeRibbons[rIdx]
                if (r.isWhiteBuffer || r.flowers.size < 4) continue
                for (sIdx in 1 until r.flowers.lastIndex) {
                    if (r.flowers[sIdx].color != keyColor) {
                        lockCandidates.add(rIdx to sIdx)
                    }
                }
            }
            if (lockCandidates.isNotEmpty()) {
                lockCandidates.shuffle(rng)
                val (rIdx, sIdx) = lockCandidates.first()
                val targetRibbon = activeRibbons[rIdx]
                val updatedFlowers = targetRibbon.flowers.toMutableList()
                updatedFlowers[sIdx] = updatedFlowers[sIdx].copy(lockKeyColor = keyColor)
                activeRibbons[rIdx] = targetRibbon.copy(
                    flowers = updatedFlowers,
                )
                // Mark the corresponding key pot
                val keyPotIdx = activeRibbons.indexOfFirst { it.targetColor == keyColor }
                if (keyPotIdx >= 0) {
                    activeRibbons[keyPotIdx] = activeRibbons[keyPotIdx].copy(isKeyPot = true)
                    keyPotColors.add(keyColor)
                }
            }
        }

        // 4. Place mystery flowers on hidden non-bottom, non-locked positions across active ribbons
        if (config.mysteryCount > 0) {
            val mCandidates = mutableListOf<Pair<Int, Int>>()
            for (rIdx in activeRibbons.indices) {
                val r = activeRibbons[rIdx]
                if (r.isWhiteBuffer) continue
                for (sIdx in 0 until r.flowers.lastIndex) {
                    if (!r.flowers[sIdx].isLocked) {
                        mCandidates.add(rIdx to sIdx)
                    }
                }
            }
            mCandidates.shuffle(rng)
            var placed = 0
            for ((rIdx, sIdx) in mCandidates) {
                if (placed >= config.mysteryCount) break
                val r = activeRibbons[rIdx]
                val updated = r.flowers.toMutableList()
                updated[sIdx] = updated[sIdx].copy(isMystery = true)
                activeRibbons[rIdx] = r.copy(flowers = updated)
                placed++
            }
        }

        return PuzzleLevel(
            levelNumber = levelNumber,
            isDaily = isDaily,
            dailyDateKey = dailyDateKey,
            allTargetColors = chosenColors,
            initialActiveRibbons = activeRibbons,
            queuedPots = queuedPots,
            totalTargetPots = chosenColors.size,
            keyPotColors = keyPotColors,
        )
    }

    /**
     * Distributes EXACTLY 6 flowers of each color in [colors] across [colors.size] stacks
     * of size 6, guaranteeing no stack starts already solved as 6 identical flowers
     * (unless single-color wave of size 1, where we leave 1 split or accept as final gift pot).
     */
    private fun buildMixedStacks(
        colors: List<FlowerColor>,
        rng: Random,
        levelDifficulty: Int,
    ): List<List<FlowerColor>> {
        if (colors.size == 1) {
            return listOf(List(RIBBON_CAPACITY) { colors[0] })
        }

        // Create balanced pool: 6 of each color
        val pool = mutableListOf<FlowerColor>()
        colors.forEach { c ->
            repeat(RIBBON_CAPACITY) { pool.add(c) }
        }

        // For gentle level 1, craft inviting 2-3 flower matching runs so drag sub-chains feel amazing!
        if (levelDifficulty <= 1 && colors.size == 3) {
            val (a, b, c) = colors
            return listOf(
                listOf(a, a, a, b, b, c),
                listOf(b, b, c, c, c, a),
                listOf(c, c, a, a, b, b),
            )
        }

        // Retry shuffle until every stack is well-mixed (no stack starts completely pure!)
        repeat(40) {
            pool.shuffle(rng)
            val stacks = List(colors.size) { i ->
                pool.subList(i * RIBBON_CAPACITY, (i + 1) * RIBBON_CAPACITY).toList()
            }
            val anyPure = stacks.any { s -> s.distinct().size == 1 }
            val anyMatchesAllTarget = stacks.indices.any { i -> stacks[i].all { it == colors[i] } }
            if (!anyPure && !anyMatchesAllTarget) {
                return stacks
            }
        }

        // Guaranteed cyclic mix fallback
        return List(colors.size) { i ->
            val c = colors[i]
            val next = colors[(i + 1) % colors.size]
            val prev = colors[(i + colors.size - 1) % colors.size]
            listOf(c, c, prev, next, c, next)
        }
    }
}
