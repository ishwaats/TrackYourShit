package com.trackyourshit.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

private val ACTIVITY = listOf(
    1.2 to "Mostly sitting",
    1.375 to "On my feet a bit",
    1.55 to "On my feet a lot",
    1.725 to "Physical job",
)

private val PACES = listOf(0.25 to "0.25 kg", 0.5 to "0.5 kg", 0.75 to "0.75 kg", 1.0 to "1 kg")

@Composable
fun PlanScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = Graph.prefs
    val profile by prefs.profile.collectAsState()
    val goals by prefs.goals.collectAsState()
    val weights by remember { Graph.db.weights().all() }.collectAsState(initial = null)
    val latest = weights?.firstOrNull()

    var current by remember(latest) { mutableStateOf(latest?.kg?.clean() ?: "") }
    var goal by remember(profile) { mutableStateOf(profile.goalWeightKg?.clean() ?: "") }
    var male by remember(profile) { mutableStateOf(profile.male) }
    var age by remember(profile) { mutableStateOf(profile.age.toString()) }
    var height by remember(profile) { mutableStateOf(profile.heightCm.clean()) }
    var activity by remember(profile) { mutableDoubleStateOf(ACTIVITY.minBy { kotlin.math.abs(it.first - profile.activity) }.first) }
    var pace by remember(profile) { mutableDoubleStateOf(profile.paceKg) }

    val kg = current.num()?.takeIf { it in 30.0..300.0 }
    val goalKg = goal.num()?.takeIf { it in 30.0..300.0 }
    val a = age.num()?.toInt()?.takeIf { it in 12..100 }
    val h = height.num()?.takeIf { it in 100.0..250.0 }
    val draft = if (a != null && h != null) Profile(male, a, h, activity, goalKg, pace) else null
    val smart by prefs.smartBurn.collectAsState()
    var snap by remember { mutableStateOf<SmartBurn.Snapshot?>(null) }
    LaunchedEffect(draft, weights) { snap = draft?.let { SmartBurn.load(today(), it) } }
    // Once there's enough data, the learned burn replaces the formula.
    val learned = snap?.estimate?.takeIf { smart && it.status != Expenditure.Status.NEEDS_DATA }?.kcal
    val plan = if (draft != null && kg != null) Plan.compute(draft, kg, learned) else null
    val gaining = goalKg != null && kg != null && goalKg > kg

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { PaperHeader("My plan", Doodle.Heart, onBack = onBack) },
    ) { p ->
        Column(
            Modifier.padding(p).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PlayCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardTitle("Where you are, where you're going")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Weight now", current, { current = it }, Modifier.weight(1f), suffix = "kg")
                        NumField("Goal weight", goal, { goal = it }, Modifier.weight(1f), suffix = "kg")
                    }
                    if (latest != null) {
                        Text("Weight now comes from your last weigh-in (${shortDate(latest.day)}).",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Age", age, { age = it }, Modifier.weight(1f))
                        NumField("Height", height, { height = it }, Modifier.weight(1f), suffix = "cm")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayChip(selected = male, onClick = { male = true }, label = { Text("Male") })
                        PlayChip(selected = !male, onClick = { male = false }, label = { Text("Female") })
                    }
                    Text("A normal day, not counting workouts", style = MaterialTheme.typography.labelLarge)
                    ChipRow(ACTIVITY, activity) { activity = it }
                    Text(if (gaining) "Gain per week" else "Lose per week", style = MaterialTheme.typography.labelLarge)
                    ChipRow(if (gaining) PACES.filter { it.first <= Plan.MAX_GAIN_PACE } else PACES, pace) { pace = it }
                    Text(
                        if (gaining) when {
                            pace <= 0.25 -> "Lean gain: mostly muscle if you lift."
                            else -> "Faster gain: more of it will be fat. Lifting hard matters."
                        } else when (pace) {
                            0.25 -> "Gentle: easy to stick to, keeps the most muscle."
                            0.5 -> "Steady: the usual sweet spot."
                            0.75 -> "Brisk: noticeable hunger. Keep protein high."
                            else -> "Aggressive: hard to keep up for long. Only for a lot to lose."
                        },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (plan == null || kg == null || draft == null) {
                Text("Fill in weight, age and height to see your numbers.", style = MaterialTheme.typography.bodyMedium)
            } else {
                PlanResult(plan, kg, draft, learned != null)
                PlayButton(
                    "Set my plan",
                    onClick = {
                        scope.launch {
                            prefs.setLastCheckin(today())
                            prefs.saveProfile(draft.copy(maintenanceKcal = plan.maintenance))
                            prefs.saveGoals(goals.copy(kcal = plan.target, protein = plan.protein, carbs = plan.carbs, fat = plan.fat))
                            if (latest == null || latest.kg != kg) Graph.db.weights().upsert(WeightEntry(today(), kg))
                            Toast.makeText(ctx, "Plan set: ${plan.target.f0()} kcal a day", Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                SmartBurnCard(snap)
                if (!gaining) CardioCard(plan, kg, draft)
            }
            Text(
                "It starts from the Mifflin–St Jeor formula, which can be a few hundred calories off for any one person. " +
                    "With smart burn on, it then learns your real burn from your weigh-ins and diary, and the Diary " +
                    "offers a weekly check-in to update your target.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun Double.roundTo10() = Math.round(this / 10.0) * 10.0

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(options: List<Pair<Double, String>>, selected: Double, onSelect: (Double) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (v, l) -> PlayChip(selected = selected == v, onClick = { onSelect(v) }, label = { Text(l, maxLines = 1) }) }
    }
}

@Composable
private fun PlanResult(plan: Plan.Result, kg: Double, profile: Profile, learned: Boolean) {
    val fc = LocalFun.current
    PlayCard(tint = fc.green) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardTitle("Your daily target", Doodle.Trophy)
            Row(verticalAlignment = Alignment.Bottom) {
                FitText(plan.target.f0(), MaterialTheme.typography.displayMedium, Modifier.weight(1f, fill = false))
                Text(" kcal a day", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Fact(if (learned) "You burn (learned)" else "You burn", "${plan.maintenance.f0()}", "kcal/day", Modifier.weight(1f))
                if (plan.deficit < 0) Fact("Surplus", "${(-plan.deficit).f0()}", "kcal/day", Modifier.weight(1f))
                else Fact("Deficit", "${plan.deficit.f0()}", "kcal/day", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Fact("Protein", plan.protein.f0(), "g", Modifier.weight(1f), fc.protein)
                Fact("Carbs", plan.carbs.f0(), "g", Modifier.weight(1f), fc.carbs)
                Fact("Fat", plan.fat.f0(), "g", Modifier.weight(1f), fc.fat)
            }
            val weeks = plan.weeks
            val goalKg = profile.goalWeightKg
            when {
                goalKg == null -> Text("Add a goal weight to plan a deficit. For now this is your maintenance.", style = MaterialTheme.typography.bodyMedium)
                goalKg == kg -> Text("You're at your goal, so this is maintenance.", style = MaterialTheme.typography.bodyMedium)
                weeks != null -> {
                    val date = LocalDate.now().plusDays(ceil(weeks * 7).toLong())
                    Text(
                        "${kotlin.math.abs(kg - goalKg).f1()} kg to go. That's about ${ceil(weeks).toInt()} weeks, around " +
                            date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK)) + ".",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (plan.floored) {
                Text(
                    "Eating less than ${if (profile.male) 1500 else 1200} kcal isn't a good idea without a doctor, so the target stops there. " +
                        "That's a ${(plan.deficit * 7 / Plan.KCAL_PER_KG).f1()} kg/week pace. Cardio below closes the gap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text("Protein is set at 1.8 g per kg (of goal weight when losing) to keep and build muscle. Fat is 25% of calories and carbs fill the rest.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Fact(label: String, value: String, unit: String, modifier: Modifier, color: Color? = null) {
    val fc = LocalFun.current
    val shape = MaterialTheme.shapes.small
    Column(
        modifier.clip(shape).background(wash(color ?: fc.yellow).copy(alpha = 0.9f)).border(2.dp, fc.ink, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.Bottom) {
            FitText(value, MaterialTheme.typography.titleLarge, Modifier.weight(1f, fill = false))
            Text(" $unit", style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.padding(bottom = 3.dp))
        }
    }
}

@Composable
private fun CardioCard(plan: Plan.Result, kg: Double, profile: Profile) {
    val fc = LocalFun.current
    PlayCard(tint = fc.orange) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardTitle("Cardio that helps", Doodle.Sun)
            Text(
                "Calories for 30 minutes at your weight (${kg.f1()} kg), on top of what you'd burn sitting still. " +
                    "Treat cardio as a bonus. Don't eat the calories back.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Plan.CARDIO.forEach { c ->
                val per30 = 30 * (c.met - 1) * 3.5 * kg / 200
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(c.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    Sticker("${per30.f0()} kcal", fc.orange)
                }
            }
            // A concrete, sustainable week: 4 incline walks + 2 brisk walks.
            val incline = Plan.CARDIO[1]; val brisk = Plan.CARDIO[0]
            val weekly = 4 * 40 * (incline.met - 1) * 3.5 * kg / 200 + 2 * 45 * (brisk.met - 1) * 3.5 * kg / 200
            val goalKg = profile.goalWeightKg
            HorizontalDivider(color = fc.ink.copy(alpha = 0.3f))
            Text("A good week to start with", style = MaterialTheme.typography.titleSmall)
            Text(
                "4 × 40 min incline walk + 2 × 45 min brisk walk ≈ ${weekly.f0()} kcal a week " +
                    "(≈ ${(weekly / Plan.KCAL_PER_KG).f2()} kg of fat).",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (goalKg != null && goalKg < kg && plan.deficit > 0) {
                val withCardio = (kg - goalKg) * Plan.KCAL_PER_KG / (plan.deficit * 7 + weekly)
                Text(
                    "With it, you'd reach ${goalKg.clean()} kg in about ${ceil(withCardio).toInt()} weeks instead of ${ceil(plan.weeks ?: 0.0).toInt()}.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text("Incline walking is easy on the knees and you can keep it up. Walk without holding the rails.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

