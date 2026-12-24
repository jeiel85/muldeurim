package com.jeiel85.muldeurim.core

/** One cloth being dyed: the dips made so far. [log] is an earlier [Dyeing.log]. */
class Dyeing(val vat: Vat, log: String = "") {
    private val made = ArrayList<Int>()
    var cells = vat.cells.copyOf(); private set

    init {
        // A log is used only when every dip in it could have been made.
        if (!log.all { it in '0'..'9' && dye(it - '0') }) { made.clear(); cells = vat.cells.copyOf() }
    }

    val dips get() = made.size
    val log get() = made.joinToString("")
    val done get() = cells.all { it == cells[0] }
    fun wave() = vat.wave(cells)

    /** Dips the corner's part in [dye]; false for the dye it already has, a dye there is none of, or a cloth that is done. */
    fun dye(dye: Int): Boolean {
        if (done || dye !in 0 until vat.dyes || dye == cells[0]) return false
        cells = vat.dyed(cells, dye); made += dye
        return true
    }

    /** Takes the last dip back; false when there is none, or the cloth is done. */
    fun undo(): Boolean {
        if (made.isEmpty() || done) return false
        val keep = made.dropLast(1); made.clear(); cells = vat.cells.copyOf()
        for (dye in keep) dye(dye)
        return true
    }

    /** Makes the dip that dyes the most. False when done. */
    fun hint() = !done && dye(vat.best(cells))
}
