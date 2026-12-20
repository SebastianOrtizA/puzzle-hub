@file:Suppress("ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth", "LoopWithTooManyJumpStatements")

package app.puzzles.games.stars.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64

/** Levels of generator v1: grid side and stars per row, column and region. */
object Level {
    const val EASY = 0
    const val MEDIUM = 1
    const val HARD = 2

    val SIZES = intArrayOf(6, 8, 10)
    val STARS = intArrayOf(1, 1, 2)
}

/**
 * FROZEN once released: never edit, add a `v2` package instead.
 *
 * Rules of an [n] x [n] grid split into [n] regions (ids 0 until n, row-major): every row, column and region
 * holds exactly [k] stars, and no two stars touch, not even diagonally.
 */
class Rules(val n: Int, val k: Int, val regions: IntArray) {
    /** Stars (cell indices) that break a rule: touching another star, or in a line or region with too many. */
    fun conflicts(stars: Collection<Int>): Set<Int> {
        val out = mutableSetOf<Int>()
        val set = stars.toSet()
        for (a in set) {
            for (b in set) {
                if (a < b && touch(a, b)) {
                    out += a
                    out += b
                }
            }
        }
        for (group in groups()) {
            val inGroup = group.filter { it in set }
            if (inGroup.size > k) out += inGroup
        }
        return out
    }

    /** Rows, then columns, then regions: each is the list of its cells. */
    fun groups(): List<List<Int>> = List(n) { r -> List(n) { c -> r * n + c } } +
        List(n) { c -> List(n) { r -> r * n + c } } +
        List(n) { id -> regions.indices.filter { regions[it] == id } }

    fun touch(a: Int, b: Int) = kotlin.math.abs(a / n - b / n) <= 1 && kotlin.math.abs(a % n - b % n) <= 1

    /** Counts solutions, stopping at [limit]; each is reported to [onSolution] as a sorted list of star cells. */
    fun countSolutions(limit: Int, onSolution: (IntArray) -> Unit = {}): Int {
        val colCount = IntArray(n)
        val regionCount = IntArray(n)
        val chosen = IntArray(n * k)
        var found = 0

        fun row(r: Int) {
            if (found >= limit) return
            if (r == n) {
                if (colCount.all { it == k } && regionCount.all { it == k }) {
                    found++
                    onSolution(chosen.copyOf())
                }
                return
            }
            // Choose k columns of this row, left to right, never adjacent to each other or to the row above.
            val cols = IntArray(n) { it }

            fun pick(index: Int, placed: Int, last: Int) {
                if (found >= limit) return
                if (placed == k) {
                    row(r + 1)
                    return
                }
                for (i in index until n) {
                    val c = cols[i]
                    val cell = r * n + c
                    if (last >= 0 && kotlin.math.abs(c - last) <= 1) continue
                    if (colCount[c] >= k || regionCount[regions[cell]] >= k) continue
                    if (r > 0 &&
                        (0 until k).any { s ->
                            val o = chosen[(r - 1) * k + s]
                            kotlin.math.abs(o % n - c) <= 1
                        }
                    ) {
                        continue
                    }
                    chosen[r * k + placed] = cell
                    colCount[c]++
                    regionCount[regions[cell]]++
                    // Columns are tried in a fixed order, so cells of one row are picked increasing in position.
                    pick(i + 1, placed + 1, c)
                    colCount[c]--
                    regionCount[regions[cell]]--
                }
            }
            pick(0, 0, -1)
        }
        row(0)
        return found
    }

    fun solution(): IntArray? {
        var out: IntArray? = null
        countSolutions(1) { out = it }
        return out
    }
}

/**
 * FROZEN once released: never edit, add a `v2` package instead. Picks a random placement of stars, grows a
 * region around each group of `k` stars and keeps the layout once its only solution is that placement.
 */
object StarsGeneratorV1 {
    private const val STREAM = 5L
    private const val UNSEEN = -2

    /** Returns the region id of every cell, row-major. */
    fun generate(level: Int, seed: Long): IntArray {
        val n = Level.SIZES[level]
        val k = Level.STARS[level]
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        while (true) {
            val stars = placeStars(n, k, rng) ?: continue
            val regions = grow(n, k, stars, rng) ?: continue
            if (Rules(n, k, regions).countSolutions(2) == 1) return regions
        }
    }

    /** A random set of `n * k` stars: k per row and column, none touching. */
    private fun placeStars(n: Int, k: Int, rng: Pcg32): IntArray? {
        val colCount = IntArray(n)
        val out = IntArray(n * k)

        fun row(r: Int): Boolean {
            if (r == n) return colCount.all { it == k }
            val cols = IntArray(n) { it }.also { rng.shuffle(it) }

            fun pick(index: Int, placed: Int, taken: List<Int>): Boolean {
                if (placed == k) return row(r + 1)
                for (i in index until n) {
                    val c = cols[i]
                    if (colCount[c] >= k || taken.any { kotlin.math.abs(it - c) <= 1 }) continue
                    if (r > 0 && (0 until k).any { s -> kotlin.math.abs(out[(r - 1) * k + s] % n - c) <= 1 }) continue
                    out[r * k + placed] = r * n + c
                    colCount[c]++
                    if (pick(i + 1, placed + 1, taken + c)) return true
                    colCount[c]--
                }
                return false
            }
            return pick(0, 0, emptyList())
        }
        return if (row(0)) out else null
    }

    /** Region i starts from k stars, joined by a path, then every other cell joins a neighbouring region at random. */
    private fun grow(n: Int, k: Int, stars: IntArray, rng: Pcg32): IntArray? {
        val owner = IntArray(n * n) { -1 }
        val groups = groupStars(n, k, stars, rng)
        for ((id, group) in groups.withIndex()) {
            for (s in group) owner[s] = id
        }
        for ((id, group) in groups.withIndex()) {
            for (i in 1 until group.size) if (!join(n, owner, id, group[0], group[i], rng)) return null
        }
        val frontier = mutableListOf<Int>()
        fun refresh() {
            frontier.clear()
            for (c in 0 until n * n) if (owner[c] < 0 && neighbours(n, c).any { owner[it] >= 0 }) frontier += c
        }
        refresh()
        while (frontier.isNotEmpty()) {
            val cell = frontier[rng.nextInt(frontier.size)]
            val near = neighbours(n, cell).filter { owner[it] >= 0 }
            owner[cell] = owner[near[rng.nextInt(near.size)]]
            refresh()
        }
        return owner
    }

    /** Splits the stars into n groups of k, taking each time a random star and its nearest unused ones. */
    private fun groupStars(n: Int, k: Int, stars: IntArray, rng: Pcg32): List<List<Int>> {
        val left = stars.toMutableList()
        val groups = mutableListOf<List<Int>>()
        while (left.isNotEmpty()) {
            val first = left.removeAt(rng.nextInt(left.size))
            val group = mutableListOf(first)
            while (group.size < k) {
                val next = left.minBy { dist(n, first, it) }
                left.remove(next)
                group += next
            }
            groups += group
        }
        return groups
    }

    private fun dist(n: Int, a: Int, b: Int) = kotlin.math.abs(a / n - b / n) + kotlin.math.abs(a % n - b % n)

    private fun neighbours(n: Int, c: Int): List<Int> {
        val r = c / n
        val col = c % n
        return listOfNotNull(
            if (r > 0) c - n else null,
            if (r < n - 1) c + n else null,
            if (col > 0) c - 1 else null,
            if (col < n - 1) c + 1 else null,
        )
    }

    /** Claims a random walk of free cells from [a] to [b] for region [id]. Returns false if the way is blocked. */
    private fun join(n: Int, owner: IntArray, id: Int, a: Int, b: Int, rng: Pcg32): Boolean {
        val prev = IntArray(n * n) { UNSEEN }
        val queue = ArrayDeque<Int>()
        prev[a] = -1
        queue += a
        while (queue.isNotEmpty()) {
            val c = queue.removeFirst()
            if (c == b) break
            val next = neighbours(n, c).toMutableList().also { rng.shuffle(it) }
            for (m in next) {
                if (prev[m] == UNSEEN && (owner[m] < 0 || owner[m] == id)) {
                    prev[m] = c
                    queue += m
                }
            }
        }
        if (prev[b] == UNSEEN) return false
        var c = b
        while (c >= 0) {
            owner[c] = id
            c = prev[c]
        }
        return true
    }
}
