package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import kotlin.math.*

// ---------- Tsar, the borzoi ----------
/** A frame as a tiny picture with a thin edge, so he stands out on light and on dark. */
private object Coat { private val kept = HashMap<Triple<String, String, Boolean>, ImageBitmap>()
    fun of(pet: Pet, pose: String, dark: Boolean): ImageBitmap = kept.getOrPut(Triple(pet.key, pose, dark)) { val g = pet.pose(pose); val im = ImageBitmap(Pet.W + 2, Pet.H + 1); val c = Canvas(im); val p = Paint().apply { isAntiAlias = false }; fun at(x: Int, y: Int) = g.getOrNull(y)?.getOrNull(x) ?: '.'
        for (y in -1 until Pet.H) for (x in -1..Pet.W) { var k = at(x, y); if (k == '.') { val near = listOf(at(x - 1, y), at(x + 1, y), at(x, y - 1), at(x, y + 1)); k = if (dark && '#' in near) 'd' else if (!dark && ('o' in near || 'l' in near)) 'l' else '.' }; val v = pet.colors[k] ?: continue; p.color = Color(v); c.drawRect(Rect(x + 1f, y + 1f, x + 2f, y + 2f), p) }; im } }
/** The one you chose. */ val LocalPet = compositionLocalOf { TSAR }
@Composable fun PetArt(pose: String, px: Dp, m: Modifier = Modifier, face: Int = 1, dark: Boolean = pal.dark, pet: Pet = LocalPet.current) = Canvas(m.size(px * (Pet.W + 2), px * (Pet.H + 1)).semantics { spoken = pet.name }) { val im = Coat.of(pet, pose, dark); scale(face.toFloat(), 1f) { drawImage(im, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.None) } }
/** He sits, blinks, and wags when [happy]. */
@Composable fun sitting(happy: Boolean = false): String { val calm = LocalCalm.current; var k by remember { mutableIntStateOf(0) }; LaunchedEffect(calm, happy) { while (!calm) { delay(if (happy) 170L else if (k % 2 == 1) 150L else 2600L + (k * 37 % 5) * 500); k++ } }; return if (happy) (if (k % 2 == 1) "sit" else "sithappy") else if (k % 2 == 1) "sitblink" else "sit" }

/** On Home: he walks up and down his strip, sits, sleeps at night, and says something when you tap him. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun PetCard(ctx: Ctx) { if (!ctx.home("tsar")) return; val pet = LocalPet.current; val voice = pet.voice; val calm = LocalCalm.current || LocalLite.current; val hap = LocalHapticFeedback.current; val hr = rememberHour(); val l = remember(ctx.snap, hr, pet) { barks(pet, ctx.snap, false, hr) }; if (l.isEmpty()) return
    var at by androidx.compose.runtime.saveable.rememberSaveable(ctx.today) { mutableIntStateOf(0) }; val b = l[at % l.size]; val night = hr >= 23 || hr < 6; val x = remember { Animatable(0f) }; var face by remember { mutableIntStateOf(1) }; var act by remember { mutableStateOf("sit") }; var step by remember { mutableIntStateOf(0) }; var pets by remember { mutableIntStateOf(0) }; var glad by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }; val rest = sitting(glad)
    LaunchedEffect(pets) { if (pets > 0) { glad = true; delay(2400); glad = false } }
    var trick by remember { mutableStateOf<Trick?>(null) }; LaunchedEffect(trick) { val x = trick; if (x != null) while (true) { delay(x.ms.toLong()); step++ } }
    LaunchedEffect(calm, night, pet) { trick = null; if (night) { act = "sleep"; while (!calm) { delay(1400); step++ }; return@LaunchedEffect }; act = "sit"; if (calm) return@LaunchedEffect; val r = java.util.Random(); while (true) { delay(5000L + r.nextInt(8000)); if (glad) continue; if (r.nextInt(5) < 3) { val q = pet.tricks[r.nextInt(pet.tricks.size)]; step = 0; trick = q; act = "trick"; if (q.say.isNotEmpty() && r.nextInt(2) == 0 && said.isEmpty()) said = q.say[r.nextInt(q.say.size)]; delay(q.poses.size.toLong() * q.ms * q.times); trick = null; act = "sit"; if (said in q.say) said = "" } else { val to = r.nextFloat(); if (abs(to - x.value) < .15f) continue; face = if (to > x.value) 1 else -1; act = "walk"; x.animateTo(to, tween((abs(to - x.value) * 5200 / pet.pace).toInt(), easing = LinearEasing)); act = "sit" } } }
    LaunchedEffect(act) { if (act == "walk") while (true) { delay(140); step++ } }
    val pose = when { glad -> rest; act == "walk" -> Pet.STEPS[step % 4]; act == "trick" -> trick?.let { it.poses[step % it.poses.size] } ?: rest; act == "sleep" -> if (step % 2 == 0) "sleep" else "sleep2"; else -> rest }
    Column(Modifier.rise().fillMaxWidth().clip(R28).background(pal.card).padding(top = 14.dp)) { Column(Modifier.fillMaxWidth().tap(R20, give = .99f) { hap.performHapticFeedback(HapticFeedbackType.TextHandleMove); said = ""; at++; ctx.store.mark("tsar") }.padding(horizontal = 16.dp), Arrangement.spacedBy(5.dp)) { if (said.isNotEmpty()) Txt(said, T.h2) else { if (b.title.isNotEmpty()) Txt(b.title, T.h2); Txt(b.text, T.body, if (b.title.isEmpty()) pal.ink else pal.dim); if (b.more.isNotEmpty()) Txt(b.more, T.body); if (b.source.isNotEmpty()) Txt(b.source, T.tiny, pal.dim, raw = true) } }
        FlowRow(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { if (b.place.isNotEmpty() && said.isEmpty()) Pill("Take me there", icon = Icons.Rounded.ArrowOutward) { visit(ctx, b.place) }; Pill("Another one", icon = Icons.Rounded.Refresh) { said = ""; at++ } }
        val sky = pal.btn; val dk = pal.dark; BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp).height(100.dp).background(Brush.verticalGradient(if (night) listOf(Color(0xFF23294F), Color(0xFF3A4378)) else listOf(lerp(if (dk) Color(0xFF1B2529) else Color.White, sky, .22f), lerp(if (dk) Color(0xFF1B2529) else Color.White, sky, .38f))))) { val px = 2.6.dp; val w = px * (Pet.W + 2); val room = (maxWidth - w - 16.dp).coerceAtLeast(0.dp); Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(11.dp).background(lerp(sky, Color.Black, .15f)))
            Box(Modifier.align(Alignment.BottomStart).offset(x = 8.dp + room * x.value).padding(bottom = 7.dp).combinedClickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = "Pet him", onDoubleClick = { hap.performHapticFeedback(HapticFeedbackType.LongPress); pets++; said = voice.petted[pets % voice.petted.size] }) { hap.performHapticFeedback(HapticFeedbackType.LongPress); pets++; if (act == "sleep") said = voice.woken[pets % voice.woken.size] else if (pets % 3 == 0) said = voice.petted[pets % voice.petted.size] }) { PetArt(pose, px, face = face, dark = true); if (pets > 0) key(pets) { val k by grow(pets, 1500); if (k < 1f) Canvas(Modifier.matchParentSize()) { val q = px.toPx(); for (i in 0..2) { val a = (k * 1.5f - i * .2f).coerceIn(0f, 1f); if (a > 0) { val o = Offset(size.width * (if (face > 0) .6f + i * .1f else .36f - i * .1f), size.height * .3f - a * 16 * q); HEART.forEach { (hx, hy) -> drawRect(Color(0xFFE0407E).copy(alpha = 1 - a), o + Offset(hx * q, hy * q), Size(q, q)) } } } } } } } } }
private val HEART = listOf(1 to 0, 3 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 4 to 1, 1 to 2, 2 to 2, 3 to 2, 2 to 3)
/** Opens the page he talks about. */
fun visit(ctx: Ctx, place: String) { when (place) { "log" -> ctx.nav.go(Page.Log(ctx.today)); "money" -> openFin(ctx, "Overview"); "lab" -> ctx.nav.go(Page.Sub("Experiment Lab")); "ask" -> ctx.nav.go(Page.Sub("Ask your days")); "phone" -> ctx.nav.go(Page.Sub("Phone time")); "goals" -> ctx.nav.go(Page.Sub("Goals")); "journal" -> ctx.nav.go(Page.Sub("Journal")); "patterns" -> ctx.nav.go(Page.Insight("Connections")); "habits" -> ctx.nav.go(Page.Sub("Habits")); "guide" -> ctx.nav.go(Page.Sub("Guide")) } }

/** In the corner of a page, with something that belongs there. A tap gets a remark. */
@Composable fun PageSeat(ctx: Ctx, title: String) { if (!ctx.home("tsar") || LocalPlain.current) return; val pet = LocalPet.current; val place = placeOf(title); val hap = LocalHapticFeedback.current; val calm = LocalCalm.current; var n by rememberSaveable(title) { mutableIntStateOf(0) }; var k by remember { mutableIntStateOf(0) }; var trick by remember { mutableStateOf<Trick?>(null) }; val rest = sitting()
    LaunchedEffect(trick, calm) { val x = trick; if (x != null) { repeat(x.poses.size * x.times) { delay(x.ms.toLong()); k++ }; trick = null } else if (!calm) { delay(9000L + (n * 7919L + title.length * 1237L) % 16000L); k = 0; trick = pet.tricks.random() } }
    val seat = pet.seat(place); val pose = trick?.let { it.poses[k % it.poses.size] } ?: if (seat == "sit") rest else seat
    Box(Modifier.tap(R16, give = .9f) { hap.performHapticFeedback(HapticFeedbackType.LongPress); (pet.voice.pages[place] ?: pet.voice.petted).let { l -> ctx.say(l[n % l.size]) }; n++; k = 0; trick = pet.tricks[n % pet.tricks.size] }.semantics { role = Role.Button }) { PetArt(pose, 1.25.dp) } }
/** Both of them, to choose from. */
@Composable fun PetPick(ctx: Ctx?, st: com.lifetracker.app.data.Store) { val calm = LocalCalm.current; var k by remember { mutableIntStateOf(0) }; LaunchedEffect(calm) { while (!calm) { delay(420); k++ } }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { PETS.forEach { p -> val on = st.pet === p; val show = if (!on) (if (k % 9 == 8) "sitblink" else "sit") else if (p === JENICA) listOf("sithappy", "sit", "sithappy", "sit", "lie", "bread", "bread2", "bread", "bread2", "bread", "derp", "derp")[k % 12] else listOf("sithappy", "sit", "sithappy", "sit", "bow", "bow", "wag", "stand", "wag", "sit_read", "sit_read", "sit_read")[k % 12]
        Row(Modifier.fillMaxWidth().tap(R28, give = .97f) { st.choosePet(p) }.background(if (on) pal.btn else pal.card).semantics { selected = on; role = Role.RadioButton }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { PetArt(show, 2.2.dp, dark = on || pal.dark, pet = p); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(p.name, T.h1, if (on) Color.White else pal.ink); Txt(p.about, T.small, if (on) Color.White else pal.dim) } } } } }
@Composable fun CompanyScreen() { val ctx = LocalCtx.current; PageList("Company") { item { PetPick(ctx, ctx.store) }; item { Panel { Toggle("On Home and in the corner of pages", ctx.home("tsar"), icon = Icons.Rounded.Pets) { on -> val off = ctx.store.pref("homeOff").split(",").filter { it.isNotEmpty() }.toSet(); ctx.store.setPref("homeOff", (if (on) off - "tsar" else off + "tsar").joinToString(",")) } } }; item { PetCard(ctx) } } }
