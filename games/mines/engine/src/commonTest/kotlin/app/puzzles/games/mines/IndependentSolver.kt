package app.puzzles.games.mines

/**
 * A second solver that shares no code with the generator: exhaustive enumeration of every group of
 * clues, with no shortcut rules. Returns true if the board can be finished from [opening] without
 * guessing. Every claim it makes is also checked against the real [mines].
 */
fun solvableWithoutGuessing(width: Int, height: Int, mines: Set<Int>, opening: Set<Int>): Boolean {
    fun around(cell: Int) = buildList {
        for (dr in -1..1) {
            for (dc in -1..1) {
                val r = cell / width + dr
                val c = cell % width + dc
                val onBoard = r in 0 until height && c in 0 until width
                if (onBoard && r * width + c != cell) add(r * width + c)
            }
        }
    }

    val cells = width * height
    val open = opening.toMutableSet()
    val proven = mutableSetOf<Int>()

    while (open.size < cells - mines.size) {
        val clues = open.mapNotNull { cell ->
            val hidden = around(cell).filter { it !in open && it !in proven }
            val count = around(cell).count { it in mines } - around(cell).count { it in proven }
            if (hidden.isEmpty()) null else Clue(hidden, count)
        }
        val unknown = (0 until cells).filter { it !in open && it !in proven }
        val (safe, mined) = forced(clues, unknown, mines.size - proven.size)
        if (safe.isEmpty() && mined.isEmpty()) return false
        check(safe.none { it in mines }) { "claimed a mine is safe" }
        check(mines.containsAll(mined)) { "claimed a safe cell is a mine" }
        open += safe
        proven += mined
    }
    return true
}

private class Clue(val cells: List<Int>, val mines: Int)

/** One connected group of clues: for each achievable mine count, the cells seen as mine and as safe. */
private class Group(val cells: List<Int>, val seenMine: Map<Int, Set<Int>>, val seenSafe: Map<Int, Set<Int>>) {
    val counts get() = seenMine.keys
}

private fun forced(clues: List<Clue>, unknown: List<Int>, minesLeft: Int): Pair<List<Int>, List<Int>> {
    val groups = mutableListOf<Pair<MutableSet<Int>, MutableList<Clue>>>()
    for (clue in clues) {
        val touching = groups.filter { group -> clue.cells.any { it in group.first } }
        val cells = clue.cells.toMutableSet()
        val members = mutableListOf(clue)
        for (group in touching) {
            cells += group.first
            members += group.second
        }
        groups.removeAll { it in touching }
        groups += cells to members
    }
    val solved = groups.map { enumerate(it.second, minesLeft) }
    val inGroup = solved.flatMapTo(mutableSetOf()) { it.cells }
    val rest = unknown.filter { it !in inGroup }

    fun sums(of: List<Group>) = of.fold(setOf(0)) { totals, group ->
        totals.flatMapTo(mutableSetOf()) { total -> group.counts.map { total + it } }
    }

    val safe = mutableListOf<Int>()
    val mined = mutableListOf<Int>()
    for (group in solved) {
        val others = sums(solved.filter { it !== group })
        val valid = group.counts.filter { k -> others.any { minesLeft - k - it in 0..rest.size } }
        for (cell in group.cells) {
            if (valid.none { cell in group.seenMine.getValue(it) }) safe += cell
            if (valid.none { cell in group.seenSafe.getValue(it) }) mined += cell
        }
    }
    val restCounts = sums(solved).map { minesLeft - it }.filter { it in 0..rest.size }
    if (restCounts.all { it == 0 }) safe += rest
    if (rest.isNotEmpty() && restCounts.all { it == rest.size }) mined += rest
    return safe to mined
}

private fun enumerate(clues: List<Clue>, minesLeft: Int): Group {
    val seenMine = mutableMapOf<Int, MutableSet<Int>>()
    val seenSafe = mutableMapOf<Int, MutableSet<Int>>()
    val order = chainOrder(clues)
    val cluesOf = order.associateWith { cell -> clues.filter { cell in it.cells } }
    val value = mutableMapOf<Int, Int>()
    var steps = 0

    fun consistent(cell: Int) = cluesOf.getValue(cell).all { clue ->
        var placed = 0
        var free = 0
        for (other in clue.cells) {
            val set = value[other]
            if (set == null) free++ else placed += set
        }
        placed <= clue.mines && placed + free >= clue.mines
    }

    fun visit(index: Int, used: Int) {
        check(++steps < 5_000_000) { "independent solver gave up" }
        if (index == order.size) {
            val mine = seenMine.getOrPut(used) { mutableSetOf() }
            val safe = seenSafe.getOrPut(used) { mutableSetOf() }
            for (cell in order) if (value[cell] == 1) mine += cell else safe += cell
            return
        }
        val cell = order[index]
        for (v in 0..1) {
            value[cell] = v
            if (used + v <= minesLeft && consistent(cell)) visit(index + 1, used + v)
            value.remove(cell)
        }
    }
    visit(0, 0)
    return Group(order, seenMine, seenSafe)
}

/** Breadth-first over shared clues, so that contradictions show up early. */
private fun chainOrder(clues: List<Clue>): List<Int> {
    val order = mutableListOf(clues.first().cells.first())
    var next = 0
    while (next < order.size) {
        val cell = order[next++]
        for (clue in clues) if (cell in clue.cells) for (other in clue.cells) if (other !in order) order += other
    }
    return order
}
