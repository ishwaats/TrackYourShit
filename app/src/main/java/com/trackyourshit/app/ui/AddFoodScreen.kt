package com.trackyourshit.app.ui

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch

/** Save an (possibly not-yet-stored) food and log [grams] of it. */
suspend fun logFood(food: Food, grams: Double, meal: Int, day: Long): Food {
    val dao = Graph.db.foods()
    val stored = if (food.id != 0L) food else {
        val existing = food.barcode?.let { dao.byBarcode(it) }
        existing ?: food.copy(id = dao.insert(food))
    }
    Graph.db.log().insert(
        LogEntry(day = day, meal = meal, name = stored.name, foodId = stored.id, grams = grams, n = stored.per100.forGrams(grams))
    )
    return stored
}

fun scanBarcode(ctx: Context, onCode: (String) -> Unit, onError: (String) -> Unit) {
    val opts = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
        .build()
    GmsBarcodeScanning.getClient(ctx, opts).startScan()
        .addOnSuccessListener { b -> b.rawValue?.let(onCode) }
        .addOnFailureListener { onError(it.message ?: "Scanner unavailable") }
}

fun looksLikeBarcode(s: String) = s.trim().let { it.length in 8..14 && it.all(Char::isDigit) }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddFoodScreen(
    day: Long,
    meal: Int,
    onBack: () -> Unit,
    onNewFood: (barcode: String?) -> Unit,
    onNewRecipe: () -> Unit,
    onDescribe: () -> Unit,
) {
    val ctx = LocalContext.current
    val db = Graph.db
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val focus = LocalFocusManager.current

    var mealSel by rememberSaveable { mutableIntStateOf(meal) }
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Food?>(null) }

    var online by remember { mutableStateOf<List<Food>>(emptyList()) }
    var onlineQuery by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notFound by remember { mutableStateOf<String?>(null) }

    val recent by remember { db.foods().recent() }.collectAsState(initial = emptyList())
    val mine by remember { db.foods().mine() }.collectAsState(initial = emptyList())
    val builtin by remember { db.foods().builtin() }.collectAsState(initial = emptyList())
    val dishes by remember { db.foods().dishes() }.collectAsState(initial = emptyList())
    val results by remember(query) { db.foods().search(query.trim()) }.collectAsState(initial = emptyList())

    fun lookupBarcode(code: String) {
        scope.launch {
            loading = true; error = null
            try {
                val local = db.foods().byBarcode(code)
                val found = local ?: OpenFoodFacts.product(code)
                if (found != null) picked = found else notFound = code
            } catch (e: Exception) {
                error = "Couldn't reach Open Food Facts (${e.message}). You can still enter it from the label."
                notFound = code
            } finally {
                loading = false
            }
        }
    }

    fun searchOnline() {
        val q = query.trim()
        if (q.isEmpty()) return
        focus.clearFocus()
        if (looksLikeBarcode(q)) { lookupBarcode(q); return }
        scope.launch {
            loading = true; error = null
            try {
                online = OpenFoodFacts.search(q); onlineQuery = q
            } catch (e: Exception) {
                error = "Online search failed: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Add food")
                        Text(dayLabel(day), style = MaterialTheme.typography.bodySmall)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    TextButton(onClick = {
                        scanBarcode(ctx, ::lookupBarcode) { error = it }
                    }) { Text("Scan barcode") }
                },
            )
        },
    ) { p ->
        Column(Modifier.padding(p).fillMaxSize().imePadding()) {
            Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MealChips(mealSel) { mealSel = it }
                if (tab != 2) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(if (tab == 0) "Search dishes & my foods" else "Packaged product or barcode", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, "Clear") }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { if (tab == 1) searchOnline() else focus.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            TabRow(selectedTabIndex = tab, modifier = Modifier.padding(top = 8.dp), containerColor = androidx.compose.ui.graphics.Color.Transparent) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Foods", maxLines = 1) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Packaged", maxLines = 1) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Manual", maxLines = 1) })
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp))
            }

            when (tab) {
                0 -> LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        PlayCard(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp), tint = LocalFun.current.blue, onClick = onDescribe) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                DoodleIcon(Doodle.Pencil, size = 30.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Just tell me what you ate", style = MaterialTheme.typography.titleSmall, maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                    Text("Type it like you'd say it, or snap a photo", style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                    item {
                        FlowRow(
                            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AssistChip(onClick = { onNewFood(null) }, label = { Text("New food") },
                                leadingIcon = { Icon(Icons.Filled.Add, null) })
                            AssistChip(onClick = onNewRecipe, label = { Text("New recipe") },
                                leadingIcon = { Icon(Icons.Filled.Add, null) })
                        }
                    }
                    if (query.isBlank()) {
                        section("Recent", recent) { picked = it }
                        section("My foods & recipes", mine) { picked = it }
                        section("Indian dishes", dishes) { picked = it }
                        section("Basic ingredients (USDA, raw)", builtin) { picked = it }
                    } else {
                        if (looksLikeBarcode(query)) {
                            item {
                                TextButton(onClick = { lookupBarcode(query.trim()) }, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text("Look up barcode ${query.trim()}")
                                }
                            }
                        }
                        section("Matches", results) { picked = it }
                        item {
                            TextButton(onClick = { tab = 1; searchOnline() }, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text("Search \"${query.trim()}\" online →")
                            }
                        }
                    }
                }

                1 -> LazyColumn(Modifier.fillMaxSize()) {
                    if (onlineQuery == null || onlineQuery != query.trim()) {
                        item {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Searches the free Open Food Facts database of packaged products. " +
                                        "Scanning the barcode is more precise than searching by name.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Button(enabled = query.isNotBlank() && !loading, onClick = { searchOnline() }) {
                                    Text(if (query.isBlank()) "Type something to search" else "Search \"${query.trim()}\"")
                                }
                            }
                        }
                    }
                    if (onlineQuery != null && online.isEmpty() && !loading) {
                        item { Text("No results for \"$onlineQuery\"", Modifier.padding(16.dp)) }
                    }
                    items(online) { f -> FoodRow(f) { picked = f } }
                }

                else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
                    Text(
                        "Type in exactly what you ate. For a home-cooked dish you make often, a recipe " +
                            "(raw ingredients by weight + cooked weight) is the most precise.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    QuickEntryForm(initial = null, submitLabel = "Add to ${MEALS[mealSel]}") { q ->
                        scope.launch {
                            var foodId: Long? = null
                            if (q.saveAsFood && q.grams != null) {
                                foodId = db.foods().insert(
                                    Food(name = q.name, source = FoodSource.CUSTOM, per100 = q.n * (100.0 / q.grams))
                                )
                            }
                            db.log().insert(LogEntry(day = day, meal = mealSel, name = q.name, foodId = foodId, grams = q.grams, n = q.n))
                            snackbar.showSnackbar("Added ${q.name} to ${MEALS[mealSel]}")
                        }
                    }
                }
            }
        }
    }

    picked?.let { f ->
        PortionDialog(
            title = listOfNotNull(f.name, f.brand).joinToString(" · "),
            per100 = f.per100,
            initialGrams = f.servingG,
            servingG = f.servingG,
            servingLabel = f.servingLabel,
            initialMeal = mealSel,
            confirmText = "Add",
            note = f.cookedWeightG?.let { "Whole dish: ${it.clean()} g cooked" },
            preferServing = f.source == FoodSource.DISH,
            onConfirm = { grams, m ->
                picked = null
                mealSel = m
                scope.launch {
                    val stored = logFood(f, grams, m, day)
                    snackbar.showSnackbar("Added ${grams.clean()} g ${stored.name} to ${MEALS[m]}")
                }
            },
            onDismiss = { picked = null },
        )
    }

    notFound?.let { code ->
        AlertDialog(
            onDismissRequest = { notFound = null },
            title = { Text("Product not found") },
            text = { Text("Barcode $code isn't in Open Food Facts (or you're offline). Create it from the nutrition label? It'll be remembered for next time.") },
            confirmButton = { TextButton(onClick = { notFound = null; onNewFood(code) }) { Text("Enter from label") } },
            dismissButton = { TextButton(onClick = { notFound = null }) { Text("Cancel") } },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: String,
    foods: List<Food>,
    onPick: (Food) -> Unit,
) {
    if (foods.isEmpty()) return
    item {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
        )
    }
    items(foods, key = { "$title-${it.id}" }) { f -> FoodRow(f) { onPick(f) } }
}
