package com.jeiel85.muldeurim.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.jeiel85.muldeurim.core.Dyeing
import com.jeiel85.muldeurim.core.Vat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    private lateinit var sound: Sound
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sound = Sound(this)
        val sp = getSharedPreferences("play", Context.MODE_PRIVATE)
        setContent {
            var number by remember { mutableIntStateOf(sp.getInt("cloth", 1)) }
            var album by rememberSaveable { mutableStateOf(false) }
            var on by remember { mutableStateOf(sp.getBoolean("sound", true)) }
            val dyeing = remember(number) { Dyeing(Vat(number), sp.getString("log", "").orEmpty()) }
            val hour = if (album) LIGHTS[0] else dyeing.vat.light
            sound.on = on
            LaunchedEffect(hour) { (if (hour.ground.luminance() < .4f) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)).let { enableEdgeToEdge(it, it) } }
            MaterialTheme(lightColorScheme(primary = hour.ink, surface = hour.ground, onSurface = hour.ink)) {
                Box(Modifier.fillMaxSize().background(hour.ground)) {
                    if (album) Album(if (dyeing.done) number else number - 1, hour) { album = false }
                    else key(number) {
                        Play(dyeing, sound, on, { on = !on; sp.edit { putBoolean("sound", on) } }, { sp.edit { putString("log", it) } }, { album = true }) {
                            sp.edit { putInt("cloth", number + 1); putString("log", "") }; number++
                        }
                    }
                }
            }
        }
    }
    override fun onDestroy() { sound.release(); super.onDestroy() }
}

private val WORDS = listOf("얼룩덜룩하던 천이 한 빛깔이 됐어요.", "빛깔은 천천히 스며들어요.", "여러 번 담가야 깊어져요.", "마르면 더 고와질 거예요.", "오늘도 한 필, 곱게 물들였어요.")

private class Fly(var at: Offset, val speed: Offset, var life: Float, val size: Float, val beat: Float)

@Composable
private fun Play(dyeing: Dyeing, sound: Sound, soundOn: Boolean, setSound: () -> Unit, save: (String) -> Unit, album: () -> Unit, next: () -> Unit) {
    val vat = dyeing.vat; val light = vat.light; val n = vat.cells.size
    val haptic = LocalHapticFeedback.current
    var version by remember { mutableIntStateOf(0) }
    var time by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(dyeing.done) }
    var part by remember { mutableStateOf(dyeing.wave()) }
    // The colour shown for each cell runs after the dye it has, a moment later the further it is from the corner.
    val rgb = remember { rgbOf(dyeing.cells) }
    val shown = remember { dyeing.cells.copyOf() }
    val from = remember { FloatArray(n) }
    val flies = remember { ArrayList<Fly>() }

    fun changed(dipped: Boolean) {
        version++; save(dyeing.log); part = dyeing.wave()
        for (i in 0 until n) if (shown[i] != dyeing.cells[i]) { shown[i] = dyeing.cells[i]; from[i] = time + if (dipped) part[i].coerceAtLeast(0) * .03f else 0f }
        if (dipped) { sound.place(dyeing.dips); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } else sound.tok(.2f)
        if (dyeing.done && !finished) { finished = true; sound.bowl(); haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val px = LocalDensity.current.density
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val wide = w > h; val bar = 60 * px; val gap = 20 * px
        val area = if (wide) Rect(gap, bar, w * .56f, h - bar) else Rect(gap, bar + gap / 2, w - gap, h - 230 * px)
        // A split screen can be lower than the bars; the cloth is then small, never of no size.
        val c = minOf(area.width / vat.side, area.height / vat.side).coerceAtLeast(3 * px)
        val origin = area.center - Offset(vat.side * c / 2, vat.side * c / 2)
        // The bowls stand in a row: under the cloth, or beside it on a wide screen.
        val room = if (wide) w * .4f - gap else w - 2 * gap
        val step = minOf(room / vat.dyes, 96 * px).coerceAtLeast(8 * px)
        val row = if (wide) Offset(w * .79f, h * .42f) else Offset(w / 2, h - 145 * px)
        fun bowlAt(i: Int) = row + Offset((i - (vat.dyes - 1) / 2f) * step, 0f)
        fun cellAt(p: Offset): Int? { val x = floor((p.x - origin.x) / c).toInt(); val y = floor((p.y - origin.y) / c).toInt(); return if (x in 0 until vat.side && y in 0 until vat.side) x + y * vat.side else null }

        LaunchedEffect(w, h) {
            var last = 0L
            while (true) withFrameNanos { t ->
                val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(.04f); last = t; time += dt
                val k = (dt * 9f).coerceAtMost(1f)
                for (i in 0 until n) if (time >= from[i]) { val d = DYES[shown[i]]; rgb[3 * i] += (d.red - rgb[3 * i]) * k; rgb[3 * i + 1] += (d.green - rgb[3 * i + 1]) * k; rgb[3 * i + 2] += (d.blue - rgb[3 * i + 2]) * k }
                flies.removeAll { f -> f.at += f.speed * dt; f.life -= dt * .14f; f.life <= 0 }
                if (finished && flies.size < 26 && Random.nextFloat() < dt * 5) flies += Fly(Offset(Random.nextFloat() * w, h * (.2f + Random.nextFloat() * .6f)), Offset((Random.nextFloat() - .5f) * 30 * px, -(8 + Random.nextFloat() * 22) * px), 1f, (1.6f + Random.nextFloat() * 2) * px, Random.nextFloat() * 6f)
            }
        }

        val told = when { version < 0 -> ""; finished -> "${vat.number}번째 천, ${dyeing.dips}번 만에 다 물들였어요"; else -> "${DYE_NAMES[dyeing.cells[0]]}으로 ${part.count { it >= 0 }}칸, 모두 ${n}칸. ${dyeing.dips}번 담갔어요" }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = told }.pointerInput(w, h) {
            awaitEachGesture {
                val down = awaitFirstDown(); if (finished) return@awaitEachGesture
                down.consume(); var far = false
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) far = true
                    change.consume()
                    if (!change.pressed) break
                }
                if (far) return@awaitEachGesture
                // A bowl is chosen by a tap on it, or on any cloth that already has its colour.
                val dye = (0 until vat.dyes).firstOrNull { (bowlAt(it) - down.position).getDistance() < step * .5f } ?: cellAt(down.position)?.let { dyeing.cells[it] }
                if (dye != null && dyeing.dye(dye)) changed(true)
            }
        }) {
            time; version
            cloth(vat.side, origin, c, rgb, if (finished) null else part)
            if (!finished) for (i in 0 until vat.dyes) bowl(DYES[i], bowlAt(i), step * .38f, i == dyeing.cells[0], light.ink)
            for (f in flies) { val a = (f.life * 3).coerceAtMost(1f) * (.5f + .5f * sin(time * 4f + f.beat)); drawCircle(Color.White.copy(alpha = .25f * a), f.size * 3.2f, f.at); drawCircle(Color.White.copy(alpha = a), f.size, f.at) }
        }
        Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${vat.number}번째 천", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = light.ink)
            Text(if (version >= 0) "${light.name} · ${dyeing.dips}번" else "", Modifier.weight(1f).padding(start = 10.dp), color = light.ink)
            Tool(if (soundOn) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff, if (soundOn) "소리 끄기" else "소리 켜기", light.ink, setSound)
            Tool(Icons.Outlined.GridView, "물들인 천 보기", light.ink, album)
        }
        if (!finished) Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(60.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (vat.number < 3) "물감 그릇을 눌러, 왼쪽 위부터 천을 한 빛깔로 물들여 주세요" else if (vat.number < 6) "같은 빛깔끼리 닿으면 이어져요" else "", Modifier.weight(1f).padding(start = 4.dp), color = light.ink)
            Tool(Icons.AutoMirrored.Outlined.Undo, "한 번 되돌리기", light.ink) { if (dyeing.undo()) changed(false) }
            Tool(Icons.Outlined.Lightbulb, "한 번 담가 주기", light.ink) { if (dyeing.hint()) changed(true) }
        }
        AnimatedVisibility(finished, Modifier.align(if (wide) Alignment.CenterEnd else Alignment.BottomCenter).fillMaxWidth(if (wide) .42f else 1f), enter = slideInVertically { it / 2 } + fadeIn()) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                Text("${dyeing.dips}번 만에\n곱게 물들었어요", color = light.ink, fontSize = 30.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold)
                Text(if (dyeing.dips <= vat.par) "더없이 고운 솜씨예요." else WORDS[vat.number % WORDS.size], Modifier.padding(top = 8.dp, bottom = 20.dp), color = light.ink, fontSize = 16.sp)
                Button(next, Modifier.widthIn(max = 360.dp).fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp), colors = ButtonDefaults.buttonColors(light.ink, light.ground)) { Text("다음 천으로", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun Tool(icon: ImageVector, name: String, ink: Color, onClick: () -> Unit) = IconButton(onClick) { Icon(icon, name, tint = ink) }

@Composable
private fun Album(done: Int, hour: Light, back: () -> Unit) {
    BackHandler(onBack = back)
    LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), contentPadding = WindowInsets.safeDrawing.add(WindowInsets(16.dp, 0.dp, 16.dp, 24.dp)).asPaddingValues(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(bottom = 8.dp)) {
                IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = hour.ink) }
                Text(if (done == 0) "아직 물들인 천이\n없어요" else "곱게 물들인 천\n${done}장", fontSize = 28.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold, color = hour.ink)
            }
        }
        items(done) { k ->
            val i = done - k
            // Drawn once and off the main thread, so that scrolling only moves pictures.
            val card by produceState<Pair<Vat, ImageBitmap>?>(null, i) { value = withContext(Dispatchers.Default) { Vat(i).let { it to portrait(it) } } }
            val light = card?.first?.light ?: hour
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(if (card == null) hour.ink.copy(alpha = .08f) else lerpGround(light))) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f).semantics { contentDescription = "${i}번째 천" }) {
                    card?.let { drawImage(it.second, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Medium) }
                }
                Text("${i}번째 · ${light.name}", Modifier.padding(start = 14.dp, bottom = 12.dp), color = if (card == null) hour.ink else light.ink, fontSize = 14.sp)
            }
        }
    }
}

/** A card is a little apart from the page it lies on, also when both have the same light. */
private fun lerpGround(hour: Light) = androidx.compose.ui.graphics.lerp(hour.ground, hour.ink, .07f)
