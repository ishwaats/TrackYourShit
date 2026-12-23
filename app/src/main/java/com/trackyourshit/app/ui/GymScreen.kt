package com.trackyourshit.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch

fun plural(n: Int, word: String) = "$n $word" + if (n == 1) "" else "s"

fun setLabel(s: WorkoutSet) = "${s.weightKg.clean()} kg × ${s.reps}"

/** Colour per muscle group so exercise cards are easy to tell apart. */
@Composable
fun muscleColor(m: String): Color {
    val fc = LocalFun.current
    return when (m) {
        "Chest" -> fc.red
        "Back" -> fc.blue
        "Legs" -> fc.green
        "Shoulders" -> fc.orange
        "Arms" -> fc.purple
        "Core" -> fc.yellow
        else -> fc.pink
    }
}

@Composable
fun GymScreen(day: Long, onDayChange: (Long) -> Unit, onOpenExercise: (Long) -> Unit) {
    val gym = Graph.db.gym()
    val scope = rememberCoroutineScope()
    val sets by remember(day) { gym.setsForDay(day) }.collectAsState(initial = emptyList())
    val prev by remember(day) { gym.previousSessions(day) }.collectAsState(initial = emptyList())
    val bests by remember(day) { gym.bestsBefore(day) }.collectAsState(initial = emptyList())
    val exercises by remember { gym.allExercisesIncludingArchived() }.collectAsState(initial = emptyList())
    val weekDays by remember(day) { gym.workoutDays(day - 6, day) }.collectAsState(initial = 0)
    val cardio by remember(day) { gym.cardioForDay(day) }.collectAsState(initial = emptyList())
    val weekCardio by remember(day) { gym.cardioBetween(day - 6, day) }.collectAsState(initial = emptyList())
    val weekSets by remember(day) { gym.setsBetween(day - 6, day) }.collectAsState(initial = emptyList())
    val workoutGoal by Graph.prefs.workoutGoal.collectAsState()
    val cardioGoal by Graph.prefs.cardioGoal.collectAsState()
    val latestKg by remember { Graph.db.weights().all() }.collectAsState(initial = emptyList())

    // Exercises picked for today that have no sets yet.
    var pending by rememberSaveable(day) { mutableStateOf(longArrayOf()) }
    var picking by remember { mutableStateOf(false) }
    var repeating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WorkoutSet?>(null) }
    var cardioEdit by remember { mutableStateOf<CardioSession?>(null) }
    var addingCardio by remember { mutableStateOf(false) }
    var editingGoals by remember { mutableStateOf(false) }

    val exMap = exercises.associateBy { it.id }
    val order = (sets.map { it.exerciseId } + pending.toList()).distinct().filter { it in exMap }
    val prevBy = prev.groupBy { it.exerciseId }
    val bestBy = bests.associate { it.exerciseId to it.best }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        topBar = { DayTopBar(day, onDayChange, "workout", summary = "Weight × reps, one set at a time. Cardio too.") },
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PlayButton("+ Cardio", onClick = { addingCardio = true }, color = LocalFun.current.orange)
                PlayButton("+ Exercise", onClick = { picking = true }, color = MaterialTheme.colorScheme.secondary)
            }
        },
    ) { p ->
        LazyColumn(
            Modifier.padding(p).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                PlayCard(tape = true, tilt = -0.8f, seed = 0, fill = if (sets.isEmpty() && cardio.isEmpty()) null else CrayonGreen) {
                    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (sets.isEmpty() && cardio.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Cardio day", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                                Sticker("COLORED!", Color(0xFFFFFDF7), solid = true, tilt = 3f)
                            }
                        } else if (sets.isEmpty()) {
                            Text("Blank page so far", style = MaterialTheme.typography.headlineSmall)
                            Text("Add an exercise, or repeat a past workout and the weights from last time get filled in.",
                                style = MaterialTheme.typography.bodySmall)
                        } else {
                            val vol = sets.sumOf { it.volume() }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${plural(order.size, "exercise")} · ${plural(sets.size, "set")}",
                                    style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                                Sticker("COLORED!", Color(0xFFFFFDF7), solid = true, tilt = 3f)
                            }
                            Text("${vol.f0()} kg lifted in total", style = MonoMd)
                        }
                        if (cardio.isNotEmpty()) {
                            Text("${cardio.sumOf { it.minutes }.f0()} min cardio · ${cardio.sumOf { it.kcal }.f0()} kcal burned", style = MonoMd)
                        }
                        Spacer(Modifier.height(4.dp))
                        PlayButton("Repeat a past workout", onClick = { repeating = true },
                            color = MaterialTheme.colorScheme.surfaceContainerLowest, contentColor = MaterialTheme.colorScheme.onSurface,
                            doodle = Doodle.Book)
                    }
                }
            }
            item {
                WeekCard(
                    trainingDays = weekDays, workoutGoal = workoutGoal,
                    cardioMin = weekCardio.sumOf { it.minutes }, cardioGoal = cardioGoal,
                    cardioKcal = weekCardio.sumOf { it.kcal },
                    setsByMuscle = weekSets.groupBy { exMap[it.exerciseId]?.muscle?.ifBlank { "Other" } ?: "Other" }
                        .mapValues { it.value.size },
                    onEditGoals = { editingGoals = true },
                )
            }
            items(cardio, key = { "c${it.id}" }) { c -> CardioCard(c, onClick = { cardioEdit = c }) }
            items(order, key = { it }) { exId ->
                val ex = exMap.getValue(exId)
                ExerciseCard(
                    ex = ex,
                    today = sets.filter { it.exerciseId == exId },
                    last = prevBy[exId].orEmpty(),
                    bestBefore = bestBy[exId],
                    onOpen = { onOpenExercise(exId) },
                    onAddSet = { w, r -> scope.launch { gym.insertSet(WorkoutSet(day = day, exerciseId = exId, weightKg = w, reps = r)) } },
                    onEditSet = { editing = it },
                    onRemove = { pending = pending.filter { it != exId }.toLongArray() },
                )
            }
        }
    }

    if (picking) {
        ExercisePicker(
            onPick = { ex -> pending = (pending.toList() + ex.id).distinct().toLongArray(); picking = false },
            onDismiss = { picking = false },
        )
    }
    if (repeating) {
        RepeatWorkoutDialog(
            day = day,
            exMap = exMap,
            onPick = { ids -> pending = (pending.toList() + ids).distinct().toLongArray(); repeating = false },
            onDismiss = { repeating = false },
        )
    }
    val kg = latestKg.firstOrNull()?.kg ?: 70.0
    if (addingCardio) {
        CardioDialog(
            initial = null, day = day, kg = kg,
            onSave = { c -> scope.launch { gym.insertCardio(c) }; addingCardio = false },
            onDelete = null,
            onDismiss = { addingCardio = false },
        )
    }
    cardioEdit?.let { c ->
        CardioDialog(
            initial = c, day = day, kg = kg,
            onSave = { scope.launch { gym.updateCardio(it) }; cardioEdit = null },
            onDelete = { scope.launch { gym.deleteCardio(c) }; cardioEdit = null },
            onDismiss = { cardioEdit = null },
        )
    }
    if (editingGoals) {
        GoalsDialog(workoutGoal, cardioGoal, onDismiss = { editingGoals = false }) { w, c ->
            Graph.prefs.setWorkoutGoal(w); Graph.prefs.setCardioGoal(c); editingGoals = false
        }
    }
    editing?.let { s ->
        SetEditDialog(
            set = s,
            onSave = { scope.launch { gym.updateSet(it) }; editing = null },
            onDelete = { scope.launch { gym.deleteSet(s) }; editing = null },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun ExerciseCard(
    ex: Exercise,
    today: List<WorkoutSet>,
    last: List<WorkoutSet>,
    bestBefore: Double?,
    onOpen: () -> Unit,
    onAddSet: (Double, Int) -> Unit,
    onEditSet: (WorkoutSet) -> Unit,
    onRemove: () -> Unit,
) {
    val color = muscleColor(ex.muscle)
    val ink = LocalFun.current.ink
    PlayCard(seed = (ex.id % 3).toInt()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(MaterialTheme.shapes.extraSmall).background(color)
                        .border(2.dp, ink, MaterialTheme.shapes.extraSmall),
                    contentAlignment = Alignment.Center,
                ) { OnCrayon { DoodleIcon(Doodle.Dumbbell, size = 34.dp, colored = today.isNotEmpty()) } }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).clip(MaterialTheme.shapes.extraSmall).clickable(onClick = onOpen)) {
                    FitText(ex.name, MaterialTheme.typography.headlineSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (ex.muscle.isNotBlank()) Sticker(ex.muscle, color, solid = true)
                        Text("history ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (today.isEmpty()) IconButton(onClick = onRemove) { Icon(Icons.Filled.Close, "Remove") }
            }
            if (last.isNotEmpty()) {
                Text(
                    "Last time (${shortDate(last.first().day)}): " + last.joinToString("  ·  ") { "${it.weightKg.clean()}×${it.reps}" },
                    style = MonoSm,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            today.forEachIndexed { i, s ->
                val pr = bestBefore != null && s.est1RM() > bestBefore + 1e-9
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onEditSet(s) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(color).border(2.dp, ink, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("${i + 1}", style = MonoSm, color = InkOnCrayon) }
                    Spacer(Modifier.width(10.dp))
                    Text(setLabel(s), style = MonoMd, modifier = Modifier.weight(1f))
                    if (pr) Row(Modifier.padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        DoodleIcon(Doodle.Trophy, size = 22.dp)
                        Sticker("PR!", CrayonYellow, solid = true, tilt = -4f)
                    }
                    Text("1RM≈${s.est1RM().f0()}", style = MonoSm,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                s.note?.takeIf { it.isNotBlank() }?.let {
                    Text("Note: $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 40.dp))
                }
            }
            if (today.isNotEmpty() && last.isNotEmpty()) {
                val vol = today.sumOf { it.volume() }
                val lastVol = last.sumOf { it.volume() }
                if (lastVol > 0) ProgressLine(
                    "Volume vs last time", vol / lastVol,
                    "${vol.f0()} / ${lastVol.f0()} kg", color,
                )
            }
            if (today.isNotEmpty() && bestBefore != null && bestBefore > 0) {
                val best = today.maxOf { it.est1RM() }
                ProgressLine("Best set vs your record", best / bestBefore, "1RM ${best.f0()} / ${bestBefore.f0()} kg", color)
            }
            // Pre-fill from today's last set, else the first set from last time.
            val seed = today.lastOrNull() ?: last.firstOrNull()
            // Keyed on the seed set itself so switching days can't leave a stale value behind.
            var w by remember(ex.id, seed?.id) { mutableStateOf(seed?.weightKg?.clean() ?: "") }
            var r by remember(ex.id, seed?.id) { mutableStateOf(seed?.reps?.toString() ?: "") }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Weight", w, { w = it }, Modifier.weight(1.2f), suffix = "kg")
                NumField("Reps", r, { r = it.filter(Char::isDigit) }, Modifier.weight(1f))
                val wv = w.num()
                val rv = r.toIntOrNull()
                PlayButton("+ Set", onClick = { onAddSet(wv!!, rv!!) }, enabled = wv != null && wv >= 0 && rv != null && rv > 0)
            }
        }
    }
}

@Composable
private fun SetEditDialog(set: WorkoutSet, onSave: (WorkoutSet) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var w by remember { mutableStateOf(set.weightKg.clean()) }
    var r by remember { mutableStateOf(set.reps.toString()) }
    var note by remember { mutableStateOf(set.note ?: "") }
    val wv = w.num()
    val rv = r.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit set") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Weight", w, { w = it }, Modifier.weight(1f), suffix = "kg")
                    NumField("Reps", r, { r = it.filter(Char::isDigit) }, Modifier.weight(1f))
                }
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") },
                    placeholder = { Text("felt easy, belt, paused…") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Bodyweight moves: enter the added weight (0 = just you).", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = wv != null && rv != null && rv > 0, onClick = {
                onSave(set.copy(weightKg = wv!!, reps = rv!!, note = note.trim().ifBlank { null }))
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

/** Search the exercise list, or create a new exercise. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePicker(onPick: (Exercise) -> Unit, onDismiss: () -> Unit) {
    val gym = Graph.db.gym()
    val scope = rememberCoroutineScope()
    val all by remember { gym.exercises() }.collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("Other") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val q = query.trim()
    val shown = all.filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.muscle.contains(q, ignoreCase = true) }
    val exact = all.any { it.name.equals(q, ignoreCase = true) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        PaperBackground(Modifier.fillMaxSize()) {
            Column(Modifier.systemBarsPadding().imePadding()) {
                TopAppBar(
                    title = { Text("Pick an exercise") },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close") } },
                    windowInsets = WindowInsets(0, 0, 0, 0),
                )
                OutlinedTextField(
                    query, { query = it },
                    placeholder = { Text("Search or type a new one") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, "Clear") } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).focusRequester(focus),
                )
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    shown.groupBy { it.muscle.ifBlank { "Other" } }.toSortedMap().forEach { (m, list) ->
                        item(key = "h-$m") {
                            Text(m, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                        }
                        items(list, key = { it.id }) { ex ->
                            Row(
                                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onPick(ex) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(muscleColor(m)))
                                Spacer(Modifier.width(10.dp))
                                Text(ex.name, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    if (q.isNotEmpty() && !exact) {
                        item {
                            PlayCard(tint = muscleColor(muscle)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("New exercise: \"$q\"", style = MaterialTheme.typography.titleMedium)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        DefaultExercises.muscles.forEach { m ->
                                            PlayChip(selected = muscle == m, onClick = { muscle = m }, label = { Text(m) })
                                        }
                                    }
                                    PlayButton("Create & add", onClick = {
                                        scope.launch {
                                            val ex = Exercise(name = q, muscle = muscle)
                                            onPick(ex.copy(id = gym.insertExercise(ex)))
                                        }
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RepeatWorkoutDialog(day: Long, exMap: Map<Long, Exercise>, onPick: (List<Long>) -> Unit, onDismiss: () -> Unit) {
    var past by remember { mutableStateOf<List<Pair<Long, List<Long>>>?>(null) }
    LaunchedEffect(day) {
        past = Graph.db.gym().pastDayExercises(day)
            .groupBy { it.day }.map { (d, l) -> d to l.map { it.exerciseId }.distinct() }
            .sortedByDescending { it.first }.take(20)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Repeat a workout") },
        text = {
            val list = past
            when {
                list == null -> CircularProgressIndicator()
                list.isEmpty() -> Text("No past workouts yet. Log one first!")
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list) { (d, ids) ->
                        PlayCard(onClick = { onPick(ids) }) {
                            Column(Modifier.padding(12.dp)) {
                                Text(dayLabel(d), style = MaterialTheme.typography.titleSmall)
                                Text(ids.mapNotNull { exMap[it]?.name }.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Dots plus a line through them, oldest on the left. */
@Composable
fun TrendChart(points: List<Pair<Long, Double>>, color: Color, unit: String, modifier: Modifier = Modifier) {
    if (points.size < 2) return
    val ink = LocalFun.current.ink
    val minY = points.minOf { it.second }.let { it - maxOf(1.0, it * 0.03) }
    val maxY = points.maxOf { it.second }.let { it + maxOf(1.0, it * 0.03) }
    val minX = points.first().first
    val spanX = (points.last().first - minX).coerceAtLeast(1)
    Row(modifier.fillMaxWidth()) {
        Column(Modifier.height(150.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text("${maxY.f0()}$unit", style = MaterialTheme.typography.labelSmall)
            Text("${minY.f0()}$unit", style = MaterialTheme.typography.labelSmall)
        }
        Canvas(Modifier.weight(1f).height(150.dp).padding(start = 8.dp, end = 6.dp)) {
            fun x(d: Long) = (d - minX).toFloat() / spanX * size.width
            fun y(v: Double) = ((maxY - v) / (maxY - minY)).toFloat() * size.height
            val path = Path()
            points.forEachIndexed { i, (d, v) -> if (i == 0) path.moveTo(x(d), y(v)) else path.lineTo(x(d), y(v)) }
            drawPath(path, color, style = Stroke(width = 4.dp.toPx()))
            points.forEach { (d, v) ->
                drawCircle(color, 6.dp.toPx(), Offset(x(d), y(v)))
                drawCircle(ink, 6.dp.toPx(), Offset(x(d), y(v)), style = Stroke(2.dp.toPx()))
            }
        }
    }
}

/**
 * A labelled progress bar. Past 100% the bar stays full and the label shows how far over
 * ("112%"), because beating last time is the point.
 */
@Composable
fun ProgressLine(label: String, fraction: Double, detail: String, color: Color) {
    val pct = (fraction * 100).toInt()
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, style = MonoSm, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            if (pct >= 100) Sticker("$pct%", CrayonGreen, solid = true) else Text("$pct%", style = MonoSm)
        }
        PlayBar(fraction.toFloat(), if (pct >= 100) CrayonGreen else color, height = 12.dp)
    }
}

/** This week at a glance: training days and cardio minutes against goals, and hard sets per muscle group. */
@Composable
private fun WeekCard(
    trainingDays: Int,
    workoutGoal: Int,
    cardioMin: Double,
    cardioGoal: Int,
    cardioKcal: Double,
    setsByMuscle: Map<String, Int>,
    onEditGoals: () -> Unit,
) {
    val fc = LocalFun.current
    PlayCard(seed = 2) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardTitle("Last 7 days", Doodle.Chart) {
                TextButton(onClick = onEditGoals) { Text("Goals") }
            }
            ProgressLine("Training days", trainingDays.toDouble() / workoutGoal.coerceAtLeast(1),
                "$trainingDays / $workoutGoal", fc.blue)
            ProgressLine("Cardio minutes", cardioMin / cardioGoal.coerceAtLeast(1),
                "${cardioMin.f0()} / $cardioGoal min", fc.orange)
            if (cardioKcal > 0) {
                Text("Cardio burned about ${cardioKcal.f0()} kcal this week (≈ ${(cardioKcal / Plan.KCAL_PER_KG * 1000).f0()} g of fat).",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (setsByMuscle.isNotEmpty()) {
                HorizontalDivider(color = fc.ink.copy(alpha = 0.3f))
                Text("Sets per muscle (10+ a week builds muscle)", style = MaterialTheme.typography.titleSmall)
                DefaultExercises.muscles.filter { it in setsByMuscle }.forEach { m ->
                    val n = setsByMuscle.getValue(m)
                    ProgressLine(m, n / 10.0, plural(n, "set"), muscleColor(m))
                }
            }
        }
    }
}

@Composable
private fun CardioCard(c: CardioSession, onClick: () -> Unit) {
    val fc = LocalFun.current
    PlayCard(tint = fc.orange, onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(MaterialTheme.shapes.extraSmall).background(fc.orange)
                    .border(2.dp, fc.ink, MaterialTheme.shapes.extraSmall),
                contentAlignment = Alignment.Center,
            ) { OnCrayon { DoodleIcon(Doodle.Sun, size = 34.dp, colored = true) } }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                FitText(c.activity, MaterialTheme.typography.headlineSmall)
                Text(
                    "${c.minutes.clean()} min" + (c.distanceKm?.let { " · ${it.clean()} km" } ?: ""),
                    style = MonoMd,
                )
                c.note?.takeIf { it.isNotBlank() }?.let { Text("Note: $it", style = MaterialTheme.typography.bodySmall) }
            }
            Sticker("${c.kcal.f0()} kcal", fc.orange, solid = true, tilt = -3f)
        }
    }
}

/** Add or edit a cardio session. Calories are worked out from the activity and your weight unless typed in. */
@Composable
private fun CardioDialog(
    initial: CardioSession?,
    day: Long,
    kg: Double,
    onSave: (CardioSession) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var activity by remember { mutableStateOf(initial?.activity ?: CardioActivities.all.first().name) }
    var minutes by remember { mutableStateOf(initial?.minutes?.clean() ?: "") }
    var km by remember { mutableStateOf(initial?.distanceKm?.clean() ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    val known = CardioActivities.byName(activity)
    // Typed-in calories (from a watch or machine) win; start with the stored value when editing an "own" entry.
    var ownKcal by remember { mutableStateOf(if (initial != null && known == null) initial.kcal.f0() else "") }
    // New session: pre-fill minutes from the last time this activity was done.
    LaunchedEffect(activity) {
        if (initial == null && minutes.isBlank()) {
            Graph.db.gym().lastCardio(activity)?.let { minutes = it.minutes.clean(); it.distanceKm?.let { d -> km = d.clean() } }
        }
    }
    val m = minutes.num()?.takeIf { it > 0 }
    val auto = if (known != null && m != null) CardioActivities.kcal(known.met, m, kg) else null
    val kcal = ownKcal.num()?.takeIf { it >= 0 } ?: auto

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Log cardio" else "Edit cardio") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Known activity first so the picked chip is in view when editing.
                    (listOfNotNull(known) + CardioActivities.all.filter { it != known }).forEach { a ->
                        PlayChip(selected = activity == a.name, onClick = { activity = a.name; if (initial == null) minutes = "" }, label = { Text(a.name) })
                    }
                }
                Text(known?.detail ?: "Your own activity", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Time", minutes, { minutes = it }, Modifier.weight(1f), suffix = "min")
                    NumField("Distance", km, { km = it }, Modifier.weight(1f), suffix = "km")
                }
                NumField(
                    if (known == null) "Calories burned" else "Watch kcal (optional)",
                    ownKcal, { ownKcal = it }, Modifier.fillMaxWidth(), suffix = "kcal",
                )
                Text(
                    when {
                        ownKcal.isNotBlank() && known != null -> "Using your number. Watches often count resting calories too, so they read high."
                        auto != null -> "≈ ${auto.f0()} kcal on top of resting, at ${kg.f1()} kg."
                        known == null -> "Not one of the listed activities, so type the calories in."
                        else -> "Enter the time and it works out the calories from your weight."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(activity, { activity = it }, label = { Text("Activity (or type your own)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = m != null && kcal != null && activity.isNotBlank(), onClick = {
                val c = (initial ?: CardioSession(day = day, activity = "", minutes = 0.0, kcal = 0.0)).copy(
                    activity = activity.trim(), minutes = m!!, distanceKm = km.num()?.takeIf { it > 0 },
                    kcal = kcal!!, note = note.trim().ifBlank { null },
                )
                onSave(c)
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                onDelete?.let { TextButton(onClick = it) { Text("Delete", color = MaterialTheme.colorScheme.error) } }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun GoalsDialog(workouts: Int, cardioMin: Int, onDismiss: () -> Unit, onSave: (Int, Int) -> Unit) {
    var w by remember { mutableStateOf(workouts.toString()) }
    var c by remember { mutableStateOf(cardioMin.toString()) }
    val wv = w.toIntOrNull()?.takeIf { it in 1..7 }
    val cv = c.toIntOrNull()?.takeIf { it in 0..2000 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Weekly goals") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Training days a week", w, { w = it.filter(Char::isDigit) }, Modifier.fillMaxWidth())
                NumField("Cardio minutes a week", c, { c = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), suffix = "min")
                Text("The WHO suggests at least 150 minutes of moderate cardio a week.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(enabled = wv != null && cv != null, onClick = { onSave(wv!!, cv!!) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
