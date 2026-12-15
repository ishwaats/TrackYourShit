package com.trackyourshit.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch

private class Ingredient(val food: Food, grams: String) {
    var grams by mutableStateOf(grams)
}

/**
 * A home-cooked dish: raw ingredients by weight, then the weight of the finished dish.
 * Nutrition per 100 g of the cooked dish = total of ingredients / cooked weight.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditScreen(id: Long, onDone: () -> Unit) {
    val db = Graph.db
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var original by remember { mutableStateOf<Food?>(null) }
    var name by remember { mutableStateOf("") }
    val items: SnapshotStateList<Ingredient> = remember { mutableStateListOf() }
    var finished by remember { mutableStateOf("") }
    var pot by remember { mutableStateOf("") }
    var servingG by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(id == 0L) }

    LaunchedEffect(id) {
        if (id == 0L || loaded) return@LaunchedEffect
        val r = db.foods().get(id) ?: return@LaunchedEffect
        original = r
        name = r.name
        val ri = db.foods().items(id)
        val foods = db.foods().getMany(ri.map { it.foodId }).associateBy { it.id }
        ri.forEach { i -> foods[i.foodId]?.let { items.add(Ingredient(it, i.grams.clean())) } }
        pot = r.potWeightG?.clean() ?: ""
        finished = r.cookedWeightG?.let { (it + (r.potWeightG ?: 0.0)).clean() } ?: ""
        servingG = r.servingG?.clean() ?: ""
        loaded = true
    }

    val total = items.mapNotNull { i -> i.grams.num()?.let { i.food.per100.forGrams(it) } }.total()
    val rawWeight = items.sumOf { it.grams.num() ?: 0.0 }
    val net = finished.num()?.let { it - (pot.num() ?: 0.0) }?.takeIf { it > 0 }
    val cooked = net ?: rawWeight.takeIf { it > 0 }
    val per100 = cooked?.let { total * (100.0 / it) }
    val valid = name.isNotBlank() && items.isNotEmpty() && items.all { (it.grams.num() ?: 0.0) > 0 } && per100 != null

    fun save(asNew: Boolean) {
        val recipe = (if (asNew) null else original)?.copy(
            name = name.trim(), per100 = per100!!, cookedWeightG = cooked, potWeightG = pot.num(),
            servingG = servingG.num()?.takeIf { it > 0 }, updatedAt = System.currentTimeMillis(),
        ) ?: Food(
            name = name.trim(), source = FoodSource.RECIPE, per100 = per100!!, cookedWeightG = cooked,
            potWeightG = pot.num(), servingG = servingG.num()?.takeIf { it > 0 }, servingLabel = null,
        )
        scope.launch {
            val rid = if (recipe.id == 0L) db.foods().insert(recipe) else { db.foods().update(recipe); recipe.id }
            db.foods().clearItems(rid)
            db.foods().insertItems(items.map { RecipeItem(recipeId = rid, foodId = it.food.id, grams = it.grams.num()!!) })
            Toast.makeText(ctx, "Saved ${recipe.name}", Toast.LENGTH_SHORT).show()
            onDone()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (id == 0L) "New recipe" else "Edit recipe") },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    if (id != 0L) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete") }
                    TextButton(enabled = valid, onClick = { save(asNew = false) }) { Text("Save") }
                },
            )
        },
    ) { p ->
        LazyColumn(
            Modifier.padding(p).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(name, { name = it }, label = { Text("Dish name") }, placeholder = { Text("Dal tadka") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                Text(
                    "1. Weigh each RAW ingredient as it goes in (dry dal/rice, oil, ghee, veg).",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            items(items, key = { System.identityHashCode(it) }) { ing ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ing.food.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val g = ing.grams.num()
                        Text(
                            if (g != null) "${ing.food.per100.forGrams(g).kcal.f0()} kcal" else "—",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    NumField("Weight", ing.grams, { ing.grams = it }, Modifier.width(120.dp), suffix = "g")
                    IconButton(onClick = { items.remove(ing) }) { Icon(Icons.Filled.Close, "Remove") }
                }
            }
            item {
                OutlinedButton(onClick = { picking = true }) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Add ingredient")
                }
            }
            item {
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text(
                    "2. After cooking, weigh the finished dish. Weighing it in the pot? Enter the empty pot's weight too " +
                        "(it's remembered). Leave blank to use the raw total (${rawWeight.clean()} g).",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Finished weight", finished, { finished = it }, Modifier.weight(1f), suffix = "g")
                    NumField("Pot weight", pot, { pot = it }, Modifier.weight(1f), suffix = "g")
                }
            }
            item {
                NumField("Usual portion (optional)", servingG, { servingG = it }, Modifier.fillMaxWidth(), suffix = "g")
            }
            item {
                PlayCard(tint = MaterialTheme.colorScheme.tertiary) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Whole dish", fontWeight = FontWeight.Bold)
                        Text("${total.kcal.f0()} kcal · ${macroLine(total)} · ${cooked?.clean() ?: "?"} g cooked")
                        HorizontalDivider()
                        Text("Per 100 g cooked", fontWeight = FontWeight.Bold)
                        if (per100 != null) NutrientTable(per100) else Text("Add ingredients with weights")
                    }
                }
            }
            if (id != 0L) {
                item {
                    TextButton(enabled = valid, onClick = { save(asNew = true) }) {
                        Text("Save as a new recipe (keep the old one)")
                    }
                }
            }
        }
    }

    if (picking) {
        IngredientPicker(
            onPick = { f, grams -> items.add(Ingredient(f, grams?.clean() ?: "")); picking = false },
            onDismiss = { picking = false },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete $name?") },
            text = { Text("Past diary entries keep their numbers.") },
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

/** Full-screen search over local foods, plus barcode / online lookup for packaged ingredients. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientPicker(
    onPick: (Food, Double?) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Add ingredient",
    initialQuery: String = "",
) {
    val db = Graph.db
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(initialQuery) }
    var online by remember { mutableStateOf<List<Food>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val local by remember(query) { db.foods().search(query.trim()) }.collectAsState(initial = emptyList())
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { searchFocus.requestFocus() } }

    fun pickOnline(f: Food) {
        scope.launch {
            val stored = f.barcode?.let { db.foods().byBarcode(it) } ?: f.copy(id = db.foods().insert(f))
            onPick(stored, null)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        PaperBackground(Modifier.fillMaxSize()) {
            Column(Modifier.systemBarsPadding().imePadding()) {
                TopAppBar(
                    title = { Text(title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close") } },
                    actions = {
                        TextButton(onClick = {
                            scanBarcode(ctx, { code ->
                                scope.launch {
                                    loading = true
                                    try {
                                        val f = db.foods().byBarcode(code) ?: OpenFoodFacts.product(code)
                                        if (f != null) pickOnline(f) else msg = "Barcode $code not found. Add it under Foods first."
                                    } catch (e: Exception) { msg = "Lookup failed: ${e.message}" } finally { loading = false }
                                }
                            }) { msg = it }
                        }) { Text("Scan") }
                    },
                    windowInsets = WindowInsets(0, 0, 0, 0),
                )
                OutlinedTextField(
                    query, { query = it },
                    placeholder = { Text("Search ingredients") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, "Clear") } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                        .focusRequester(searchFocus),
                )
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
                msg?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp)) }
                LazyColumn(Modifier.fillMaxSize()) {
                    items(local, key = { it.id }) { f -> FoodRow(f) { onPick(f, null) } }
                    if (query.isNotBlank()) {
                        item {
                            TextButton(onClick = {
                                scope.launch {
                                    loading = true; msg = null
                                    try { online = OpenFoodFacts.search(query) } catch (e: Exception) { msg = "Search failed: ${e.message}" } finally { loading = false }
                                }
                            }, modifier = Modifier.padding(horizontal = 4.dp)) { Text("Search \"${query.trim()}\" online") }
                        }
                    }
                    items(online) { f -> FoodRow(f) { pickOnline(f) } }
                }
            }
        }
    }
}
