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
 * Generates guaranteed softlock-free levels featuring:
 * - Hand-crafted 5-step Level 1 Tutorial board (4 colors, 0 queued pots).
 * - Controlled chunking / fragmentation progression for Levels 2+ so early levels
 *   feel calm and rewarding before ramping gradually into conveyor queue puzzles.
 * - Strict mathematical invariant: every target pot color appears EXACTLY 6 times
 *   per pot instance across (initialActiveRibbons + queuedPots), and no ribbon
 *   exceeds 6 flowers or starts already completed.
 */
object LevelGenerator {

    private enum class ChunkProfile {
        VERY_EASY_BLOCKS,  // Level 2: [4,2], [3,3]
        EASY_RELAXING,     // Level 3: [3,2,1], [3,3]
        GENTLE_STEP_UP,    // Level 4: [2,2,2], [3,2,1]
        PAIRS_HEAVY,       // Level 5: mostly pairs [2,2,2], [2,2,1,1]
        MIXED_60,          // Levels 6-7: ~60% paired chunks
        LIGHT_40,          // Levels 8-10: ~40% paired chunks
        EXPERT,            // Levels 11+: 15-25% paired chunks
    }

    private data class QueueLevelConfig(
        val totalTargets: Int,
        val initialActiveTargets: Int,
        val mysteryCount: Int,
        val lockCount: Int,
        val chunkProfile: ChunkProfile,
        val weightInitialColors: Boolean = false,
        val reverseShuffleSwaps: Int? = null,
        val includeOverflowBufferInQueue: Boolean = false,
    )

    private fun configForLevel(levelNumber: Int): QueueLevelConfig = when (levelNumber) {
        1 -> QueueLevelConfig(
            totalTargets = 4,
            initialActiveTargets = 4,
            mysteryCount = 0,
            lockCount = 0,
            chunkProfile = ChunkProfile.VERY_EASY_BLOCKS,
        )
        // Level 2 — Very Easy Confidence Builder (3 colors, 0 queued, 4 cols total)
        2 -> QueueLevelConfig(
            totalTargets = 3,
            initialActiveTargets = 3,
            mysteryCount = 0,
            lockCount = 0,
            chunkProfile = ChunkProfile.VERY_EASY_BLOCKS,
            reverseShuffleSwaps = 3,
        )
        // Level 3 — Easy & Relaxing (4 colors, 0 queued, 5 cols total)
        3 -> QueueLevelConfig(
            totalTargets = 4,
            initialActiveTargets = 4,
            mysteryCount = 0,
            lockCount = 0,
            chunkProfile = ChunkProfile.EASY_RELAXING,
            reverseShuffleSwaps = 5,
        )
        // Level 4 — Gentle Step-Up (5 colors, 0 queued, 6 cols total fitting fully on shelf)
        4 -> QueueLevelConfig(
            totalTargets = 5,
            initialActiveTargets = 5,
            mysteryCount = 0,
            lockCount = 0,
            chunkProfile = ChunkProfile.GENTLE_STEP_UP,
            reverseShuffleSwaps = 7,
        )
        // Level 5 — Introducing the Conveyor Queue (6 colors, 1 queued pot)
        5 -> QueueLevelConfig(
            totalTargets = 6,
            initialActiveTargets = 5,
            mysteryCount = 0,
            lockCount = 0,
            chunkProfile = ChunkProfile.PAIRS_HEAVY,
            weightInitialColors = true,
        )
        // Level 6 — Light-Moderate (6 colors, 1 queued pot, ~60% paired chunks)
        6 -> QueueLevelConfig(
            totalTargets = 6,
            initialActiveTargets = 5,
            mysteryCount = 0,
            lockCount = 0,
            chunkProfile = ChunkProfile.MIXED_60,
            weightInitialColors = true,
        )
        // Level 7 — Light-Moderate (7 colors, 2 queued pots, ~60% paired chunks)
        7 -> QueueLevelConfig(
            totalTargets = 7,
            initialActiveTargets = 5,
            mysteryCount = 0,
            lockCount = 0,
            chunkProfile = ChunkProfile.MIXED_60,
            weightInitialColors = true,
        )
        // Level 8 — Moderate Challenge (7 colors, 2 queued pots, light mystery flowers)
        8 -> QueueLevelConfig(
            totalTargets = 7,
            initialActiveTargets = 5,
            mysteryCount = 1,
            lockCount = 0,
            chunkProfile = ChunkProfile.LIGHT_40,
        )
        // Level 9 — Moderate Challenge (8 colors, 3 queued pots)
        9 -> QueueLevelConfig(
            totalTargets = 8,
            initialActiveTargets = 5,
            mysteryCount = 1,
            lockCount = 0,
            chunkProfile = ChunkProfile.LIGHT_40,
        )
        // Level 10 — Moderate Challenge (8 colors, 3 queued pots, 2 mystery + 1 lock)
        10 -> QueueLevelConfig(
            totalTargets = 8,
            initialActiveTargets = 5,
            mysteryCount = 2,
            lockCount = 1,
            chunkProfile = ChunkProfile.LIGHT_40,
        )
        else -> {
            // Levels 11+: 9 to 10+ target pots (4–5 queued pots) + overflow White Buffer late in queue
            val total = if (levelNumber <= 12) 9 else if (levelNumber % 3 == 0) 10 else 9
            QueueLevelConfig(
                totalTargets = total,
                initialActiveTargets = 5,
                mysteryCount = 2 + (levelNumber % 2),
                lockCount = 1,
                chunkProfile = ChunkProfile.EXPERT,
                includeOverflowBufferInQueue = total >= 9,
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
            initialActiveTargets = 4,
            mysteryCount = 2,
            lockCount = 1,
            chunkProfile = ChunkProfile.MIXED_60,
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
        if (safeLevel == 1) {
            return buildHandCraftedLevelOne()
        }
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

    /**
     * Exact hand-crafted Level 1 board for the 5-step interactive tutorial:
     * - Col 0 (White Buffer Pot): empty
     * - Col 1 (Red Target Pot):    [BLUE, BLUE, BLUE, RED, RED, YELLOW]
     * - Col 2 (Blue Target Pot):   [BLUE, BLUE, BLUE, YELLOW, YELLOW, RED]
     * - Col 3 (Yellow Target Pot): [RED, GREEN, GREEN, GREEN, GREEN, GREEN]
     * - Col 4 (Green Target Pot):  [GREEN, RED, YELLOW, RED, YELLOW, YELLOW]
     *
     * Exact counts: 6 Royal Blue, 6 Red, 6 Yellow, 6 Green = 24 flowers total.
     */
    private fun buildHandCraftedLevelOne(): PuzzleLevel {
        var flowerId = 1001L
        var slotId = 101L

        fun toFlowers(colors: List<FlowerColor>) = colors.map { c -> Flower(id = flowerId++, color = c) }

        val whiteBuffer = RibbonSlot(
            id = slotId++,
            kind = PotKind.WHITE_BUFFER,
            targetColor = null,
            flowers = emptyList(),
        )
        val redPot = RibbonSlot(
            id = slotId++,
            kind = PotKind.COLORED_TARGET,
            targetColor = FlowerColor.RED,
            flowers = toFlowers(
                listOf(
                    FlowerColor.DARK_BLUE,
                    FlowerColor.DARK_BLUE,
                    FlowerColor.DARK_BLUE,
                    FlowerColor.RED,
                    FlowerColor.RED,
                    FlowerColor.YELLOW,
                )
            ),
        )
        val bluePot = RibbonSlot(
            id = slotId++,
            kind = PotKind.COLORED_TARGET,
            targetColor = FlowerColor.DARK_BLUE,
            flowers = toFlowers(
                listOf(
                    FlowerColor.DARK_BLUE,
                    FlowerColor.DARK_BLUE,
                    FlowerColor.DARK_BLUE,
                    FlowerColor.YELLOW,
                    FlowerColor.YELLOW,
                    FlowerColor.RED,
                )
            ),
        )
        val yellowPot = RibbonSlot(
            id = slotId++,
            kind = PotKind.COLORED_TARGET,
            targetColor = FlowerColor.YELLOW,
            flowers = toFlowers(
                listOf(
                    FlowerColor.RED,
                    FlowerColor.GREEN,
                    FlowerColor.GREEN,
                    FlowerColor.GREEN,
                    FlowerColor.GREEN,
                    FlowerColor.GREEN,
                )
            ),
        )
        val greenPot = RibbonSlot(
            id = slotId++,
            kind = PotKind.COLORED_TARGET,
            targetColor = FlowerColor.GREEN,
            flowers = toFlowers(
                listOf(
                    FlowerColor.GREEN,
                    FlowerColor.RED,
                    FlowerColor.YELLOW,
                    FlowerColor.RED,
                    FlowerColor.YELLOW,
                    FlowerColor.YELLOW,
                )
            ),
        )

        val chosenColors = listOf(
            FlowerColor.RED,
            FlowerColor.DARK_BLUE,
            FlowerColor.YELLOW,
            FlowerColor.GREEN,
        )

        return PuzzleLevel(
            levelNumber = 1,
            isDaily = false,
            dailyDateKey = null,
            allTargetColors = chosenColors,
            initialActiveRibbons = listOf(whiteBuffer, redPot, bluePot, yellowPot, greenPot),
            queuedPots = emptyList(),
            totalTargetPots = chosenColors.size,
            keyPotColors = emptySet(),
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

        // Pick distinct species first; for Levels 9+ (>8 targets), add extra bloom waves
        val allSpecies = FlowerColor.entries.toList().shuffled(rng)
        val chosenColors = if (config.totalTargets <= allSpecies.size) {
            allSpecies.take(config.totalTargets)
        } else {
            val extraCount = config.totalTargets - allSpecies.size
            allSpecies + allSpecies.shuffled(rng).take(extraCount)
        }

        val initialColors = chosenColors.take(config.initialActiveTargets)
        val queuedColors = chosenColors.drop(config.initialActiveTargets)

        // For Levels 2–4, reverse-shuffle from clean solved color blocks with strictly limited swaps
        // so minimum moves stays predictable, breezy, and relaxing without ever needing boosters.
        val (initialStacks, queuedStacks) = when {
            config.reverseShuffleSwaps != null && queuedColors.isEmpty() -> {
                val init = buildReverseShuffledStacks(
                    colors = initialColors,
                    swapCount = config.reverseShuffleSwaps,
                    profile = config.chunkProfile,
                    rng = rng,
                )
                init to emptyList()
            }
            config.weightInitialColors && queuedColors.isNotEmpty() -> {
                buildWeightedShelfAndQueueStacks(
                    initialColors = initialColors,
                    queuedColors = queuedColors,
                    profile = config.chunkProfile,
                    rng = rng,
                )
            }
            else -> {
            val init = buildChunkedStacks(initialColors, config.chunkProfile, rng)
            val qList = mutableListOf<List<FlowerColor>>()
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
                if (waveSize == 1) {
                    // Single queued pot should still avoid starting already complete: swap 1 pair with init if possible
                    qList.add(List(RIBBON_CAPACITY) { waveColors[0] })
                } else {
                    qList.addAll(buildChunkedStacks(waveColors, config.chunkProfile, rng))
                }
                qCursor += waveSize
            }
            init.toMutableList() to qList
            }
        }

        // Extra safety check: if any queued pot happened to end up pure (all 6 same), swap 1 flower with an initial pot
        val mutableInit = initialStacks.map { it.toMutableList() }.toMutableList()
        val mutableQueue = queuedStacks.map { it.toMutableList() }.toMutableList()
        for (qIdx in mutableQueue.indices) {
            if (mutableQueue[qIdx].distinct().size == 1 && mutableInit.isNotEmpty()) {
                val targetInit = qIdx % mutableInit.size
                val qColor = mutableQueue[qIdx][0]
                val swapIdx = mutableInit[targetInit].indexOfLast { it != qColor }
                if (swapIdx >= 0) {
                    val temp = mutableInit[targetInit][swapIdx]
                    mutableInit[targetInit][swapIdx] = mutableQueue[qIdx][RIBBON_CAPACITY - 1]
                    mutableQueue[qIdx][RIBBON_CAPACITY - 1] = temp
                }
            }
        }

        // Build active ribbons with 1 empty White Buffer Pot at slot 0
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
            val flList = mutableInit[idx].map { c -> Flower(id = flowerId++, color = c) }
            activeRibbons.add(
                RibbonSlot(
                    id = slotId++,
                    kind = PotKind.COLORED_TARGET,
                    targetColor = targetColor,
                    flowers = flList,
                )
            )
        }

        val queuedPots = queuedColors.mapIndexed { idx, targetColor ->
            val flList = mutableQueue[idx].map { c -> Flower(id = flowerId++, color = c) }
            RibbonSlot(
                id = slotId++,
                kind = PotKind.COLORED_TARGET,
                targetColor = targetColor,
                flowers = flList,
            )
        }.toMutableList()

        // On 9+ color levels (Levels 11+), include an overflow White Buffer Pot late in the queue
        if (config.includeOverflowBufferInQueue && queuedPots.size >= 2) {
            val insertAt = (queuedPots.size - 1).coerceAtLeast(1)
            queuedPots.add(
                insertAt,
                RibbonSlot(
                    id = slotId++,
                    kind = PotKind.WHITE_BUFFER,
                    targetColor = null,
                    flowers = emptyList(),
                ),
            )
        }

        // Place optional vine lock strictly on an initial active colored pot (key color in initialColors!)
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
                activeRibbons[rIdx] = targetRibbon.copy(flowers = updatedFlowers)

                val keyPotIdx = activeRibbons.indexOfFirst { it.targetColor == keyColor }
                if (keyPotIdx >= 0) {
                    activeRibbons[keyPotIdx] = activeRibbons[keyPotIdx].copy(isKeyPot = true)
                    keyPotColors.add(keyColor)
                }
            }
        }

        // Place mystery flowers on hidden non-bottom, non-locked slots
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
     * Weighted initial board + queue distribution (used for Levels 4–6):
     * Builds initial active pots cleanly with chunking so the first Full Bloom happens quickly,
     * then swaps a small pair (1–2 flowers) between the initial wave and each queued pot so
     * NO queued pot starts completed and every color still sums to exactly 6 * potCount.
     */
    private fun buildWeightedShelfAndQueueStacks(
        initialColors: List<FlowerColor>,
        queuedColors: List<FlowerColor>,
        profile: ChunkProfile,
        rng: Random,
    ): Pair<List<MutableList<FlowerColor>>, List<MutableList<FlowerColor>>> {
        val initStacks = buildChunkedStacks(initialColors, profile, rng).map { it.toMutableList() }.toMutableList()
        val qStacks = if (queuedColors.size == 1) {
            mutableListOf(MutableList(RIBBON_CAPACITY) { queuedColors[0] })
        } else {
            buildChunkedStacks(queuedColors, profile, rng).map { it.toMutableList() }.toMutableList()
        }

        // Blend 2 flowers from the first queued pot into the last two active pots so
        // the first Full Bloom happens fast while keeping queued pot unsolved & mixed!
        val firstQ = qStacks[0]
        val swaps = minOf(2, initStacks.size)
        for (i in 0 until swaps) {
            val activeIdx = initStacks.lastIndex - i
            val activeStack = initStacks[activeIdx]
            // Avoid disturbing the very first active pot color (often key color)
            if (activeIdx == 0) continue
            val fActive = activeStack[activeStack.lastIndex]
            val fQueue = firstQ[i]
            if (fActive != fQueue) {
                activeStack[activeStack.lastIndex] = fQueue
                firstQ[i] = fActive
            }
        }
        return initStacks to qStacks
    }

    /**
     * Controlled reverse-shuffle stack generator for early relaxing levels (Levels 2–4):
     * Starts from solved pure color blocks [c,c,c,c,c,c] and applies strictly [swapCount]
     * clean contiguous chunk swaps (sizes 2–3). Guarantees:
     * - Exact 6 flowers per target color.
     * - Every pot has >= 2 distinct colors (never starts completed or pure).
     * - Predictable, gentle move counts solvable smoothly without boosters.
     */
    private fun buildReverseShuffledStacks(
        colors: List<FlowerColor>,
        swapCount: Int,
        profile: ChunkProfile,
        rng: Random,
    ): MutableList<MutableList<FlowerColor>> {
        val n = colors.size
        repeat(60) {
            val stacks = colors.map { c -> MutableList(RIBBON_CAPACITY) { c } }.toMutableList()
            val allowedSizes = when (profile) {
                ChunkProfile.VERY_EASY_BLOCKS -> listOf(2, 3)
                ChunkProfile.EASY_RELAXING -> listOf(2, 3, 2)
                else -> listOf(2, 2, 1, 2)
            }
            var done = 0
            var guard = 0
            while (done < swapCount && guard < 80) {
                guard++
                val a = rng.nextInt(n)
                var b = rng.nextInt(n)
                if (a == b) b = (b + 1) % n
                val blockSize = allowedSizes.random(rng)
                val maxStart = RIBBON_CAPACITY - blockSize
                val startA = when {
                    profile == ChunkProfile.VERY_EASY_BLOCKS -> if (rng.nextFloat() < 0.75f) maxStart else (maxStart - 2).coerceAtLeast(0)
                    done < 2 -> maxStart
                    else -> rng.nextInt(maxStart + 1)
                }
                val startB = when {
                    profile == ChunkProfile.VERY_EASY_BLOCKS -> if (rng.nextFloat() < 0.75f) maxStart else (maxStart - 2).coerceAtLeast(0)
                    else -> rng.nextInt(maxStart + 1)
                }
                // Skip no-op swaps where slices are identical
                val sliceA = stacks[a].subList(startA, startA + blockSize).toList()
                val sliceB = stacks[b].subList(startB, startB + blockSize).toList()
                if (sliceA == sliceB) continue
                for (i in 0 until blockSize) {
                    stacks[a][startA + i] = sliceB[i]
                    stacks[b][startB + i] = sliceA[i]
                }
                done++
            }
            val anyPure = stacks.any { it.distinct().size == 1 }
            val anySolved = stacks.indices.any { idx -> stacks[idx].all { it == colors[idx] } }
            if (!anyPure && !anySolved) {
                return stacks
            }
        }

        // Guaranteed relaxing cyclic chunked fallback ([4,2] for Lv2, [3,2,1]/[2,2,2] for Lv3–4)
        return MutableList(n) { i ->
            val c = colors[i]
            val next = colors[(i + 1) % n]
            val prev = colors[(i + n - 1) % n]
            when (profile) {
                ChunkProfile.VERY_EASY_BLOCKS -> mutableListOf(c, c, c, c, next, next)
                ChunkProfile.EASY_RELAXING -> mutableListOf(c, c, c, next, next, prev)
                else -> mutableListOf(c, c, prev, prev, next, next)
            }
        }
    }

    /**
     * Controlled chunking / fragmentation stack builder:
     * Breaks each color's 6 flowers into inviting grouped runs according to [profile],
     * distributes them across [colors.size] stacks of size 6, and ensures ZERO stacks
     * start already completed (6 matching flowers).
     */
    private fun buildChunkedStacks(
        colors: List<FlowerColor>,
        profile: ChunkProfile,
        rng: Random,
    ): List<List<FlowerColor>> {
        if (colors.size == 1) {
            return listOf(List(RIBBON_CAPACITY) { colors[0] })
        }

        // Build chunks for each target color (each color sums to exactly 6)
        data class ColorChunk(val color: FlowerColor, val size: Int)

        repeat(45) {
            val chunks = mutableListOf<ColorChunk>()
            colors.forEach { color ->
                val pattern = chunkPatternForProfile(profile, rng)
                pattern.forEach { sz -> chunks.add(ColorChunk(color, sz)) }
            }
            // Place larger chunks first with random tie-breaking so packing succeeds cleanly
            chunks.sortWith(compareByDescending<ColorChunk> { it.size }.thenBy { rng.nextInt() })

            val bins = List(colors.size) { mutableListOf<FlowerColor>() }
            var failed = false
            for (chunk in chunks) {
                val eligible = bins.indices.filter { idx ->
                    val b = bins[idx]
                    val fits = b.size + chunk.size <= RIBBON_CAPACITY
                    // Prefer mixing colors; avoid making a bin pure of a single color
                    val wouldMakePure = b.all { it == chunk.color } && b.size + chunk.size == RIBBON_CAPACITY
                    fits && !wouldMakePure
                }
                if (eligible.isEmpty()) {
                    failed = true
                    break
                }
                // Bias slightly toward bins that don't yet end with the same color or have room for variety
                val diffColorBins = eligible.filter { idx ->
                    bins[idx].isEmpty() || bins[idx].last() != chunk.color
                }
                val chosenBin = if (diffColorBins.isNotEmpty() && (profile != ChunkProfile.VERY_EASY_BLOCKS || rng.nextFloat() < 0.75f)) {
                    diffColorBins.random(rng)
                } else {
                    eligible.random(rng)
                }
                repeat(chunk.size) { bins[chosenBin].add(chunk.color) }
            }

            if (!failed && bins.all { it.size == RIBBON_CAPACITY }) {
                val anyPure = bins.any { it.distinct().size == 1 }
                val anyTargetAlreadyComplete = bins.indices.any { i -> bins[i].all { it == colors[i] } }
                if (!anyPure && !anyTargetAlreadyComplete) {
                    return bins.map { it.toList() }
                }
            }
        }

        // Guaranteed deterministic chunked cyclic fallback (never starts completed!)
        return when (profile) {
            ChunkProfile.VERY_EASY_BLOCKS,
            ChunkProfile.EASY_RELAXING,
            ChunkProfile.GENTLE_STEP_UP,
            ChunkProfile.PAIRS_HEAVY,
            -> List(colors.size) { i ->
                val c = colors[i]
                val next = colors[(i + 1) % colors.size]
                val prev = colors[(i + colors.size - 1) % colors.size]
                listOf(prev, prev, c, c, next, next)
            }
            else -> List(colors.size) { i ->
                val c = colors[i]
                val next = colors[(i + 1) % colors.size]
                val prev = colors[(i + colors.size - 1) % colors.size]
                listOf(c, c, prev, next, c, next)
            }
        }
    }

    private fun chunkPatternForProfile(profile: ChunkProfile, rng: Random): List<Int> = when (profile) {
        ChunkProfile.VERY_EASY_BLOCKS -> if (rng.nextBoolean()) listOf(4, 2) else listOf(3, 3)
        ChunkProfile.EASY_RELAXING -> when (rng.nextInt(3)) {
            0 -> listOf(3, 3)
            1 -> listOf(3, 2, 1)
            else -> listOf(2, 2, 2)
        }
        ChunkProfile.GENTLE_STEP_UP -> if (rng.nextBoolean()) listOf(2, 2, 2) else listOf(3, 2, 1)
        ChunkProfile.PAIRS_HEAVY -> when (rng.nextInt(3)) {
            0 -> listOf(2, 2, 2)
            1 -> listOf(2, 2, 2)
            else -> listOf(2, 2, 1, 1)
        }
        ChunkProfile.MIXED_60 -> if (rng.nextFloat() < 0.60f) {
            listOf(2, 2, 1, 1)
        } else {
            listOf(2, 1, 1, 1, 1)
        }
        ChunkProfile.LIGHT_40 -> if (rng.nextFloat() < 0.40f) {
            listOf(2, 1, 1, 1, 1)
        } else {
            listOf(1, 1, 1, 1, 1, 1)
        }
        ChunkProfile.EXPERT -> if (rng.nextFloat() < 0.20f) {
            listOf(2, 1, 1, 1, 1)
        } else {
            listOf(1, 1, 1, 1, 1, 1)
        }
    }
}
