package com.trackyourshit.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*

/** Loads the smart-burn snapshot; reloads when [keys] change (e.g. new weigh-ins or diary totals). */
@Composable
fun rememberSmartBurn(vararg keys: Any?): SmartBurn.Snapshot? {
    val profile by Graph.prefs.profile.collectAsState()
    var snap by remember { mutableStateOf<SmartBurn.Snapshot?>(null) }
    LaunchedEffect(profile, *keys) { snap = SmartBurn.load(today(), profile) }
    return snap
}

/**
 * The weekly check-in on the Diary: "your real burn looks like X, so here's next week's target".
 * Shows when smart burn is on, a plan is set, and a week has passed since the last check-in.
 */
@Composable
fun CheckInCard(snap: SmartBurn.Snapshot, onDone: () -> Unit) {
    val fc = LocalFun.current
    val profile by Graph.prefs.profile.collectAsState()
    val goals by Graph.prefs.goals.collectAsState()
    val e = snap.estimate
    val (burn, plan) = SmartBurn.proposal(snap, profile)
    val change = plan.target - goals.kcal
    PlayCard(tint = fc.purple, tape = true, tilt = -0.6f, seed = 2) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardTitle("Weekly check-in", Doodle.Star)
            Text(
                "From your last ${e.windowDays} days (${e.loggedDays} logged, ${e.weighIns} weigh-ins) you seem to burn about " +
                    "${e.kcal.f0()} kcal a day. The plan was using ${profile.maintenanceKcal.f0()}.",
                style = MaterialTheme.typography.bodyMedium,
            )
            e.weeklyChangeKg?.let {
                Text("Weight trend: ${if (it > 0) "+" else ""}${it.f2()} kg a week.", style = MonoSm)
            }
            if (kotlin.math.abs(change) < 1) {
                Text("Spot on. Your target stays at ${goals.kcal.f0()} kcal.", style = MaterialTheme.typography.titleMedium)
                PlayButton("Got it", onClick = { SmartBurn.apply(today(), burn, plan); onDone() }, modifier = Modifier.fillMaxWidth())
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("New target ", style = MaterialTheme.typography.titleMedium)
                    FitText("${plan.target.f0()} kcal", MaterialTheme.typography.headlineMedium, Modifier.weight(1f, fill = false))
                    Text("  (${if (change > 0) "+" else ""}${change.f0()})", style = MonoSm, modifier = Modifier.padding(bottom = 4.dp))
                }
                Text("P ${plan.protein.f0()} g · C ${plan.carbs.f0()} g · F ${plan.fat.f0()} g", style = MonoSm)
                if (burn != e.kcal) {
                    Text("It moves at most 250 kcal a week, so one odd week can't throw it off.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlayButton("Update", onClick = { SmartBurn.apply(today(), burn, plan); onDone() }, modifier = Modifier.weight(1f))
                    PlayButton(
                        "Keep mine", onClick = { Graph.prefs.setLastCheckin(today()); onDone() }, modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest, contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (e.skippedPartialDays > 0) {
                Text(
                    "${plural(e.skippedPartialDays, "day")} looked half-logged (under ${(e.formulaKcal * Expenditure.PARTIAL_SHARE).f0()} kcal) and were left out.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** How the smart burn is doing: estimate, where it comes from, and what it still needs. */
@Composable
fun SmartBurnCard(snap: SmartBurn.Snapshot?, modifier: Modifier = Modifier) {
    val fc = LocalFun.current
    val smart by Graph.prefs.smartBurn.collectAsState()
    PlayCard(modifier, tint = fc.purple) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardTitle("Smart burn", Doodle.Star) {
                Switch(checked = smart, onCheckedChange = { Graph.prefs.setSmartBurn(it) })
            }
            val e = snap?.estimate
            when {
                e == null -> Text("Log a weigh-in to start.", style = MaterialTheme.typography.bodyMedium)
                e.status == Expenditure.Status.NEEDS_DATA -> {
                    Text("Learning your real burn. For now it uses the formula: ${e.formulaKcal.f0()} kcal a day.",
                        style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Needs a week with at least half the days logged and 3 weigh-ins spread over 6+ days. " +
                            "So far: ${e.loggedDays} logged ${if (e.loggedDays == 1) "day" else "days"}, ${e.weighIns} weigh-ins.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    Row(verticalAlignment = Alignment.Bottom) {
                        FitText(e.kcal.f0(), MaterialTheme.typography.displaySmall, Modifier.weight(1f, fill = false))
                        Text(" kcal a day", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Text(
                        "Formula ${e.formulaKcal.f0()} · your data ${e.dataKcal?.f0() ?: "–"} · " +
                            "trusting your data ${(e.confidence * 100).toInt()}%",
                        style = MonoSm,
                    )
                    PlayBar(e.confidence.toFloat(), fc.purple, height = 12.dp)
                    Text(
                        if (e.status == Expenditure.Status.CONFIDENT) "Confident: your weigh-ins and diary agree well."
                        else "Still learning: more weigh-ins and fully logged days sharpen it.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Text(
                "How it works: what you ate minus what your weight trend says you stored = what you burned. " +
                    "It already includes workouts, cardio and steps, so don't add exercise calories on top. " +
                    "Log whole days or skip them: a half-logged day looks like eating less.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun Double.f2(): String = String.format(java.util.Locale.US, "%.2f", this)
