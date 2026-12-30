package com.lifetracker.app.ui

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.data.Share
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Look
import kotlinx.coroutines.*
import kotlin.math.*

/** One way into a part of the app: a sign and a word. */
class Door(val name: String, val icon: ImageVector, val c: Color, val note: String = "", val go: (Ctx) -> Unit)
private fun sub(name: String, icon: ImageVector, c: Color, note: String = "", page: String = name) = Door(name, icon, c, note) { it.nav.go(Page.Sub(page)) }

@Composable private fun DoorTile(ctx: Ctx, d: Door, m: Modifier) = Column(m.tap(R20, give = .92f) { d.go(ctx) }.semantics(true) { role = Role.Button }.padding(vertical = 8.dp, horizontal = 2.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { Box(Modifier.size(54.dp).clip(R16).hero(d.c, lerp(d.c, Color.Black, .25f)), Alignment.Center) { Icon(d.icon, null, Modifier.size(27.dp), tint = mark(d.c)) }; Fit(d.name, T.tiny, pal.ink) }
/** Doors side by side, four in a row, or three with large text. */
@Composable fun Doors(ctx: Ctx, l: List<Door>, title: String? = null) { val per = if (LocalDensity.current.fontScale >= 1.3f) 3 else 4; Panel(pad = 8.dp) { if (title != null) Txt(title, T.h3, pal.dim, Modifier.padding(start = 8.dp, top = 6.dp)); l.chunked(per).forEach { r -> Row(Modifier.fillMaxWidth()) { r.forEach { DoorTile(ctx, it, Modifier.weight(1f)) }; repeat(per - r.size) { Spacer(Modifier.weight(1f)) } } } } }
/** The most used parts, right on Home. */
fun homeDoors(ctx: Ctx): List<Door> = buildList { add(sub("Journal", Icons.Rounded.AutoStories, Cat.MOOD.c)); add(sub("Goals", Icons.Rounded.Flag, YES)); add(sub("Trackers", Icons.Rounded.PlaylistAdd, Cat.PROD.c)); add(sub("Streaks", Icons.Rounded.LocalFireDepartment, Color(0xFFC96A00)))
    add(if (ctx.store.edition == Edition.ACE) sub("Experiments", Icons.Rounded.Science, Color(0xFF6D2FC0), page = "Experiment Lab") else if (ctx.home("tools")) sub("Letters", Icons.Rounded.Mail, Color(0xFF6D2FC0)) else sub("Ask", Icons.Rounded.QuestionAnswer, Color(0xFF6D2FC0), page = "Ask your days")); add(Door("Achievements", Icons.Rounded.EmojiEvents, Color(0xFF8B3FD6)) { it.nav.go(Page.Sub("Achievements")) }); add(sub("Recaps", Icons.Rounded.AutoAwesome, Color(0xFF2468D8))); add(Door("Lock in", Icons.Rounded.CenterFocusStrong, Color(0xFF2458FF)) { it.lockIn() }) }

/** Your picture in the corner of every main page, with the way to the next level around it. */
@Composable fun CornerFace(ctx: Ctx, size: Dp = 52.dp) { val l = remember(ctx.snap) { lookOf(ctx.snap) }; val h = remember(ctx.snap) { Hours(ctx.snap) }; Box(Modifier.tap(CircleShape, give = .88f) { ctx.nav.go(Page.You) }.semantics(true) { role = Role.Button; spoken = "Your profile, ${h.rank.label}, ${h.total} flight hours" }) { Face(l, ctx.data.name, size, h.part.toFloat()) } }

/** Who you are, wide: on top of You and of the profile. */
@Composable fun ProfileHero(ctx: Ctx, tap: (() -> Unit)? = null, edit: () -> Unit, share: () -> Unit) = ShipHero(ctx, tap, edit, share)

/** Everything about you and everything the app can do, on one page. Nothing hides behind another menu. */
@Composable fun YouScreen() { val ctx = LocalCtx.current; val a = ctx.data; val streak = ctx.e.streakNow(Streak.LOG); val run = ctx.snap.w.events.firstOrNull { it.status == "Active" && !it.ev.experiment }; val b = backupState(ctx); val ace = ctx.store.edition == Edition.ACE
    PageList("You", false, { SearchBar(ctx) }) { if (ctx.hint("more")) item { Hint(ctx, "more") }; item { ProfileHero(ctx, { ctx.nav.go(Page.Sub("Profile")) }, { ctx.nav.go(Page.Sub("Customize")) }) { ctx.nav.go(Page.Sub("Your cards")) } }
        val big = listOf(sub("Achievements", Icons.Rounded.EmojiEvents, Color(0xFF8B3FD6), if (!a.featsOn) "Off" else "${a.feats.size} of ${FEATS.size}"), sub("Streaks", Icons.Rounded.LocalFireDepartment, Color(0xFFC96A00), if (streak > 0) "$streak ${if (streak == 1) "day" else "days"}" else "None yet"), sub("Friends", Icons.Rounded.Group, Color(0xFFB92660), a.rivals.size.let { if (it == 0) "Swap a card" else "$it ${if (it == 1) "friend" else "friends"}" }, "Profile"), sub("Recaps", Icons.Rounded.AutoAwesome, Color(0xFF2468D8), "Week, month, year"))
        big.chunked(2).forEach { r -> item { Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { r.forEach { d -> Row(Modifier.weight(1f).fillMaxHeight().rise().tap(R20, give = .95f) { d.go(ctx) }.hero(d.c, lerp(d.c, Color.Black, .3f)).semantics(true) { role = Role.Button }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(d.icon, null, Modifier.size(30.dp), tint = mark(d.c)); Column(Modifier.padding(start = 12.dp)) { Fit(d.name, T.h3, Color.White); Txt(d.note, T.tiny, Color.White.copy(alpha = .8f), max = 2) } } } } } }
        item { Doors(ctx, listOfNotNull(sub("Goals", Icons.Rounded.Flag, YES), if (Cat.HABITS in ctx.cats) sub("Habits", Icons.Rounded.Checklist, Cat.HABITS.c) else null, sub("Trackers", Icons.Rounded.PlaylistAdd, Cat.PROD.c), sub("Events", Icons.Rounded.Event, Cat.SCREEN.c), sub("Journal", Icons.Rounded.AutoStories, Cat.MOOD.c), if (Cat.FIN in ctx.cats) Door("Money", Icons.Rounded.Payments, Cat.FIN.c) { openFin(it, "Overview") } else null, if (Cat.SCREEN in ctx.cats) sub("Phone time", Icons.Rounded.PhoneAndroid, Cat.SCREEN.c) else null, sub("Letters", Icons.Rounded.MarkunreadMailbox, Color(0xFF3A4C8F))), "What you track") }
        item { Doors(ctx, listOfNotNull(if (ace) sub("Experiments", Icons.Rounded.Science, Color(0xFF6D2FC0), page = "Experiment Lab") else null, sub("Ask", Icons.Rounded.QuestionAnswer, Color(0xFF6D2FC0), page = "Ask your days"), sub("Studies", Icons.Rounded.School, Cat.PROD.c), sub("Records", Icons.Rounded.Leaderboard, Color(0xFFC96A00)), sub("Versus", Icons.Rounded.Bolt, Color(0xFFB92660)), Door("Lock in", Icons.Rounded.CenterFocusStrong, Color(0xFF2458FF)) { it.lockIn() }, sub(ctx.store.pet.name, Icons.Rounded.Pets, Color(0xFFB4532A), page = "Company")), "Find out and play") }
        item { Doors(ctx, listOf(sub("Settings", Icons.Rounded.Settings, Color(0xFF54645F)), sub("Look", Icons.Rounded.Palette, Color(0xFF8B3FD6)), sub("Widgets", Icons.Rounded.Widgets, Cat.PROD.c), sub("Backup", Icons.Rounded.SaveAlt, if (b.level >= 5) YES else NO), sub("Computer", Icons.Rounded.Computer, Color(0xFF2468D8), page = "Connect a computer"), sub("Lists", Icons.Rounded.Tune, Cat.FIN.c), sub("Guide", Icons.AutoMirrored.Rounded.MenuBook, Cat.HEALTH.c), sub("Help", Icons.Rounded.SupportAgent, Color(0xFF54645F), page = "Help and versions")), "The app") }
        run?.let { r -> item { Panel(pad = 8.dp) { LinkRow("Now: ${r.ev.name.ifBlank { r.ev.type }}", "Events and breaks", Icons.Rounded.Event, Cat.SCREEN.c) { ctx.nav.go(Page.Sub("Events")) } } } } } }

/** Leads to Moonshot while no flight is on. */
@Composable fun MoonInvite(ctx: Ctx) { if (!flies(ctx.store.edition) || !ctx.home("moon") || ctx.data.conquest() != null) return; val clock = space(); val flown = ctx.data.conquests().size; val x = remember(ctx.today) { DRIVES[Math.floorMod(ctx.today, DRIVES.size - 1)] }
    Box(Modifier.rise().fillMaxWidth().height(170.dp).tap(R28, give = .97f) { ctx.nav.go(Page.Moon) }.drawBehind { departure(clock.value, x.deep, x.glow, .35f, ctx.today % 3) }.semantics { role = Role.Button }) { Column(Modifier.padding(18.dp).fillMaxHeight()) { Txt("Moonshot", T.h1, Color.White); Txt(if (flown == 0) "${DRIVES.size - 1} missions, two paths in each" else "Where to next?", T.small, Color.White.copy(alpha = .85f)); Spacer(Modifier.weight(1f)); Row(Modifier.clip(PILL).background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.RocketLaunch, null, Modifier.size(18.dp), tint = Color.Black); Txt("Choose your mission", T.h3, Color.Black, Modifier.padding(start = 8.dp)) } } } }
