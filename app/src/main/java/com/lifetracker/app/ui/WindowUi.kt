package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/*
 * The window at the top of Home: the sky, where the flight is going, and the edge of the Earth. Painted once in the big pixels of the grid and kept.
 * Words stand on top, so nothing bright is ever painted behind them.
 */

/** What can be seen outside. [goal]: null while nobody flies anywhere. [part]: how much of the way is behind you, and so how large the goal has become. */
class Vista(val goal: Goal?, val part: Float, val lit: Float = 1f, val growing: Boolean = true)
/** The real Moon, but never so thin that only a black disc is left around the new moon. */ fun seen(lit: Float) = lit.coerceIn(.30f, 1f)
/** How large the goal is, in steps of the grid. It only ever grows. */ fun goalSize(part: Float) = (14 + 62 * part.coerceIn(0f, 1f)).roundToInt()

private val WEAVE = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
internal fun weave(x: Int, y: Int) = WEAVE[(y and 3) * 4 + (x and 3)] / 16f - .47f
private fun chance(n: Int): Float { val v = sin(n * 127.1) * 43758.5453; return (v - floor(v)).toFloat() }
internal fun over(a: Int, b: Int, k: Float): Int { fun c(s: Int) = ((a shr s and 255) * (1 - k) + (b shr s and 255) * k).roundToInt()
        return (255 shl 24) or (c(16) shl 16) or (c(8) shl 8) or c(0) }

/** The whole view as one number for each big pixel. [sky]: its colours from the top down. [stars]: none by day. */
/* [head]: the top of a page that is not Home, with the goal small at the right edge and no Earth. */ fun windowPixels(w: Int, h: Int, sky: IntArray, stars: IntArray, glow: Int, x: Vista, /** The view of the theme. */ pane: ThemeView? = null, /** Fly to what the theme shows instead of the Moon. */ own: Boolean = true, head: Boolean = false, /** Only the sky. */ bare: Boolean = false): IntArray { val o = IntArray(w * h)
    for (j in 0 until h) for (i in 0 until w) o[j * w + i] = if (pane != null) { /* no stars where the numbers stand */ if (bare) pane.calm(i, j, max(h, 300)) else if (head) pane.calm(i, j, 240) else if (j < 74) pane.calm(i, j, h) else pane.at(i, j, h) } else sky[(j.toFloat() / h * sky.size + weave(i, j) * .7f).toInt().coerceIn(0, sky.size - 1)]
    // no stars where the numbers stand
    if (stars.isNotEmpty() && pane == null) for (i in 0 until w * h / 620) { val a = (chance(i) * w).toInt(); val b = 6 + (chance(i + 200) * (h - 22)).toInt(); if (if (bare) false else if (head) a < w * .62f && b < h * .74f else b < 74) continue; o[b * w + a] = stars[if (i % 3 == 0) 0 else 1 % stars.size] }
    if (bare) return o
    fun put(p: IntArray, n: Int, m: Int, cx: Int, cy: Int, k: Int = 1) { for (b in 0 until m * k) for (a in 0 until n * k) { val c = p[b / k * n + a / k]; val u = cx - n * k / 2 + a; val v = cy - m * k / 2 + b; if (u in 0 until w && v in 0 until h) { val al = c ushr 24; if (al > 250) o[v * w + u] = c else if (al > 20) o[v * w + u] = over(o[v * w + u], c, al / 255f) } } }
    fun shine(cx: Int, cy: Int, r: Int) { for (b in max(0, cy - r - 14) until min(h, cy + r + 14)) for (a in max(0, cx - r - 14) until min(w, cx + r + 14)) { val d = hypot((a - cx).toFloat(), (b - cy).toFloat()); if (d >= r && d < r + 14) { val v = (1 - (d - r) / 14) * .4f + weave(a, b) * .22f; if (v > .12f) o[b * w + a] = over(o[b * w + a], glow, v * .7f) } } }
    fun stand(r: Int, a: Int, b: Int): Boolean { val s = (if (own) pane?.near(r) else null) ?: return false; lay(o, w, h, s.dots, s.w, s.h, a + s.x, b + s.y); return true }
    if (head) { val r = (goalSize(if (x.goal == null) .45f else x.part) / 3).coerceIn(9, max(9, (h - 8) / 3)); val a = w - 34; val b = h - r - 7
        if (x.goal == Goal.ORBIT) put(dock(true), DOCK_W, DOCK_H, w - 36, h - 30) else if (x.goal == Goal.MARS || !stand(r, a, b)) { shine(a, b, r); put(if (x.goal == null) world(World.MOON, 2 * r, seen(x.lit), x.growing) else world(if (x.goal == Goal.MARS) World.MARS else World.MOON, 2 * r), 2 * r, 2 * r, a, b) }; return o }
    val cx = (w * .695f).roundToInt(); val cy = h - 80
    when (x.goal) { null -> if (!stand(18, w - 36, h - 124)) { val r = 13; shine(w - 34, h - 128, r); put(world(World.MOON, 2 * r, seen(x.lit), x.growing), 2 * r, 2 * r, w - 34, h - 128) }
        Goal.ORBIT -> put(dock(true), DOCK_W, DOCK_H, cx, cy, 1 + (x.part * 2.4f).toInt().coerceIn(0, 2)); else -> if (x.goal == Goal.MARS || !stand(goalSize(x.part), cx, cy)) { val r = goalSize(x.part); shine(cx, cy, r); put(world(if (x.goal == Goal.MARS) World.MARS else World.MOON, 2 * r), 2 * r, 2 * r, cx, cy) } }
    // only the top of the Earth is in the picture
    if (pane != null && !pane.earth) return o
    val r = if (x.goal == null) 150 else 131; /* lying on its side, so that land and sea are on top and not the ice */ val e = world(World.EARTH, 2 * r); put(IntArray(e.size) { e[it % (2 * r) * 2 * r + it / (2 * r)] }, 2 * r, 2 * r, if (x.goal == null) 70 else 36, h - 31 + r); return o }

private val VIEWS = object : LinkedHashMap<String, ImageBitmap>(8, .75f, true) { override fun removeEldestEntry(e: Map.Entry<String, ImageBitmap>) = size > 9 }
/** The colours of the sky in this theme, and its stars. Themes that have no view of their own yet keep their colours. */
@Composable private fun skyOf(): Triple<IntArray, IntArray, Int> { val p = pal; val night = STERN.value && LocalFx.current == Fx.STARS; return remember(p, night) { val s = if (night && p.dark) Hue.sky else listOf(0f, .33f, .66f, 1f).map { lerp(p.map, lerp(p.map, p.btn, if (p.dark) .20f else .16f), it) }; Triple(s.map { it.toArgb() }.toIntArray(), if (p.dark) Hue.stars.map { it.toArgb() }.toIntArray() else IntArray(0), (if (p.dark) Hue.moonlight else p.dim).toArgb()) } }
@Composable fun skyTop(): Color = if (onlyMode(LocalLook.current) != null) pal.map else Color(skyOf().first[0])
/** The view, painted in the background the first time. */
@Composable fun WindowView(x: Vista, m: Modifier, /** See [OUR_MOON]. */ own: Boolean = !MOON_ONLY.value, head: Boolean = false, bare: Boolean = false) { val c = LocalContext.current; val look = LocalLook.current; val (sky, stars, glow) = skyOf(); var box by remember { mutableStateOf(IntSize.Zero) }; val g = LocalDensity.current.grid().toInt(); val w = (box.width + g - 1) / g; val h = (box.height + g - 1) / g
    val key = "$head.$bare.$w.$h.${x.goal}.${goalSize(x.part)}.${if (x.goal == null) (x.lit * 20).roundToInt() else 0}.${x.growing}.${sky.contentHashCode()}.$look.$own"; val had = synchronized(VIEWS) { VIEWS[key] }; val pic by produceState(had, key) { value = had ?: if (w < 20 || h < (if (head) 24 else 90)) null else withContext(Dispatchers.Default) { pixelPicture(windowPixels(w, h, sky, stars, glow, x, ThemeViews.of(c, look), own, head, bare), w, h).also { synchronized(VIEWS) { VIEWS[key] = it } } } }
    Canvas(m.onSizeChanged { box = it }.background(Color(sky[0]))) { pic?.let { drawImage(it, dstSize = IntSize(it.width * g, it.height * g), filterQuality = FilterQuality.None) } } }

/** How high the window is: as in the plan, but never more than half of a small screen. */
@Composable fun windowHeight(): Dp { val c = LocalConfiguration.current; return min(CELL * 222, (c.screenHeightDp * .385f).dp.coerceAtLeast(250.dp)) }

/** Your ship on its way, with the distance that is left. Everything in it leads to the flight, and the ship turns with a finger. */
@Composable fun ShipWindow(ctx: Ctx, g: Campaign?, done: Boolean) { val look = shipLook(ctx); val luna = remember(ctx.today) { lunaAt(System.currentTimeMillis()) }; val hours = remember(ctx.snap) { Hours(ctx.snap) }; val far = g?.c?.goal; val part = (g?.ground ?: 0.0).toFloat(); val big = bigText(); val high = windowHeight(); val calm = LocalCalm.current; val own = ctx.store.pref(OUR_MOON) != "1"; val other = own && ThemeViews.flies(LocalContext.current, LocalLook.current)
    Box(Modifier.fillMaxWidth().height(high).then(if (g != null) Modifier.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = tr("Open the flight")) { ctx.nav.go(Page.Moon) } else Modifier)) {
        WindowView(Vista(far, part, luna.lit.toFloat(), luna.growing), Modifier.matchParentSize(), own); if (LocalFx.current != Fx.STARS) Box(Modifier.matchParentSize().season(LocalFx.current, true))
        // the flame flickers for a moment when the page opens, and then it stands still
        var s by remember { mutableFloatStateOf(0f) }; LaunchedEffect(calm) { if (!calm) repeat(30) { delay(120); s += .12f } }
        TurnShip(look, Modifier.align(Alignment.BottomStart).padding(bottom = CELL * 20).size(CELL * 132, min(CELL * 142, high * .68f)), lean = -.72f, zoom = .86f, fire = { if (g == null) 0f else .75f }, clock = { s })
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 4.dp), Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { if (g == null) { Count(hours.total.toDouble(), T.huge); Txt(if (hours.total == 1) "flight hour" else "flight hours", T.h3, max = 1) } else if (g.arrived) Txt("You can land", T.huge, max = 2) else { val left = g.c.goal.km * (1 - g.ground); val mio = left >= 1e6; Count(if (mio) left / 1e6 else left, T.huge, fmt = { if (mio) Fmt.n1(it) else Fmt.n0(it) }); Txt(when (far) { Goal.MARS -> "million km to Mars"; Goal.ORBIT -> "km to the station"; else -> if (other) "km to go" else "km to the Moon" }, T.h3, max = if (big) 2 else 1) } }
            Column(Modifier.widthIn(max = if (big) 150.dp else 190.dp).padding(top = 10.dp), horizontalAlignment = Alignment.End) { Txt(if (g != null) g.c.name else "Free orbit", T.h3, max = 2, align = TextAlign.End); Txt(if (g != null) "day ${g.day} of ${g.c.days}" else if (hours.laps == 0) "Your first lap starts with your first day" else if (hours.laps == 1) "1 lap around the Earth" else "${hours.laps} laps around the Earth", T.small, pal.ink, max = 2, align = TextAlign.End) } }
        WindowDog(ctx, done, Modifier.align(Alignment.BottomEnd).padding(end = CELL * 6)) } }

/** The dog at the edge of the window. He sits by day and lies down once the day is in. A tap and he says something, a long one opens his page. */
@OptIn(ExperimentalFoundationApi::class) @Composable private fun WindowDog(ctx: Ctx, done: Boolean, m: Modifier) { if (!ctx.home("tsar")) return; var glad by remember { mutableIntStateOf(0) }; LaunchedEffect(glad) { if (glad > 0) { delay(1900); glad = 0 } }; val rest = sitting(glad > 0); val hap = LocalHapticFeedback.current
    Box(m.combinedClickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = tr("Pet him"), onLongClick = { ctx.nav.go(Page.Sub("Company")) }) { glad++; ctx.store.mark("stroke"); Sound.of(Snd.WOOF, glad % 2); hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) }) { PetArt(if (done && glad == 0) "lie" else rest, CELL, dark = pal.dark) } }

/** What stays at the top when the page is scrolled: the distance and the goal, small. */
@Composable fun SmallWindow(g: Campaign?, m: Modifier) { val top = skyTop(); val go = pal.go
    Box(m.fillMaxWidth().background(top)) { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp).heightIn(min = 38.dp), verticalAlignment = Alignment.CenterVertically) {
            if (g == null) Txt("Free orbit", T.h1, max = 1) else if (g.arrived) Txt("You can land", T.h1, max = 1) else { val left = g.c.goal.km * (1 - g.ground); val mio = left >= 1e6; Txt(if (mio) Fmt.n1(left / 1e6) else Fmt.n0(left), T.h1, max = 1); Txt(if (mio) "million km" else "km", T.h3, m = Modifier.padding(start = 10.dp), max = 1) }
            Spacer(Modifier.weight(1f)); val n = 24; val c = LocalContext.current; val look = LocalLook.current; val own by produceState<ImageBitmap?>(null, look) { value = withContext(Dispatchers.Default) { ThemeViews.of(c, look)?.near(10)?.let { pixelPicture(it.dots, it.w, it.h) } } }; val pic = own?.takeIf { g?.c?.goal != Goal.MARS && g?.c?.goal != Goal.ORBIT } ?: remember(g?.c?.goal) { when (g?.c?.goal) { Goal.ORBIT -> pixelPicture(dock(true), DOCK_W, DOCK_H); Goal.MARS -> pixelPicture(world(World.MARS, n), n, n); else -> pixelPicture(world(World.MOON, n), n, n) } }; Canvas(Modifier.size(CELL * 26)) { val q = max(1, (size.minDimension / max(pic.width, pic.height)).toInt()); drawImage(pic, dstOffset = IntOffset(((size.width - pic.width * q) / 2).toInt(), ((size.height - pic.height * q) / 2).toInt()), dstSize = IntSize(pic.width * q, pic.height * q), filterQuality = FilterQuality.None) } }
        Canvas(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(CELL * 2)) { drawRect(go) } } }
