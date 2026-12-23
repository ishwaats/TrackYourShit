package com.trackyourshit.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch

@Composable
fun DiaryScreen(
    day: Long,
    onDayChange: (Long) -> Unit,
    onAdd: (meal: Int) -> Unit,
    onDescribe: (meal: Int) -> Unit,
    onPlan: () -> Unit,
) {
    val db = Graph.db
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val entries by remember(day) { db.log().forDay(day) }.collectAsState(initial = emptyList())
    val goals by Graph.prefs.goals.collectAsState()
    val profile by Graph.prefs.profile.collectAsState()
    val weights by remember { db.weights().all() }.collectAsState(initial = emptyList())
    val kg = weights.firstOrNull { it.day <= day }?.kg ?: weights.lastOrNull()?.kg
    var editing by remember { mutableStateOf<LogEntry?>(null) }

    // A few weeks of daily totals for the sticker row and the streak.
    val t0 = today()
    val weekStart = day - (java.time.LocalDate.ofEpochDay(day).dayOfWeek.value - 1)
    val totals by remember(weekStart) { db.log().totals(minOf(weekStart, t0 - 60), maxOf(weekStart + 6, t0)) }
        .collectAsState(initial = emptyList())
    val byDay = totals.associate { it.day to it.n.kcal }
    val dayTotal = entries.map { it.n }.total()
    val streak = streakOf(byDay, goals.kcal, profile.maintenanceKcal)
    val mealsDone = MEALS.indices.count { m -> entries.any { it.meal == m } }

    // Weekly smart-burn check-in (only on today's page, once a week, when there's enough data).
    val smart by Graph.prefs.smartBurn.collectAsState()
    val lastCheckin by Graph.prefs.lastCheckin.collectAsState()
    val checkInDue = smart && profile.maintenanceKcal > 0 && day == t0 && t0 - lastCheckin >= SmartBurn.CHECKIN_DAYS
    val snap = if (checkInDue) rememberSmartBurn(weights.size, weights.firstOrNull(), totals.size) else null

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
    ) { p ->
        LazyColumn(
            Modifier.padding(p).fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // The header scrolls away with the page, like the design's top bar.
            item {
                Box {
                    DayTopBar(
                        day, onDayChange, "page", embedded = true,
                        summary = when {
                            mealsDone == 0 -> "Nothing coloured in yet. What did you eat?"
                            mealsDone == MEALS.size -> "All 4 meals coloured in. A full page!"
                            else -> "$mealsDone of ${MEALS.size} meals coloured in. Keep going!"
                        },
                        streak = streak,
                        action = Doodle.Heart to onPlan,
                    )
        
                }
            }
            item { StickerRow(day, weekStart, byDay, goals.kcal, profile.maintenanceKcal, onDayChange) }
            if (snap != null && snap.estimate.status != Expenditure.Status.NEEDS_DATA) {
                item(key = "checkin") { CheckInCard(snap, onDone = {}) }
            }
            item { SummaryCard(dayTotal, goals, profile, kg, onPlan) }
            item {
                PlayButton(
                    "Tell me what you ate",
                    doodle = Doodle.Pencil,
                    onClick = {
                        val hour = java.time.LocalTime.now().hour
                        onDescribe(if (day == today()) MealParser.mealForHour(hour) else 0)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item { Text("Meals on this page", style = MaterialTheme.typography.headlineSmall) }
            MEALS.forEachIndexed { i, name ->
                item(key = "meal$i") {
                    MealCard(
                        index = i,
                        name = name,
                        entries = entries.filter { it.meal == i },
                        onAdd = { onAdd(i) },
                        onEdit = { editing = it },
                        onCopyPrev = {
                            scope.launch {
                                val prev = db.log().forMeal(day - 1, i)
                                if (prev.isEmpty()) {
                                    Toast.makeText(ctx, "Nothing in $name on the previous day", Toast.LENGTH_SHORT).show()
                                } else {
                                    val now = System.currentTimeMillis()
                                    db.log().insertAll(prev.mapIndexed { k, e -> e.copy(id = 0, day = day, createdAt = now + k) })
                                    Toast.makeText(ctx, "Copied ${prev.size} item(s)", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    editing?.let { e ->
        val g = e.grams
        if (g != null && g > 0 && e.foodId != null) {
            val per100 = e.n * (100.0 / g)
            var serving by remember(e.id) { mutableStateOf<Food?>(null) }
            LaunchedEffect(e.id) { serving = db.foods().get(e.foodId) }
            PortionDialog(
                title = e.name,
                per100 = per100,
                initialGrams = g,
                servingG = serving?.servingG,
                servingLabel = serving?.servingLabel,
                initialMeal = e.meal,
                confirmText = "Save",
                onConfirm = { grams, meal ->
                    scope.launch { db.log().update(e.copy(grams = grams, meal = meal, n = per100.forGrams(grams))) }
                    editing = null
                },
                onDismiss = { editing = null },
                onDelete = { scope.launch { db.log().delete(e) }; editing = null },
            )
        } else {
            QuickEntryDialog(
                entry = e,
                onSave = { scope.launch { db.log().update(it) }; editing = null },
                onDelete = { scope.launch { db.log().delete(e) }; editing = null },
                onDismiss = { editing = null },
            )
        }
    }
}

/** How a logged day went: 0 nothing logged, 1 under target, 2 over target but under your burn, 3 over your burn. */
private fun dayStatus(kcal: Double?, target: Double, maint: Double): Int = when {
    kcal == null || kcal <= 0 -> 0
    kcal <= target -> 1
    maint > 0 && kcal < maint -> 2
    else -> 3
}

/** Days in a row under your burn (or under target, before a plan is set), counting today once it qualifies. */
private fun streakOf(byDay: Map<Long, Double>, target: Double, maint: Double): Int {
    fun ok(d: Long) = dayStatus(byDay[d], target, maint).let { it == 1 || it == 2 }
    var d = today().let { if (ok(it)) it else it - 1 }
    var n = 0
    while (ok(d)) { n++; d-- }
    return n
}

/** The week as a row of star stickers: green under target, yellow under your burn, red over it. */
@Composable
private fun StickerRow(day: Long, weekStart: Long, byDay: Map<Long, Double>, target: Double, maint: Double, onPick: (Long) -> Unit) {
    val fc = LocalFun.current
    val t0 = today()
    PlayCard(tilt = -1f, seed = 0) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sticker row", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                Sticker(shortDate(day), CrayonYellow, solid = true, tilt = 2f)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (k in 0 until 7) {
                    val d = weekStart + k
                    val st = dayStatus(byDay[d], target, maint)
                    val color = when (st) { 1 -> CrayonGreen; 2 -> CrayonYellow; 3 -> fc.red; else -> null }
                    val isToday = d == t0
                    Column(
                        Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable { onPick(d) }.padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DayDot(color, isToday, future = d > t0, selected = d == day)
                        Text(
                            java.time.DayOfWeek.of(k + 1).getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.UK),
                            style = MonoSm,
                            color = if (d > t0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            Text(
                if (maint > 0) "Green: under target · Yellow: under your burn · Red: over it"
                else "Green: under target · Red: over it",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun DayDot(color: Color?, today: Boolean, future: Boolean, selected: Boolean) {
    val ink = LocalFun.current.ink
    val size = 38.dp
    Box(
        Modifier.size(size)
            .drawBehind {
                val r = this.size.minDimension / 2 - 1.dp.toPx()
                when {
                    color != null -> drawCircle(color, r)
                    else -> drawCircle(if (ink == InkOnCrayon) Color(0xFFFFFDF7) else Color(0xFF281716), r)
                }
                val w = 2.dp.toPx()
                if (today && color == null) {
                    drawCircle(ink, r, style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
                } else {
                    drawCircle(if (future) ink.copy(alpha = 0.4f) else ink, r, style = Stroke(w))
                }
                if (selected) drawCircle(ink, r + 4.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            color != null -> OnCrayon { DoodleIcon(Doodle.Star, size = 20.dp, fillColor = Color(0xFFFFFDF7)) }
            today -> DoodleIcon(Doodle.Pencil, size = 20.dp, colored = false)
        }
    }
}

@Composable
private fun SummaryCard(t: Nutrients, g: Goals, p: Profile, kg: Double?, onPlan: () -> Unit) {
    val fc = LocalFun.current
    val rem = g.kcal - t.kcal
    val maint = p.maintenanceKcal
    PlayCard(tape = true, tilt = 0.8f, seed = 1) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CalorieRing(t.kcal, g.kcal)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    FitText(
                        (if (rem >= 0) rem else -rem).f0(),
                        MaterialTheme.typography.displayLarge,
                        color = if (rem < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        if (rem >= 0) "kcal left of ${g.kcal.f0()}" else "kcal over your ${g.kcal.f0()}",
                        style = MonoSm, maxLines = 2,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (maint > 0 && t.kcal == 0.0) {
                Text("Log what you eat and this shows whether you're in deficit.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (maint > 0) {
                val deficit = maint - t.kcal
                val inDeficit = deficit > 0
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                        .background(if (inDeficit) CrayonGreen else Color(0xFFFF9B8F))
                        .border(2.dp, fc.ink, MaterialTheme.shapes.small)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OnCrayon {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (inDeficit) "In deficit" else "Not in deficit",
                                    style = MaterialTheme.typography.headlineSmall, maxLines = 1,
                                )
                                Text(
                                    if (inDeficit) "${deficit.f0()} kcal under your ${maint.f0()} burn"
                                    else "${(-deficit).f0()} kcal above your ${maint.f0()} burn",
                                    style = MonoSm, maxLines = 2,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Sticker(if (inDeficit) "NICE!" else "OOPS", Color(0xFFFFFDF7), solid = true, tilt = if (inDeficit) -6f else 4f)
                        }
                    }
                }
                if (rem < 0 && kg != null) {
                    val walk = Plan.CARDIO[0]
                    Text(
                        "To even it out: about ${Plan.minutesFor(walk, -rem, kg).f0()} min of ${walk.name.lowercase()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onPlan)
                        .background(wash(fc.yellow)).border(2.dp, fc.ink, MaterialTheme.shapes.small)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DoodleIcon(Doodle.Heart, size = 24.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Set your weight goal to see if you're in deficit", style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
            MacroBar("Protein", t.protein, g.protein, "g", fc.protein)
            MacroBar("Carbs", t.carbs, g.carbs, "g", fc.carbs)
            MacroBar("Fat", t.fat, g.fat, "g", fc.fat)
        }
    }
}

/**
 * A meal as a scrap on the page: black-and-white line art until something is logged,
 * then coloured in with its crayon and stamped "COLORED!".
 */
@Composable
private fun MealCard(
    index: Int,
    name: String,
    entries: List<LogEntry>,
    onAdd: () -> Unit,
    onEdit: (LogEntry) -> Unit,
    onCopyPrev: () -> Unit,
) {
    val fc = LocalFun.current
    val done = entries.isNotEmpty()
    val color = fc.meals[index]
    val sum = entries.map { it.n }.total()
    var menu by remember { mutableStateOf(false) }
    PlayCard(
        fill = if (done) color else null,
        tilt = if (index % 2 == 0) -0.8f else 0.8f,
        seed = index + 1,
        onClick = if (done) null else onAdd,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The picture, in a little framed square like the mockup's illustrations.
                val ink = LocalFun.current.ink
                Box(
                    Modifier.size(60.dp).clip(MaterialTheme.shapes.extraSmall)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(2.dp, ink, MaterialTheme.shapes.extraSmall),
                    contentAlignment = Alignment.Center,
                ) { DoodleIcon(MEAL_DOODLES[index], size = 40.dp, colored = done) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FitText(name, MaterialTheme.typography.headlineSmall, Modifier.weight(1f, fill = false))
                        if (done) { Spacer(Modifier.width(8.dp)); Sticker("COLORED!", Color(0xFFFFFDF7), solid = true, tilt = 2f) }
                    }
                    Text(
                        if (done) "${sum.kcal.f0()} kcal · P ${sum.protein.f0()} C ${sum.carbs.f0()} F ${sum.fat.f0()}"
                        else "Uncolored · tap to add",
                        style = MonoSm,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Add to $name") }, onClick = { menu = false; onAdd() })
                        DropdownMenuItem(text = { Text("Copy $name from previous day") }, onClick = { menu = false; onCopyPrev() })
                    }
                }
            }
            entries.forEach { e ->
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraSmall).clickable { onEdit(e) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(e.grams?.let { "${it.clean()} g" }, "P ${e.n.protein.f1()} C ${e.n.carbs.f1()} F ${e.n.fat.f1()}").joinToString(" · "),
                            style = MonoSm,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Sticker("${e.n.kcal.f0()} kcal", Color(0xFFFFFDF7), mono = true, solid = true)
                }
            }
            if (done) {
                PlayButton("Add more to $name", onClick = onAdd, color = Color(0xFFFFFDF7), doodle = Doodle.Pencil,
                    modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
