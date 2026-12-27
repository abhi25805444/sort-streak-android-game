package com.example.game.solver

import com.example.game.model.FlowerColor
import com.example.game.model.HintMove
import com.example.game.model.ROPE_CAPACITY
import com.example.game.model.RopeState
import java.util.PriorityQueue

/**
 * Fast canonical A* solver supporting hanging-rope single-flower moves,
 * auto-harvesting 5-of-a-kind ropes, and Key Pot vine lock breaking.
 */
object AStarSolver {

    private data class SolverNode(
        val ropes: Array<ByteArray>,
        val bloomedMask: Int,
        val g: Int,
        val h: Int,
        val parent: SolverNode?,
        val moveFrom: Int,
        val moveTo: Int,
        val weight: Float,
    ) : Comparable<SolverNode> {
        val f: Float get() = g + h * weight

        override fun compareTo(other: SolverNode): Int {
            val cmp = this.f.compareTo(other.f)
            if (cmp != 0) return cmp
            return this.h.compareTo(other.h)
        }
    }

    private fun pack(color: FlowerColor, lockKey: FlowerColor?): Byte {
        val lockPart = if (lockKey == null) 0 else (lockKey.ordinal + 1)
        return ((lockPart shl 3) or (color.ordinal and 0x7)).toByte()
    }

    private fun colorOf(packed: Byte): Int = packed.toInt() and 0x7
    private fun lockOf(packed: Byte): Int = (packed.toInt() ushr 3) and 0x7 // 0 = unlocked, 1..6 = color + 1

    private fun isSolved(ropes: Array<ByteArray>): Boolean {
        for (r in ropes) {
            if (r.isNotEmpty()) return false
        }
        return true
    }

    private fun heuristic(ropes: Array<ByteArray>): Int {
        var misplaced = 0
        var unbloomedRopes = 0
        var colorCountMask = 0
        val seenColorsInRopes = IntArray(6)

        for (r in ropes) {
            if (r.isEmpty()) continue
            unbloomedRopes++
            val baseColor = colorOf(r[0])
            colorCountMask = colorCountMask or (1 shl baseColor)
            var prefixSolid = true
            for (i in r.indices) {
                val c = colorOf(r[i])
                val locked = lockOf(r[i]) != 0
                colorCountMask = colorCountMask or (1 shl c)
                if (i == 0) {
                    if (locked) {
                        misplaced += 1
                    }
                    seenColorsInRopes[c]++
                } else {
                    val prevC = colorOf(r[i - 1])
                    if (prefixSolid && c == baseColor && !locked) {
                        // anchored good run
                    } else {
                        prefixSolid = false
                        misplaced++
                        if (c != prevC) misplaced++
                    }
                    if (locked) misplaced++
                    seenColorsInRopes[c]++
                }
            }
        }
        return misplaced + unbloomedRopes
    }

    private fun canonicalKey(ropes: Array<ByteArray>, bloomedMask: Int): String {
        val parts = ArrayList<String>(ropes.size)
        for (r in ropes) {
            if (r.isEmpty()) continue
            val sb = StringBuilder(r.size * 2)
            for (b in r) {
                sb.append((b.toInt() and 0xFF).toChar())
            }
            parts.add(sb.toString())
        }
        parts.sort()
        val key = StringBuilder(64)
        key.append(bloomedMask.toChar())
        for (p in parts) {
            key.append('|').append(p)
        }
        return key.toString()
    }

    private fun applyMove(
        ropes: Array<ByteArray>,
        bloomedMask: Int,
        from: Int,
        to: Int,
    ): Pair<Array<ByteArray>, Int> {
        val nextRopes = Array(ropes.size) { idx ->
            when (idx) {
                from -> ropes[from].copyOf(ropes[from].size - 1)
                to -> {
                    val dst = ropes[to]
                    val expanded = dst.copyOf(dst.size + 1)
                    expanded[dst.size] = ropes[from].last()
                    expanded
                }
                else -> ropes[idx]
            }
        }
        var nextMask = bloomedMask
        var changed = true
        while (changed) {
            changed = false
            for (i in nextRopes.indices) {
                val r = nextRopes[i]
                if (r.size == ROPE_CAPACITY) {
                    val c0 = colorOf(r[0])
                    var allMatchAndUnlocked = true
                    for (b in r) {
                        if (colorOf(b) != c0 || lockOf(b) != 0) {
                            allMatchAndUnlocked = false
                            break
                        }
                    }
                    if (allMatchAndUnlocked) {
                        nextRopes[i] = ByteArray(0)
                        nextMask = nextMask or (1 shl c0)
                        val keyTarget = c0 + 1
                        // Unlock all flowers locked by key color c0
                        for (j in nextRopes.indices) {
                            val rr = nextRopes[j]
                            if (rr.isEmpty()) continue
                            var modified = false
                            for (k in rr.indices) {
                                if (lockOf(rr[k]) == keyTarget) {
                                    if (!modified) {
                                        nextRopes[j] = rr.copyOf()
                                        modified = true
                                    }
                                    nextRopes[j][k] = colorOf(rr[k]).toByte()
                                }
                            }
                        }
                        changed = true
                    }
                }
            }
        }
        return nextRopes to nextMask
    }

    /**
     * Attempts to find a valid sequence of moves solving the given [ropes].
     * Returns null if no solution is found within [maxNodes].
     */
    fun solve(
        ropes: List<RopeState>,
        alreadyBloomed: Set<FlowerColor> = emptySet(),
        maxNodes: Int = 25000,
        heuristicWeight: Float = 1.6f,
    ): List<HintMove>? {
        val initial = Array(ropes.size) { i ->
            val fl = ropes[i].flowers
            ByteArray(fl.size) { j -> pack(fl[j].color, fl[j].lockKeyColor) }
        }
        var initMask = 0
        for (c in alreadyBloomed) {
            initMask = initMask or (1 shl c.ordinal)
        }
        if (isSolved(initial)) return emptyList()

        val pq = PriorityQueue<SolverNode>()
        val bestG = HashMap<String, Int>(1024)
        val startNode = SolverNode(
            ropes = initial,
            bloomedMask = initMask,
            g = 0,
            h = heuristic(initial),
            parent = null,
            moveFrom = -1,
            moveTo = -1,
            weight = heuristicWeight,
        )
        pq.add(startNode)
        bestG[canonicalKey(initial, initMask)] = 0

        var expanded = 0
        while (pq.isNotEmpty() && expanded < maxNodes) {
            val cur = pq.poll() ?: break
            expanded++

            if (isSolved(cur.ropes)) {
                return reconstructPath(cur)
            }

            val curKey = canonicalKey(cur.ropes, cur.bloomedMask)
            val recorded = bestG[curKey]
            if (recorded != null && recorded < cur.g) continue

            val curRopes = cur.ropes
            for (from in curRopes.indices) {
                val src = curRopes[from]
                if (src.isEmpty()) continue
                val top = src.last()
                if (lockOf(top) != 0) continue // locked flower cannot move

                val srcColor = colorOf(top)
                var srcUniform = true
                for (b in src) {
                    if (colorOf(b) != srcColor || lockOf(b) != 0) {
                        srcUniform = false
                        break
                    }
                }

                var triedEmpty = false
                for (to in curRopes.indices) {
                    if (from == to) continue
                    val dst = curRopes[to]
                    if (dst.size >= ROPE_CAPACITY) continue

                    if (dst.isEmpty()) {
                        // Never move a uniform unlocked rope into an empty rope (pointless symmetry)
                        if (srcUniform) continue
                        if (triedEmpty) continue
                        triedEmpty = true
                    } else {
                        if (colorOf(dst.last()) != srcColor) continue
                        // Avoid reversing straight back unless it unlocks or finishes a group
                        if (to == cur.moveFrom && from == cur.moveTo) continue
                    }

                    val (nextRopes, nextMask) = applyMove(curRopes, cur.bloomedMask, from, to)
                    val nextG = cur.g + 1
                    val key = canonicalKey(nextRopes, nextMask)
                    val prevBest = bestG[key]
                    if (prevBest != null && prevBest <= nextG) continue
                    bestG[key] = nextG

                    pq.add(
                        SolverNode(
                            ropes = nextRopes,
                            bloomedMask = nextMask,
                            g = nextG,
                            h = heuristic(nextRopes),
                            parent = cur,
                            moveFrom = from,
                            moveTo = to,
                            weight = heuristicWeight,
                        )
                    )
                }
            }
        }
        return null
    }

    /**
     * Convenience helper returning just the optimal next move from the current state.
     */
    fun findNextHint(
        ropes: List<RopeState>,
        alreadyBloomed: Set<FlowerColor> = emptySet(),
    ): HintMove? {
        // First try fast weighted A*
        val fast = solve(ropes, alreadyBloomed, maxNodes = 18000, heuristicWeight = 1.8f)
        if (!fast.isNullOrEmpty()) return fast.first()

        // Fallback: wider search with heavier greediness for complex 6-color boards
        val greedy = solve(ropes, alreadyBloomed, maxNodes = 40000, heuristicWeight = 3.0f)
        if (!greedy.isNullOrEmpty()) return greedy.first()

        return null
    }

    private fun reconstructPath(goal: SolverNode): List<HintMove> {
        val list = ArrayList<HintMove>(goal.g)
        var n: SolverNode? = goal
        while (n != null && n.parent != null) {
            list.add(HintMove(n.moveFrom, n.moveTo))
            n = n.parent
        }
        list.reverse()
        return list
    }
}
