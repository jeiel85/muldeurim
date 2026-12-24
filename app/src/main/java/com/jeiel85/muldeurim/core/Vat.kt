package com.jeiel85.muldeurim.core

import kotlin.random.Random

/** Cloth [number], patched in several dyes, to be dyed one colour from its top-left corner. The number seeds it, so it is the same for everyone. */
class Vat(val number: Int) {
    val side = (6 + (number - 1) / 3).coerceAtMost(12)
    val dyes = if (number <= 3) 4 else if (number <= 12) 5 else 6
    /** The dye of every cell at the start. */
    val cells: IntArray
    /** The number of dips it takes when every dip is the one that dyes the most. */
    val par: Int

    init {
        val random = Random(number * 7919L + 17)
        cells = IntArray(side * side) { random.nextInt(dyes) }
        if (cells.all { it == cells[0] }) cells[cells.lastIndex] = (cells[0] + 1) % dyes
        var now = cells; var dips = 0
        while (now.any { it != now[0] }) { now = dyed(now, best(now)); dips++ }
        par = dips
    }

    fun around(i: Int) = buildList { if (i % side > 0) add(i - 1); if (i % side < side - 1) add(i + 1); if (i >= side) add(i - side); if (i < side * (side - 1)) add(i + side) }

    /** For each cell of the part joined to the corner in one dye its steps from the corner, and -1 for all others. */
    fun wave(cells: IntArray): IntArray {
        val steps = IntArray(cells.size) { -1 }; val next = ArrayDeque(listOf(0)); steps[0] = 0
        while (next.isNotEmpty()) { val i = next.removeFirst(); for (n in around(i)) if (steps[n] < 0 && cells[n] == cells[0]) { steps[n] = steps[i] + 1; next += n } }
        return steps
    }

    /** [cells] after the corner's part is dipped in [dye]. */
    fun dyed(cells: IntArray, dye: Int): IntArray { val part = wave(cells); return IntArray(cells.size) { if (part[it] >= 0) dye else cells[it] } }

    /** The dye that joins the most cloth to the corner's part; the first such when several do. */
    fun best(cells: IntArray) = (0 until dyes).filter { it != cells[0] }.maxBy { dye -> wave(dyed(cells, dye)).count { it >= 0 } }
}
