package com.trackyourshit.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch

/** One exercise's whole history: bests, a strength trend, and every session. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseScreen(id: Long, onBack: () -> Unit) {
    val gym = Graph.db.gym()
    val scope = rememberCoroutineScope()
    val ex by remember(id) { gym.exerciseFlow(id) }.collectAsState(initial = null)
    val sets by remember(id) { gym.setsForExercise(id) }.collectAsState(initial = emptyList())
    var renaming by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val sessions = sets.groupBy { it.day }.toList() // newest first
    val color = muscleColor(ex?.muscle ?: "")
    val best = sets.maxByOrNull { it.est1RM() }
    val heaviest = sets.maxWithOrNull(compareBy<WorkoutSet> { it.weightKg }.thenBy { it.reps })
    val trend = sessions.map { (d, s) -> d to s.maxOf { it.est1RM() } }.sortedBy { it.first }.takeLast(60)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(ex?.name ?: "", maxLines = 1) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = { renaming = true }) { Icon(Icons.Filled.Edit, "Edit") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete") }
                },
            )
        },
    ) { p ->
        LazyColumn(
            Modifier.padding(p).fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (sets.isEmpty()) {
                item {
                    PlayCard(tint = color) {
                        Text("No sets logged for this one yet. Add it from the Gym tab!", Modifier.padding(16.dp))
                    }
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("Best 1RM", "${best!!.est1RM().f0()} kg", setLabel(best), color, Modifier.weight(1f))
                        StatTile("Heaviest", "${heaviest!!.weightKg.clean()} kg", "× ${heaviest.reps} reps", color, Modifier.weight(1f))
                        StatTile("Sessions", "${sessions.size}", "${sets.size} sets", color, Modifier.weight(1f))
                    }
                }
                if (trend.size >= 2) {
                    item {
                        PlayCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Strength trend", style = MaterialTheme.typography.titleMedium)
                                Text("Best estimated 1-rep max each session (Epley formula).",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TrendChart(trend, color, "")
                                Row {
                                    Text(shortDate(trend.first().first), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                    Text(shortDate(trend.last().first), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                items(sessions, key = { it.first }) { (d, s) ->
                    PlayCard(tint = color) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(dayLabel(d), style = MaterialTheme.typography.titleSmall)
                            Text(s.joinToString("  ·  ") { "${it.weightKg.clean()}×${it.reps}" }, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Volume ${s.sumOf { it.volume() }.f0()} kg · best 1RM≈${s.maxOf { it.est1RM() }.f0()} kg",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            s.mapNotNull { it.note?.takeIf(String::isNotBlank) }.forEach {
                                Text("Note: $it", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    val current = ex
    if (renaming && current != null) {
        var name by remember { mutableStateOf(current.name) }
        var muscle by remember { mutableStateOf(current.muscle.ifBlank { "Other" }) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Edit exercise") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DefaultExercises.muscles.forEach { m ->
                            PlayChip(selected = muscle == m, onClick = { muscle = m }, label = { Text(m) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    scope.launch { gym.updateExercise(current.copy(name = name.trim(), muscle = muscle)) }
                    renaming = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Cancel") } },
        )
    }
    if (confirmDelete && current != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${current.name}?") },
            text = { Text("It disappears from the exercise list. Sets you already logged stay in your history.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch { gym.updateExercise(current.copy(archived = true)); onBack() }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, sub: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    PlayCard(modifier, tint = color) {
        Column(Modifier.padding(10.dp)) {
            FitText(label, MaterialTheme.typography.labelMedium)
            FitText(value, MaterialTheme.typography.titleLarge)
            FitText(sub, MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
