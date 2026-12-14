package app.puzzles.games.sudoku.generators.v1

/**
 * X-Wing ([n] = 2) and Swordfish ([n] = 3): a digit that, in [n] parallel lines, fits only in [n] crossing
 * lines is removed from the rest of those crossing lines.
 */
internal fun fish(grid: Candidates, n: Int, technique: Technique): Step? {
    for (digit in 1..Grid.SIDE) {
        val step = fishIn(grid, digit, n, technique, Grid.rows, Grid.columns)
            ?: fishIn(grid, digit, n, technique, Grid.columns, Grid.rows)
        if (step != null) return step
    }
    return null
}

private fun fishIn(grid: Candidates, digit: Int, n: Int, technique: Technique, lines: List<List<Int>>, crossing: List<List<Int>>): Step? {
    val open = lines.filter { line -> line.count { grid.has(it, digit) } in 2..n }
    for (base in combinations(open, n)) {
        val cells = base.flatten().filter { grid.has(it, digit) }
        val covers = crossing.filter { cover -> cells.any { it in cover } }
        if (covers.size == n && grid.eliminate(covers.flatten() - base.flatten().toSet(), Grid.bit(digit))) {
            return Step(technique, cells)
        }
    }
    return null
}

/** A pivot {x, y} seeing pincers {x, z} and {y, z}: z leaves every cell that sees both pincers. */
internal fun xyWing(grid: Candidates): Step? {
    val pairs = (0 until Grid.CELLS).filter { grid.masks[it].countOneBits() == 2 }
    for (pivot in pairs) {
        val xy = grid.masks[pivot]
        // A pincer shares exactly one digit with the pivot.
        val pincers = Grid.peers[pivot].filter { it in pairs && (grid.masks[it] and xy).countOneBits() == 1 }
        for ((a, b) in combinations(pincers, 2)) {
            val z = grid.masks[a] and xy.inv()
            val opposite = grid.masks[a] and xy != grid.masks[b] and xy
            if (opposite && z == grid.masks[b] and xy.inv()) {
                val seen = Grid.peers[a].filter { it in Grid.peers[b] && it != pivot }
                if (grid.eliminate(seen, z)) return Step(Technique.XY_WING, listOf(pivot, a, b))
            }
        }
    }
    return null
}
