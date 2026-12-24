package com.jeiel85.muldeurim.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.jeiel85.muldeurim.core.Vat

/** The light a cloth is dyed in. */
class Light(val name: String, ground: Long, ink: Long) { val ground = Color(ground); val ink = Color(ink) }
val LIGHTS = listOf(Light("흰 모시", 0xFFF3EEE2, 0xFF3B352C), Light("밤 마루", 0xFF1D2436, 0xFFE8ECF6), Light("볕 든 마당", 0xFFF4E3C8, 0xFF4A3520), Light("물가", 0xFFDDEBE7, 0xFF23403B))
val Vat.light get() = LIGHTS[(number - 1) % LIGHTS.size]
// Indigo, gardenia, safflower, mugwort, persimmon, gromwell.
val DYES = listOf(0xFF3F5E8C, 0xFFE8BE5A, 0xFFD96A7C, 0xFF86A878, 0xFFC98652, 0xFF8E7BA8).map { Color(it) }
val DYE_NAMES = listOf("쪽빛", "치자빛", "홍화빛", "쑥빛", "감빛", "자줏빛")

/** The cloth, each cell in the colour [rgb] holds for it, with a light seam round the [part] joined to the corner. */
fun DrawScope.cloth(side: Int, origin: Offset, c: Float, rgb: FloatArray, part: IntArray?) {
    val size = Size(side * c, side * c); val round = CornerRadius(c * .3f)
    drawRoundRect(Color.Black.copy(alpha = .16f), origin + Offset(0f, c * .1f), size, round)
    clipPath(Path().apply { addRoundRect(RoundRect(origin.x, origin.y, origin.x + size.width, origin.y + size.height, round)) }) {
        for (i in 0 until side * side) {
            // Hand-dyed cloth is never quite even: every cell is a shade lighter or darker.
            val shade = 1f + ((i * 37 + i / side * 11) % 7 - 3) * .012f
            drawRect(Color((rgb[3 * i] * shade).coerceIn(0f, 1f), (rgb[3 * i + 1] * shade).coerceIn(0f, 1f), (rgb[3 * i + 2] * shade).coerceIn(0f, 1f)), origin + Offset(i % side * c, i / side * c), Size(c + .6f, c + .6f))
        }
        if (part != null) {
            val seam = Color.White.copy(alpha = .75f); val dash = PathEffect.dashPathEffect(floatArrayOf(c * .16f, c * .1f))
            for (i in 0 until side * side) if (part[i] >= 0) {
                val at = origin + Offset(i % side * c, i / side * c); val x = i % side; val y = i / side
                if (x < side - 1 && part[i + 1] < 0) drawLine(seam, at + Offset(c, 0f), at + Offset(c, c), c * .06f, pathEffect = dash)
                if (y < side - 1 && part[i + side] < 0) drawLine(seam, at + Offset(0f, c), at + Offset(c, c), c * .06f, pathEffect = dash)
                if (x > 0 && part[i - 1] < 0) drawLine(seam, at, at + Offset(0f, c), c * .06f, pathEffect = dash)
                if (y > 0 && part[i - side] < 0) drawLine(seam, at, at + Offset(c, 0f), c * .06f, pathEffect = dash)
            }
            drawCircle(Color.White.copy(alpha = .85f), c * .13f, origin + Offset(c * .5f, c * .5f)); drawCircle(Color.Black.copy(alpha = .18f), c * .13f, origin + Offset(c * .5f, c * .5f), style = Stroke(c * .02f))
        }
    }
}

/** A bowl of [dye]; the one the cloth is already dipped in is [used] and stands back. */
fun DrawScope.bowl(dye: Color, at: Offset, r: Float, used: Boolean, ink: Color) {
    val k = if (used) .72f else 1f
    drawCircle(Color.Black.copy(alpha = .18f), r * k, at + Offset(0f, r * .12f))
    drawCircle(Color(0xFFF4F1EA), r * k, at); drawCircle(Color(0xFFD9D3C6), r * k, at, style = Stroke(r * .06f))
    drawCircle(Brush.radialGradient(listOf(lerp(dye, Color.White, .22f), dye, lerp(dye, Color.Black, .18f)), at - Offset(r * .2f, r * .25f), r * k), r * k * .78f, at)
    drawArc(Color.White.copy(alpha = .45f), 200f, 60f, false, at - Offset(r * k * .55f, r * k * .55f), Size(r * k * 1.1f, r * k * 1.1f), style = Stroke(r * .07f, cap = StrokeCap.Round))
    if (used) drawCircle(ink.copy(alpha = .55f), r * .92f, at, style = Stroke(r * .05f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * .16f, r * .12f))))
}

fun rgbOf(cells: IntArray) = FloatArray(cells.size * 3).also { for (i in cells.indices) { val d = DYES[cells[i]]; it[3 * i] = d.red; it[3 * i + 1] = d.green; it[3 * i + 2] = d.blue } }

/** A cloth as it was before the dyeing, as a picture for the album. */
fun portrait(vat: Vat, side: Int = 420) = ImageBitmap(side, side).also {
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(it), Size(side.toFloat(), side.toFloat())) {
        val c = side * .8f / vat.side
        cloth(vat.side, center - Offset(vat.side * c / 2, vat.side * c / 2), c, rgbOf(vat.cells), null)
    }
}
