package com.trackyourshit.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch

/** Create or edit a single food, typically copied from a nutrition label. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodEditScreen(id: Long, barcode: String?, onDone: () -> Unit) {
    val db = Graph.db
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var loaded by rememberSaveable { mutableStateOf(id == 0L) }
    var original by remember { mutableStateOf<Food?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf(barcode ?: "") }
    var perServing by rememberSaveable { mutableStateOf(false) }
    var servingG by rememberSaveable { mutableStateOf("") }
    var servingLabel by rememberSaveable { mutableStateOf("") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    var carbs by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    var fiber by rememberSaveable { mutableStateOf("") }
    var sugar by rememberSaveable { mutableStateOf("") }
    var sodium by rememberSaveable { mutableStateOf("") }
    var aliases by rememberSaveable { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id != 0L) {
            val f = db.foods().get(id) ?: return@LaunchedEffect
            original = f
            if (!loaded) {
                name = f.name; brand = f.brand ?: ""; code = f.barcode ?: ""
                servingG = f.servingG?.clean() ?: ""; servingLabel = f.servingLabel ?: ""
                kcal = f.per100.kcal.clean(); protein = f.per100.protein.clean(); carbs = f.per100.carbs.clean()
                fat = f.per100.fat.clean(); fiber = f.per100.fiber.clean(); sugar = f.per100.sugar.clean()
                sodium = f.per100.sodiumMg.clean(); aliases = f.aliases ?: ""
                loaded = true
            }
        }
    }

    val entered = Nutrients(
        kcal.num() ?: 0.0, protein.num() ?: 0.0, carbs.num() ?: 0.0, fat.num() ?: 0.0,
        fiber.num() ?: 0.0, sugar.num() ?: 0.0, sodium.num() ?: 0.0,
    )
    val sG = servingG.num()?.takeIf { it > 0 }
    val per100 = if (perServing) sG?.let { entered * (100.0 / it) } else entered
    val valid = name.isNotBlank() && kcal.num() != null && per100 != null

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (id == 0L) "New food" else "Edit food") },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    if (id != 0L) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete") }
                    TextButton(enabled = valid, onClick = {
                        val f = (original ?: Food(name = "")).copy(
                            name = name.trim(), brand = brand.trim().ifBlank { null }, barcode = code.trim().ifBlank { null },
                            source = original?.source ?: FoodSource.CUSTOM, per100 = per100!!,
                            servingG = sG, servingLabel = servingLabel.trim().ifBlank { null },
                            aliases = aliases.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                                .distinct().joinToString(", ").ifBlank { null },
                            updatedAt = System.currentTimeMillis(),
                        )
                        scope.launch {
                            if (f.id == 0L) db.foods().insert(f) else db.foods().update(f)
                            Toast.makeText(ctx, "Saved ${f.name}", Toast.LENGTH_SHORT).show()
                            onDone()
                        }
                    }) { Text("Save") }
                },
            )
        },
    ) { p ->
        Column(
            Modifier.padding(p).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                aliases, { aliases = it }, label = { Text("Also called (comma separated)") },
                placeholder = { Text("e.g. mummy wali dal, yellow dal") },
                supportingText = { Text("\"Tell me what you ate\" matches these words to this food.") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(brand, { brand = it }, label = { Text("Brand (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(code, { code = it.filter(Char::isDigit) }, label = { Text("Barcode") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Serving size", servingG, { servingG = it }, Modifier.weight(1f), suffix = "g")
                OutlinedTextField(servingLabel, { servingLabel = it }, label = { Text("Serving name") },
                    placeholder = { Text("1 bowl") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            Text("Nutrition values are", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayChip(selected = !perServing, onClick = { perServing = false }, label = { Text("per 100 g / ml") })
                PlayChip(selected = perServing, onClick = { perServing = true }, label = { Text("per serving") })
            }
            if (perServing && sG == null) {
                Text("Enter the serving size in grams above so values can be converted.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Calories", kcal, { kcal = it }, Modifier.weight(1f), suffix = "kcal")
                NumField("Protein", protein, { protein = it }, Modifier.weight(1f), suffix = "g")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Carbs", carbs, { carbs = it }, Modifier.weight(1f), suffix = "g")
                NumField("Fat", fat, { fat = it }, Modifier.weight(1f), suffix = "g")
            }

            val fromMacros = entered.kcalFromMacros
            if (fromMacros > 0 && kcal.num() != null) {
                val diff = (kcal.num()!! - fromMacros)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Check: macros give ${fromMacros.f0()} kcal (${if (diff >= 0) "+" else ""}${diff.f0()} vs label). " +
                            "Small gaps are normal (fibre, rounding).",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (per100 != null && perServing) {
                HorizontalDivider()
                Text("Stored per 100 g:", style = MaterialTheme.typography.labelLarge)
                NutrientTable(per100)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete $name?") },
            text = { Text("It'll be hidden from search. Past diary entries keep their numbers.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    original?.let { f -> scope.launch { db.foods().update(f.copy(archived = true)); onDone() } }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
