package com.lifetracker.desk

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.platform.SystemFont
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

/** The phone app's colours. */
class Pal(val dark: Boolean, val map: Color, val card: Color, val sunk: Color, val ink: Color, val dim: Color, val line: Color, val btn: Color)
val LightPal = Pal(false, Color(0xFFE8EFEB), Color(0xFFFFFFFF), Color(0xFFF0F4F2), Color(0xFF14231F), Color(0xFF54645F), Color(0xFFD3DDD8), Color(0xFF0B8A4D))
val DarkPal = Pal(true, Color(0xFF10181B), Color(0xFF1B2529), Color(0xFF27343A), Color(0xFFF0F5F4), Color(0xFFA3B4B4), Color(0xFF34434A), Color(0xFF0B8A4D))
val LocalPal = staticCompositionLocalOf { LightPal }
val pal: Pal @Composable get() = LocalPal.current
val Cat.c get() = Color(color)
/** Stays readable as text or a thin line on dark. */
fun Cat.on(p: Pal) = if (p.dark) lerp(c, Color.White, .32f) else c

class Tone(val fill: Color, val soft: Color, val text: Color)
private val LEVELS = listOf(Color(0xFF9AA8A6), Color(0xFFE5484D), Color(0xFFF2762E), Color(0xFFF2B90C), Color(0xFF8CCB3F), Color(0xFF2FA84F), Color(0xFF2F7DEB))
private val DEEP = listOf(Color(0xFF54645F), Color(0xFFB02A2D), Color(0xFFA04300), Color(0xFF7A5E00), Color(0xFF4A6C00), Color(0xFF006B2E), Color(0xFF1C5ABE))
private val PALE = listOf(Color(0xFFA3B4B4), Color(0xFFFFA69E), Color(0xFFFFBC9C), Color(0xFFFFDA7D), Color(0xFFC0EC85), Color(0xFF7FE196), Color(0xFFA3C5FE))
fun tone(l: Int, p: Pal) = l.coerceIn(0, 6).let { Tone(LEVELS[it], lerp(p.card, LEVELS[it], if (p.dark) .28f else if (it == 0) .1f else .2f), if (p.dark) PALE[it] else DEEP[it]) }
val LEVEL_NAMES = listOf("Not scored", "Far from goal", "Well short", "Falling short", "Close to goal", "At goal", "Beyond goal")

/** Bahnschrift is the lettering of German road and rail signs and comes with Windows. Signs and numbers use it, sentences use Segoe UI. */
private val SIGN = FontFamily(SystemFont("Bahnschrift", FontWeight.Normal), SystemFont("Bahnschrift", FontWeight.SemiBold), SystemFont("Bahnschrift", FontWeight.Bold))
private val READ = FontFamily(SystemFont("Segoe UI", FontWeight.Normal), SystemFont("Segoe UI", FontWeight.SemiBold), SystemFont("Segoe UI", FontWeight.Bold))
private fun sign(s: Int, w: FontWeight = FontWeight.Bold, l: Int = s + 4) = TextStyle(fontFamily = SIGN, fontSize = s.sp, lineHeight = l.sp, fontWeight = w, fontFeatureSettings = "tnum")
object T { val giant = sign(76, l = 76); val huge = sign(34); val h1 = sign(24); val h2 = sign(18); val num = sign(15); val label = sign(14, FontWeight.SemiBold); val small = sign(12, FontWeight.Normal, 15)
    val body = TextStyle(fontFamily = READ, fontSize = 14.sp, lineHeight = 20.sp); val note = TextStyle(fontFamily = READ, fontSize = 12.5.sp, lineHeight = 17.sp) }

@Composable fun Txt(s: String, st: TextStyle = T.body, c: Color = pal.ink, m: Modifier = Modifier, max: Int = Int.MAX_VALUE) = Text(s, m, color = c, style = st, maxLines = max, overflow = TextOverflow.Ellipsis)

/** Clickable with a hand, a hover shade and a visible ring for people who use Tab. */
@Composable fun Modifier.press(shape: Shape = RoundedCornerShape(8.dp), name: String? = null, f: () -> Unit): Modifier { val i = remember { MutableInteractionSource() }; val hot by i.collectIsHoveredAsState(); val foc by i.collectIsFocusedAsState(); val p = pal
    return clip(shape).background(if (hot) p.ink.copy(alpha = .07f) else Color.Transparent).then(if (foc) Modifier.border(2.dp, p.btn, shape) else Modifier).pointerHoverIcon(PointerIcon.Hand).then(if (name != null) Modifier.semantics { contentDescription = name } else Modifier).clickable(i, null, role = Role.Button, onClick = f) }
@Composable fun Ico(i: ImageVector, c: Color = pal.dim, size: Dp = 18.dp) = Icon(i, null, Modifier.size(size), tint = c)
@Composable fun IconBtn(i: ImageVector, name: String, c: Color = pal.ink, f: () -> Unit) = Box(Modifier.size(34.dp).press(CircleShape, name, f), Alignment.Center) { Ico(i, c, 20.dp) }

/** The round sign of a line, as on a metro map. */
@Composable fun Bullet(c: Cat, size: Dp = 24.dp, faded: Boolean = false) = Box(Modifier.size(size).background(c.c.copy(alpha = if (faded) .35f else 1f), CircleShape), Alignment.Center) { Text(c.bullet, color = Color.White, style = T.num.copy(fontSize = (size.value * .56f).sp, lineHeight = (size.value * .6f).sp)) }
@Composable fun Score(v: Double, l: Int, st: TextStyle = T.num, m: Modifier = Modifier) { val t = tone(l, pal); Box(m.background(t.soft, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 2.dp), Alignment.Center) { Txt(Fmt.n0(v), st, t.text, max = 1) } }
