package com.trackyourshit.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*

/**
 * Pick an amount of a food (in grams or servings) and a meal.
 * [per100] is per 100 g; [servingG] enables a "servings" unit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortionDialog(
    title: String,
    per100: Nutrients,
    initialGrams: Double?,
    servingG: Double?,
    servingLabel: String?,
    initialMeal: Int,
    confirmText: String,
    note: String? = null,
    onConfirm: (grams: Double, meal: Int) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    /** Start in "servings" mode (2 roti, 1 katori) rather than grams. */
    preferServing: Boolean = false,
) {
    val startServing = preferServing && servingG != null && servingG > 0
    var useServing by remember { mutableStateOf(startServing) }
    var amount by remember {
        mutableStateOf(
            if (startServing) ((initialGrams ?: servingG!!) / servingG!!).clean() else initialGrams?.clean() ?: ""
        )
    }
    var meal by remember { mutableIntStateOf(initialMeal) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val grams = amount.num()?.let { if (useServing && servingG != null) it * servingG else it }
    val eaten = grams?.let { per100.forGrams(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 2) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Per 100 g: ${per100.kcal.f0()} kcal · ${macroLine(per100)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (servingG != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayChip(
                            selected = !useServing,
                            onClick = {
                                if (useServing) { amount.num()?.let { amount = (it * servingG).clean() }; useServing = false }
                            },
                            label = { Text("grams") },
                        )
                        PlayChip(
                            selected = useServing,
                            onClick = {
                                if (!useServing) { amount.num()?.let { amount = (it / servingG).clean() }; useServing = true }
                            },
                            label = { Text("${servingLabel?.removePrefix("1 ") ?: "serving"} (${servingG.clean()} g)", maxLines = 1) },
                        )
                    }
                }
                NumField(
                    label = if (useServing) "How many" else "Amount",
                    value = amount,
                    onChange = { amount = it },
                    suffix = if (useServing) "×" else "g",
                    focusRequester = focus,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (useServing && grams != null) Text("= ${grams.clean()} g", style = MaterialTheme.typography.bodySmall)
                MealChips(meal) { meal = it }
                HorizontalDivider()
                NutrientTable(eaten ?: Nutrients())
            }
        },
        confirmButton = {
            TextButton(enabled = grams != null && grams > 0, onClick = { onConfirm(grams!!, meal) }) { Text(confirmText) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

/** Result of the manual entry form. */
data class QuickEntry(val name: String, val n: Nutrients, val grams: Double?, val saveAsFood: Boolean)

/** Type in exactly what you ate: name + nutrients (+ optional weight). */
@Composable
fun QuickEntryForm(
    initial: LogEntry?,
    submitLabel: String,
    modifier: Modifier = Modifier,
    showSaveOption: Boolean = true,
    onSubmit: (QuickEntry) -> Unit,
) {
    val key = initial?.id ?: -1L
    var name by rememberSaveable(key) { mutableStateOf(initial?.name ?: "") }
    var grams by rememberSaveable(key) { mutableStateOf(initial?.grams?.clean() ?: "") }
    var kcal by rememberSaveable(key) { mutableStateOf(initial?.n?.kcal?.clean() ?: "") }
    var protein by rememberSaveable(key) { mutableStateOf(initial?.n?.protein?.clean() ?: "") }
    var carbs by rememberSaveable(key) { mutableStateOf(initial?.n?.carbs?.clean() ?: "") }
    var fat by rememberSaveable(key) { mutableStateOf(initial?.n?.fat?.clean() ?: "") }
    var fiber by rememberSaveable(key) { mutableStateOf(initial?.n?.fiber?.clean() ?: "") }
    var sugar by rememberSaveable(key) { mutableStateOf(initial?.n?.sugar?.clean() ?: "") }
    var sodium by rememberSaveable(key) { mutableStateOf(initial?.n?.sodiumMg?.clean() ?: "") }
    var save by rememberSaveable(key) { mutableStateOf(false) }

    val n = Nutrients(
        kcal.num() ?: 0.0, protein.num() ?: 0.0, carbs.num() ?: 0.0, fat.num() ?: 0.0,
        fiber.num() ?: 0.0, sugar.num() ?: 0.0, sodium.num() ?: 0.0,
    )
    val valid = name.isNotBlank() && kcal.num() != null

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name, onValueChange = { name = it }, label = { Text("What did you eat?") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        NumField("Weight eaten (optional)", grams, { grams = it }, Modifier.fillMaxWidth(), suffix = "g")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Calories", kcal, { kcal = it }, Modifier.weight(1f), suffix = "kcal")
            NumField("Protein", protein, { protein = it }, Modifier.weight(1f), suffix = "g")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Carbs", carbs, { carbs = it }, Modifier.weight(1f), suffix = "g")
            NumField("Fat", fat, { fat = it }, Modifier.weight(1f), suffix = "g")
        }

        val fromMacros = n.kcalFromMacros
        if (fromMacros > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Macros add up to ${fromMacros.f0()} kcal (4/4/9)",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { kcal = fromMacros.f0() }) { Text("Use") }
            }
        }
        if (showSaveOption) {
            val canSave = (grams.num() ?: 0.0) > 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = save && canSave, onCheckedChange = { save = it }, enabled = canSave)
                Text(
                    if (canSave) "Also save to My foods (per 100 g is worked out from the weight)"
                    else "Enter the weight to also save this as a reusable food",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Button(
            enabled = valid,
            onClick = {
                onSubmit(QuickEntry(name.trim(), n, grams.num()?.takeIf { it > 0 }, save && (grams.num() ?: 0.0) > 0))
                if (initial == null) {
                    name = ""; grams = ""; kcal = ""; protein = ""; carbs = ""; fat = ""
                    fiber = ""; sugar = ""; sodium = ""; save = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(submitLabel, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun QuickEntryDialog(
    entry: LogEntry,
    onSave: (LogEntry) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var meal by remember { mutableIntStateOf(entry.meal) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit entry") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MealChips(meal) { meal = it }
                QuickEntryForm(entry, "Save", showSaveOption = false) { q ->
                    onSave(entry.copy(name = q.name, n = q.n, grams = q.grams, meal = meal))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
