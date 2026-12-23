package com.trackyourshit.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen() {
    val db = Graph.db
    val scope = rememberCoroutineScope()
    val t = remember { today() }
    val totals by remember { db.log().totals(t - 29, t) }.collectAsState(initial = emptyList())
    val weights by remember { db.weights().all() }.collectAsState(initial = emptyList())
    val goals by Graph.prefs.goals.collectAsState()
    var kg by remember { mutableStateOf("") }
    val snap = rememberSmartBurn(weights, totals)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { PaperHeader("Progress", Doodle.Chart) },
    ) { p ->
        LazyColumn(
            Modifier.padding(p).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SmartBurnCard(snap) }
            // ---- Weight ----
            item {
                PlayCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardTitle("Body weight", Doodle.Heart)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Today's weight", kg, { kg = it }, Modifier.weight(1f), suffix = "kg")
                            Button(enabled = (kg.num() ?: 0.0) > 0, onClick = {
                                val v = kg.num()!!
                                scope.launch { db.weights().upsert(WeightEntry(today(), v)) }
                                kg = ""
                            }) { Text("Save") }
                        }
                        val recent = weights.filter { it.day >= t - 89 }.sortedBy { it.day }
                        if (recent.size >= 2) {
                            WeightChart(recent, weights)
                            // Trend from all weigh-ins so it is already settled at the chart's left edge.
                            val avg = Expenditure.trend(weights)
                            val last = avg.last().second
                            val weekAgo = avg.lastOrNull { it.first <= avg.last().first - 7 }?.second
                            Text(
                                "Trend weight ${last.f1()} kg" +
                                    (weekAgo?.let { " · ${if (last - it >= 0) "+" else ""}${(last - it).f1()} kg vs last week" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text("Dots = daily weigh-ins, line = trend weight (water swings smoothed out, gaps filled in).",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text("Weigh in daily, same time (morning, after the loo) for the cleanest trend.",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        weights.take(10).forEach { w ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(dayLabel(w.day), Modifier.weight(1f))
                                Text("${w.kg.f1()} kg")
                                IconButton(onClick = { scope.launch { db.weights().delete(w.day) } }) {
                                    Icon(Icons.Filled.Delete, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            // ---- Calories ----
            item {
                PlayCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardTitle("Calories, last 30 days", Doodle.Bowl)
                        val byDay = totals.associateBy { it.day }
                        CalorieBars((t - 29..t).map { byDay[it]?.n?.kcal ?: 0.0 }, goals.kcal)
                        Row(Modifier.fillMaxWidth()) {
                            Text(shortDate(t - 29), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            Text("Today", style = MaterialTheme.typography.labelSmall)
                        }
                        val last7 = totals.filter { it.day > t - 7 && it.n.kcal > 0 }
                        val logged30 = totals.filter { it.n.kcal > 0 }
                        if (last7.isNotEmpty()) {
                            val a = last7.map { it.n }.total() * (1.0 / last7.size)
                            Text("7-day average (${last7.size} ${if (last7.size == 1) "day" else "days"} logged)", fontWeight = FontWeight.Medium)
                            Text("${a.kcal.f0()} kcal · ${macroLine(a)}")
                            val maint = Graph.prefs.profile.collectAsState().value.maintenanceKcal
                            if (maint > 0) {
                                val deficit = maint - a.kcal
                                Text(
                                    if (deficit > 0) "Average deficit ${deficit.f0()} kcal a day. That's about ${(deficit * 7 / Plan.KCAL_PER_KG).f1()} kg of fat a week."
                                    else "Average ${(-deficit).f0()} kcal a day above your ${maint.f0()} burn, so not in deficit.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (deficit > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        if (logged30.isNotEmpty()) {
                            val a = logged30.map { it.n.kcal }.average()
                            Text("30-day average ${a.f0()} kcal over ${logged30.size} logged ${if (logged30.size == 1) "day" else "days"}",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightChart(points: List<WeightEntry>, all: List<WeightEntry>) {
    val line = MaterialTheme.colorScheme.primary
    val dot = MaterialTheme.colorScheme.outline
    val avg = Expenditure.trend(all).filter { it.first >= points.first().day }
    val minY = points.minOf { it.kg } - 0.5
    val maxY = points.maxOf { it.kg } + 0.5
    val minX = points.first().day
    val spanX = (points.last().day - minX).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.height(160.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(maxY.f1(), style = MaterialTheme.typography.labelSmall)
            Text(minY.f1(), style = MaterialTheme.typography.labelSmall)
        }
        Canvas(Modifier.weight(1f).height(160.dp).padding(start = 6.dp)) {
            fun x(d: Long) = (d - minX).toFloat() / spanX * size.width
            fun y(v: Double) = ((maxY - v) / (maxY - minY)).toFloat() * size.height
            points.forEach { drawCircle(dot, radius = 3.dp.toPx(), center = Offset(x(it.day), y(it.kg))) }
            val path = Path()
            avg.forEachIndexed { i, (d, v) -> if (i == 0) path.moveTo(x(d), y(v)) else path.lineTo(x(d), y(v)) }
            drawPath(path, line, style = Stroke(width = 3.dp.toPx()))
        }
    }
}

@Composable
private fun CalorieBars(values: List<Double>, goal: Double) {
    val bar = MaterialTheme.colorScheme.primary
    val over = MaterialTheme.colorScheme.error
    val goalColor = MaterialTheme.colorScheme.onSurfaceVariant
    val maxV = maxOf(values.maxOrNull() ?: 0.0, goal) * 1.1
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        if (maxV <= 0) return@Canvas
        val slot = size.width / values.size
        val w = slot * 0.7f
        values.forEachIndexed { i, v ->
            if (v <= 0) return@forEachIndexed
            val h = (v / maxV).toFloat() * size.height
            drawRect(
                color = if (v > goal) over else bar,
                topLeft = Offset(i * slot + (slot - w) / 2, size.height - h),
                size = Size(w, h),
            )
        }
        val gy = size.height - (goal / maxV).toFloat() * size.height
        drawLine(
            goalColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
        )
    }
}

@Suppress("unused")
private val unusedColor = Color.Unspecified
