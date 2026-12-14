package app.puzzles.games.sudoku.generators.v1

/** All ways to pick [n] of [items], in lexicographic order of position. */
internal fun <T> combinations(items: List<T>, n: Int): List<List<T>> {
    val out = mutableListOf<List<T>>()
    val picked = ArrayList<T>(n)
    fun pick(from: Int) {
        if (picked.size == n) {
            out.add(picked.toList())
            return
        }
        for (i in from..items.size - (n - picked.size)) {
            picked.add(items[i])
            pick(i + 1)
            picked.removeAt(picked.lastIndex)
        }
    }
    pick(0)
    return out
}

/** Every ordered pair of units that overlap in more than one cell (box and line), with the rest of the second. */
private val overlaps: List<Pair<List<Int>, List<Int>>> = Grid.units.flatMap { unit ->
    Grid.units.filter { it !== unit && it.count { cell -> cell in unit } > 1 }
        .map { other -> unit.filter { it in other } to other.filter { it !in unit } }
}
private val outside: List<List<Int>> = Grid.units.flatMap { unit ->
    Grid.units.filter { it !== unit && it.count { cell -> cell in unit } > 1 }
        .map { other -> unit.filter { it !in other } }
}

/** A digit confined to the overlap of two units is removed from the rest of the other one. */
internal fun lockedCandidates(grid: Candidates): Step? {
    for ((index, overlap) in overlaps.withIndex()) {
        val (shared, rest) = overlap
        var inside = 0
        for (cell in shared) inside = inside or grid.masks[cell]
        for (cell in outside[index]) inside = inside and grid.masks[cell].inv()
        // Digits of `inside` fit nowhere else in the first unit.
        for (digit in 1..Grid.SIDE) {
            val bit = Grid.bit(digit)
            if (inside and bit != 0 && shared.count { grid.has(it, digit) } > 1 && grid.eliminate(rest, bit)) {
                return Step(Technique.LOCKED_CANDIDATES, shared.filter { grid.has(it, digit) })
            }
        }
    }
    return null
}

/** [n] cells of a unit holding only [n] digits between them: those digits leave the rest of the unit. */
internal fun nakedSubset(grid: Candidates, n: Int, technique: Technique): Step? {
    for (unit in Grid.units) {
        val open = unit.filter { grid.masks[it] != 0 && grid.masks[it].countOneBits() <= n }
        for (cells in combinations(open, n)) {
            val mask = cells.fold(0) { acc, cell -> acc or grid.masks[cell] }
            if (mask.countOneBits() == n && grid.eliminate(unit - cells.toSet(), mask)) return Step(technique, cells)
        }
    }
    return null
}

/** [n] digits that only fit in [n] cells of a unit: every other digit leaves those cells. */
internal fun hiddenSubset(grid: Candidates, n: Int, technique: Technique): Step? {
    for (unit in Grid.units) {
        val open = (1..Grid.SIDE).filter { digit -> unit.count { grid.has(it, digit) } in 1..n }
        for (digits in combinations(open, n)) {
            val mask = digits.fold(0) { acc, digit -> acc or Grid.bit(digit) }
            val cells = unit.filter { grid.masks[it] and mask != 0 }
            if (cells.size == n && grid.eliminate(cells, Grid.ALL_DIGITS and mask.inv())) return Step(technique, cells)
        }
    }
    return null
}
