package com.jeiel85.muldeurim

import com.jeiel85.muldeurim.core.Dyeing
import com.jeiel85.muldeurim.core.Vat
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CoreTest {
    private val vats = (1..60).map { Vat(it) }

    @Test fun `a cloth is the same every time, starts in several dyes and later ones are bigger`() {
        for (n in listOf(1, 8, 30)) { assertArrayEquals(Vat(n).cells, Vat(n).cells); assertEquals(Vat(n).par, Vat(n).par) }
        assertEquals(36, vats[0].cells.size); assertEquals(4, vats[0].dyes); assertEquals(144, vats.last().cells.size); assertEquals(6, vats.last().dyes)
        assertTrue(vats.zipWithNext().all { (a, b) -> a.side <= b.side && a.dyes <= b.dyes })
        for (v in vats) { assertFalse(Dyeing(v).done); assertTrue(v.cells.all { it in 0 until v.dyes }); assertTrue(v.cells.toSet().size >= 3) }
    }

    @Test fun `a dip dyes the part joined to the corner and nothing else`() = vats.take(30).forEach { v ->
        val d = Dyeing(v); val random = Random(v.number)
        repeat(6) {
            val before = d.cells; val part = d.wave(); val dye = (before[0] + 1 + random.nextInt(v.dyes - 1)) % v.dyes
            if (!d.dye(dye)) return@repeat
            for (i in before.indices) assertEquals("cloth ${v.number} cell $i", if (part[i] >= 0) dye else before[i], d.cells[i])
            val after = d.wave()
            // What it touched in the new dye has joined it.
            for (i in before.indices) if (part[i] >= 0) for (n in v.around(i)) if (before[n] == dye) assertTrue(after[n] >= 0)
            assertTrue(after.count { it >= 0 } >= part.count { it >= 0 })
        }
    }

    @Test fun `the steps from the corner count up through the joined part`() = vats.take(30).forEach { v ->
        val d = Dyeing(v); repeat(3) { d.hint() }
        val steps = d.wave()
        assertEquals(0, steps[0])
        for (i in steps.indices) {
            if (steps[i] > 0) assertTrue(v.around(i).any { steps[it] == steps[i] - 1 })
            if (steps[i] >= 0) assertEquals(d.cells[0], d.cells[i]) else assertTrue(v.around(i).none { steps[it] >= 0 && d.cells[it] == d.cells[i] })
        }
    }

    @Test fun `a dip that changes nothing is refused`() {
        val v = vats[4]; val d = Dyeing(v)
        assertFalse(d.dye(d.cells[0])); assertFalse(d.dye(-1)); assertFalse(d.dye(v.dyes)); assertEquals(0, d.dips); assertFalse(d.undo())
        assertTrue(d.dye((d.cells[0] + 1) % v.dyes)); assertEquals(1, d.dips)
    }

    @Test fun `the last dip can be taken back`() {
        val v = vats[7]; val d = Dyeing(v)
        d.hint(); val one = d.cells; val log = d.log
        d.hint(); assertEquals(2, d.dips)
        assertTrue(d.undo()); assertArrayEquals(one, d.cells); assertEquals(log, d.log)
        assertTrue(d.undo()); assertArrayEquals(v.cells, d.cells); assertEquals("", d.log); assertFalse(d.undo())
    }

    @Test fun `help dyes any cloth whole in as many dips as it says`() = vats.forEach { v ->
        val d = Dyeing(v); var dips = 0
        while (d.hint()) { dips++; assertTrue("cloth ${v.number}", dips <= v.cells.size) }
        assertTrue(d.done); assertEquals(v.par, dips); assertEquals(dips, d.dips); assertTrue("cloth ${v.number} takes ${v.par}", v.par in 3..4 * v.side)
        assertFalse(d.dye((d.cells[0] + 1) % v.dyes)); assertFalse(d.undo()); assertTrue(Dyeing(v, d.log).done)
    }

    @Test fun `play goes on from the log and a useless log is ignored`() {
        val v = vats[10]; val d = Dyeing(v); d.hint(); d.hint(); d.hint()
        val again = Dyeing(v, d.log); assertEquals(d.log, again.log); assertArrayEquals(d.cells, again.cells)
        val same = v.cells[0]
        for (bad in listOf("x", "9", "$same", "${(same + 1) % v.dyes}x", "-1")) { val b = Dyeing(v, bad); assertEquals(bad, 0, b.dips); assertArrayEquals(v.cells, b.cells) }
        assertEquals(0, Dyeing(v, "").dips)
    }
}
