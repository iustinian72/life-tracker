package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/** One symbol for every workout. */
val SPORT_ICONS: Map<String, ImageVector> by lazy { mapOf(
    "Gym Push" to Icons.Rounded.ArrowCircleUp, "Gym Pull" to Icons.Rounded.ArrowCircleDown, "Gym Legs" to Icons.AutoMirrored.Rounded.DirectionsWalk, "Gym Upper" to Icons.Rounded.VerticalAlignTop, "Gym Lower" to Icons.Rounded.VerticalAlignBottom, "Gym Full" to Icons.Rounded.AccessibilityNew, "Gym Chest" to Icons.Rounded.Shield, "Gym Back" to Icons.Rounded.Backpack, "Gym Shoulders" to Icons.Rounded.UnfoldMore, "Gym Arms" to Icons.Rounded.FrontHand, "Gym Glutes" to Icons.Rounded.AirlineSeatReclineNormal, "Core and abs" to Icons.Rounded.GridOn, "Calisthenics" to Icons.Rounded.SportsGymnastics, "Powerlifting" to Icons.Rounded.FitnessCenter, "Weightlifting" to Icons.Rounded.FitnessCenter, "Kettlebells" to Icons.Rounded.Scale, "CrossFit" to Icons.Rounded.LocalFireDepartment, "Circuit training" to Icons.Rounded.Loop, "HIIT" to Icons.Rounded.Bolt, "Home workout" to Icons.Rounded.Home,
    "Outdoor running" to Icons.AutoMirrored.Rounded.DirectionsRun, "Treadmill" to Icons.Rounded.Speed, "Walking" to Icons.AutoMirrored.Rounded.DirectionsWalk, "Nordic walking" to Icons.Rounded.NordicWalking, "Cycling" to Icons.AutoMirrored.Rounded.DirectionsBike, "Mountain biking" to Icons.Rounded.PedalBike, "Spinning" to Icons.Rounded.Cyclone, "Elliptical" to Icons.Rounded.AllInclusive, "Stair climber" to Icons.Rounded.Stairs, "Jump rope" to Icons.Rounded.Cable, "Rowing machine" to Icons.Rounded.Rowing, "Aerobics" to Icons.Rounded.Accessibility,
    "Football" to Icons.Rounded.SportsSoccer, "Futsal" to Icons.Rounded.SportsSoccer, "Basketball" to Icons.Rounded.SportsBasketball, "Volleyball" to Icons.Rounded.SportsVolleyball, "Beach volleyball" to Icons.Rounded.BeachAccess, "Handball" to Icons.Rounded.SportsHandball, "Rugby" to Icons.Rounded.SportsRugby, "American football" to Icons.Rounded.SportsFootball, "Baseball" to Icons.Rounded.SportsBaseball, "Cricket" to Icons.Rounded.SportsCricket, "Field hockey" to Icons.Rounded.SportsHockey, "Ice hockey" to Icons.Rounded.SportsHockey, "Water polo" to Icons.Rounded.Waves, "Ultimate frisbee" to Icons.Rounded.Album, "Oina" to Icons.Rounded.SportsBaseball,
    "Tennis" to Icons.Rounded.SportsTennis, "Table tennis" to Icons.Rounded.SportsTennis, "Badminton" to Icons.Rounded.SportsTennis, "Padel" to Icons.Rounded.SportsTennis, "Squash" to Icons.Rounded.SportsTennis, "Pickleball" to Icons.Rounded.SportsTennis,
    "Boxing" to Icons.Rounded.SportsMma, "Kickboxing" to Icons.Rounded.SportsKabaddi, "Muay Thai" to Icons.Rounded.SportsKabaddi, "MMA" to Icons.Rounded.SportsMma, "Wrestling" to Icons.Rounded.SportsKabaddi, "Judo" to Icons.Rounded.SportsMartialArts, "Karate" to Icons.Rounded.SportsMartialArts, "Taekwondo" to Icons.Rounded.SportsMartialArts, "Jiu-jitsu" to Icons.Rounded.SportsMartialArts, "Fencing" to Icons.Rounded.Colorize, "Self-defence" to Icons.Rounded.Security,
    "Swimming" to Icons.Rounded.Pool, "Water aerobics" to Icons.Rounded.Pool, "Diving" to Icons.Rounded.Download, "Scuba diving" to Icons.Rounded.ScubaDiving, "Surfing" to Icons.Rounded.Surfing, "Kitesurfing" to Icons.Rounded.Kitesurfing, "Paddleboarding" to Icons.Rounded.Water, "Kayaking" to Icons.Rounded.Kayaking, "Rowing" to Icons.Rounded.Rowing, "Sailing" to Icons.Rounded.Sailing,
    "Skiing" to Icons.Rounded.DownhillSkiing, "Cross-country skiing" to Icons.Rounded.NordicWalking, "Snowboarding" to Icons.Rounded.Snowboarding, "Ice skating" to Icons.Rounded.IceSkating, "Sledding" to Icons.Rounded.Sledding, "Snowshoeing" to Icons.Rounded.Snowshoeing,
    "Hiking" to Icons.Rounded.Hiking, "Climbing" to Icons.Rounded.Terrain, "Bouldering" to Icons.Rounded.Landscape, "Trail running" to Icons.Rounded.Forest, "Orienteering" to Icons.Rounded.Explore, "Skateboarding" to Icons.Rounded.Skateboarding, "Roller skating" to Icons.Rounded.RollerSkating, "Scooter" to Icons.Rounded.ElectricScooter, "Horse riding" to Icons.Rounded.BedroomBaby, "Parkour" to Icons.Rounded.LocationCity, "Paragliding" to Icons.Rounded.Paragliding, "Fishing" to Icons.Rounded.Phishing, "Gardening" to Icons.Rounded.Yard,
    "Yoga" to Icons.Rounded.SelfImprovement, "Pilates" to Icons.Rounded.AirlineSeatFlat, "Stretching" to Icons.Rounded.OpenInFull, "Mobility" to Icons.Rounded.Sync, "Tai chi" to Icons.Rounded.Spa, "Physiotherapy" to Icons.Rounded.Healing, "Dancing" to Icons.Rounded.MusicNote, "Zumba" to Icons.Rounded.Celebration, "Ballet" to Icons.Rounded.TheaterComedy, "Gymnastics" to Icons.Rounded.SportsGymnastics,
    "Golf" to Icons.Rounded.SportsGolf, "Bowling" to Icons.Rounded.Lens, "Darts" to Icons.Rounded.TrackChanges, "Archery" to Icons.Rounded.MyLocation, "Shooting" to Icons.Rounded.GpsFixed, "Billiards" to Icons.Rounded.Filter8, "Athletics" to Icons.Rounded.Timer, "Triathlon" to Icons.Rounded.Filter3, "Karting" to Icons.Rounded.DirectionsCar, "Motorsport" to Icons.Rounded.SportsMotorsports, "Physical education" to Icons.Rounded.School) }
fun sportIcon(n: String) = SPORT_ICONS[n] ?: iconFor(n) ?: Icons.Rounded.FitnessCenter

/** Chips you can add to and take from right where you use them. keep: why an entry can't go, or null. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun EditChoice(items: List<String>, on: Collection<String>, c: Cat, more: String, add: () -> Unit, change: (List<String>) -> Unit, icon: (String) -> ImageVector? = { iconFor(it) }, keep: (String) -> String? = { null }, tap: (String) -> Unit) {
    var edit by remember { mutableStateOf(false) }; var gone by remember { mutableStateOf<Pair<String, List<String>>?>(null) }; var why by remember { mutableStateOf("") }
    val shown = if (edit) items else items + on.filter { it.isNotBlank() && it !in items }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shown.forEach { t -> if (edit) Row(Modifier.heightIn(min = 44.dp).tap(CircleShape, give = .92f) { val k = keep(t); if (k != null) { why = k; gone = null } else { why = ""; gone = t to items; change(items - t) } }.background(tone(1).soft).semantics(true) { spoken = "${tr("Remove")} ${tr(t)}"; role = Role.Button }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(t, T.h3, tone(1).text, max = 1); Icon(Icons.Rounded.Close, null, Modifier.padding(start = 6.dp).size(18.dp), tint = tone(1).text) }
            else Pill(t, t in on, c.c, c.on, icon(t)) { tap(t) } }
        if (!edit) Pill(more, icon = Icons.Rounded.Add) { gone = null; add() }
        if (items.isNotEmpty() || edit) Pill(if (edit) "Done" else "Edit list", edit, icon = if (edit) Icons.Rounded.Check else Icons.Rounded.Edit) { edit = !edit; gone = null; why = "" } }
        if (why.isNotEmpty()) Txt(why, T.small, pal.dim)
        gone?.let { (n, old) -> Row(verticalAlignment = Alignment.CenterVertically) { Txt("$n removed", T.small, pal.dim, Modifier.weight(1f)); Pill("Undo", icon = Icons.AutoMirrored.Rounded.Undo) { change(old); gone = null } } } } }

/** Every sport there is room for, in groups, with search. What isn't here can be added by name. */
@Composable fun SportSheet(title: String, on: Collection<String>, close: () -> Unit, pick: (String) -> Unit) { var q by remember { mutableStateOf("") }; var g by remember { mutableStateOf(SPORTS[0].first) }; val f = q.trim()
    val l = if (f.isEmpty()) SPORTS.first { it.first == g }.second else ALL_SPORTS.filter { f.lowercase() in it.lowercase() || f.lowercase() in tr(it).lowercase() }
    Sheet(title, close, Icons.Rounded.SportsHandball) { Field(q, "Search or type your own") { q = it.take(40).replace("\n", "") }
        if (f.isEmpty()) Tabs(SPORTS.map { it.first }, g, Cat.HEALTH.c, Cat.HEALTH.on, icon = { null }) { g = it }
        val cols = if (LocalPlain.current || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) 2 else 3
        Column(Modifier.heightIn(min = 200.dp), Arrangement.spacedBy(8.dp)) { l.chunked(cols).forEach { r -> Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { r.forEach { s -> val x = s in on; Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 88.dp).tap(R20, give = .94f) { pick(s) }.background(if (x) Cat.HEALTH.c else pal.sunk).semantics(true) { selected = x; role = Role.Checkbox }.padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) { Icon(if (x) Icons.Rounded.CheckCircle else sportIcon(s), null, Modifier.size(28.dp), tint = if (x) Cat.HEALTH.on else Cat.HEALTH.mark); Txt(s, T.small, if (x) Cat.HEALTH.on else pal.ink, Modifier.padding(top = 4.dp), 2, TextAlign.Center) } }; repeat(cols - r.size) { Spacer(Modifier.weight(1f)) } } }
            val own = f.replace(" + ", " & "); if (f.length > 1 && ALL_SPORTS.none { it.equals(f, true) || tr(it).equals(f, true) }) BigButton("Add my own", Cat.HEALTH.c, Cat.HEALTH.on, icon = Icons.Rounded.Add) { pick(own); q = "" } }
        BigButton("Done", icon = Icons.Rounded.Check) { close() } } }

/** Which workouts a day had. More than one is fine. */
@Composable fun WorkoutPick(ctx: Ctx, l: DayLog, set: ((DayLog) -> DayLog) -> Unit) { var open by remember { mutableStateOf(false) }; val types = ctx.data.workoutTypes; val mine = remember(types) { byUse(types, ctx.data.days, ctx.today) }
    EditChoice(mine, l.workouts, Cat.HEALTH, "More sports", { open = true }, { n -> ctx.store.edit { it.copy(workoutTypes = n) } }, ::sportIcon) { t -> set { it.flip(t) } }
    if (open) SportSheet("What did you do?", l.workouts, { open = false }) { t -> if (t !in ctx.data.workoutTypes) ctx.store.edit { it.copy(workoutTypes = it.workoutTypes + t) }; set { it.flip(t) } } }

/** Every sport you did, most often first. */
@Composable fun SportList(ctx: Ctx) { val rows = remember(ctx.snap) { sportRows(ctx.e) }; val avg = remember(ctx.snap) { ctx.snap.ins.workoutTypes.associateBy { it.name } }; var pick by remember { mutableStateOf<SportRow?>(null) }; var all by remember { mutableStateOf(false) }; if (rows.isEmpty()) { Empty("Choose a sport when you log a workout and it shows up here."); return }
    Panel { (if (all) rows else rows.take(8)).forEach { r -> KV(r.name, "${r.days} ${if (r.days == 1) "day" else "days"}", listOfNotNull(if (r.min > 0) "${Fmt.dur(r.min / 60.0)} in total" else null, "last on ${Fmt.dm(r.last)}").joinToString(", "), icon = sportIcon(r.name)) { pick = r } }; if (rows.size > 8) Pill(if (all) "Show fewer" else "Show all ${rows.size}", icon = if (all) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore, m = Modifier.fillMaxWidth()) { all = !all } }
    pick?.let { r -> val t = avg[r.name]; Sheet(r.name, { pick = null }, sportIcon(r.name)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Stat("Days", "${r.days}", Modifier.weight(1f), "${r.last30} in the last 30"); Stat("Time", if (r.min > 0) Fmt.dur(r.min / 60.0) else "–", Modifier.weight(1f), "in total") }
        Panel(color = pal.sunk) { KV("Usual length", r.usual?.let { Fmt.dur(it / 60.0) } ?: "–", "On days with only this sport"); r.longest?.let { KV("Longest", Fmt.dur(it / 60.0), icon = Icons.Rounded.EmojiEvents) }; r.weekday?.let { KV("Most often on", Fmt.WDL[it - 1], icon = Icons.Rounded.CalendarMonth) }
            KV("Last time", Fmt.date(r.last), icon = Icons.Rounded.History) { pick = null; ctx.nav.go(Page.Log(r.last)) } }
        if (t != null && t.life.ok) Panel(color = pal.sunk) { Txt("On days with it", T.h3); KV("Life Score", Fmt.n0(t.life), if (t.diff.ok) "${Fmt.signed(t.diff)} against rest days" else null, ctx.e.level(S.LIFE, t.life)); if (t.mood.ok) KV("Mood", Fmt.n1(t.mood)); if (t.prod.ok) KV("Productivity", Fmt.n1(t.prod)) } else Txt("Averages for those days show after 3 of them.", T.small, pal.dim) } } }
