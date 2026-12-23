package com.trackyourshit.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch

/**
 * "Tell me what you ate": free text -> items from the dish book and your own foods, each with a
 * guessed portion you can correct, then everything goes into the diary at once.
 */
@Composable
fun DescribeScreen(day: Long, meal: Int, onBack: () -> Unit) {
    val db = Graph.db
    val scope = rememberCoroutineScope()
    val fc = LocalFun.current

    var text by rememberSaveable { mutableStateOf("") }
    var defaultMeal by rememberSaveable { mutableIntStateOf(meal) }
    val items = remember { mutableStateListOf<ParsedItem>() }
    var parsed by remember { mutableStateOf(false) }
    var fixing by remember { mutableStateOf<Int?>(null) }
    var saving by remember { mutableStateOf(false) }

    // ---- Photo recognition ----
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val geminiKey by Graph.prefs.geminiKey.collectAsState()
    val geminiModel by Graph.prefs.geminiModel.collectAsState()
    var photo by remember { mutableStateOf<android.net.Uri?>(null) }      // picked, waiting for "Recognise"
    var cameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var analysing by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var photoNote by remember { mutableStateOf<String?>(null) }
    var needKey by remember { mutableStateOf(false) }
    val takePicture = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.TakePicture()
    ) { ok -> if (ok) photo = cameraUri }
    val pickPicture = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photo = uri }

    fun snap() {
        if (geminiKey.isBlank()) { needKey = true; return }
        val dir = java.io.File(ctx.cacheDir, "photos").apply { mkdirs() }
        val f = java.io.File(dir, "meal-${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        cameraUri = uri
        runCatching { takePicture.launch(uri) }.onFailure { photoError = "No camera app found." }
    }

    fun recognise(uri: android.net.Uri, note: String) {
        analysing = true
        photoError = null
        scope.launch {
            try {
                val jpeg = FoodVision.loadJpeg(ctx, uri)
                val result = FoodVision.analyse(jpeg, note, geminiKey, geminiModel)
                val found = FoodVision.toItems(result, db.foods().allActive(), defaultMeal)
                items.addAll(found)
                parsed = true
                photoNote = result.note
                if (found.isEmpty()) photoError = "Gemini didn't spot any food in that photo."
            } catch (e: FoodVision.VisionException) {
                photoError = e.message
            } catch (e: Exception) {
                photoError = "Something went wrong reading the photo: ${e.message}"
            } finally {
                analysing = false
                // Camera shots are only needed until they're recognised.
                if (uri == cameraUri) runCatching { ctx.contentResolver.delete(uri, null, null) }
            }
        }
    }

    fun workItOut() {
        scope.launch {
            val parser = MealParser(db.foods().allActive())
            items.clear()
            items.addAll(parser.parse(text, defaultMeal))
            parsed = true
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { PaperHeader("What did you eat?", Doodle.Pencil, onBack = onBack) },
        bottomBar = {
            val known = items.filter { it.food != null && it.grams > 0 }
            if (parsed && items.isNotEmpty()) {
                val total = known.map { it.n }.total()
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f))
                        .navigationBarsPadding().imePadding().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            FitText("${total.kcal.f0()} kcal", MaterialTheme.typography.titleLarge)
                            Text(macroLine(total), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val unknown = items.size - known.size
                        if (unknown > 0) Sticker("$unknown not matched", fc.red)
                    }
                    PlayButton(
                        if (known.isEmpty()) "Nothing to add yet" else "Add ${known.size} to ${dayLabel(day)}",
                        enabled = known.isNotEmpty() && !saving,
                        onClick = {
                            saving = true
                            scope.launch {
                                val now = System.currentTimeMillis()
                                db.log().insertAll(known.mapIndexed { k, it ->
                                    LogEntry(day = day, meal = it.meal, name = it.food!!.name, foodId = it.food.id.takeIf { id -> id > 0 },
                                        grams = it.grams, n = it.n, createdAt = now + k)
                                })
                                onBack()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) { p ->
        LazyColumn(
            Modifier.padding(p).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                PlayCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            text, { text = it; parsed = false },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                            placeholder = {
                                Text("e.g. breakfast a big bowl of poha. lunch 2 chapati, baingan sabzi, dal chawal. dinner gobhi sabzi and 3 rotis")
                            },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        )
                        Text("If you don't say which meal, it goes under:", style = MaterialTheme.typography.labelMedium)
                        MealChips(defaultMeal) { defaultMeal = it; if (parsed) workItOut() }
                        PlayButton("Work it out", onClick = ::workItOut, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth(),
                            color = fc.blue)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PlayButton("Camera", onClick = ::snap, enabled = !analysing, modifier = Modifier.weight(1f),
                                color = fc.orange, doodle = Doodle.Bowl)
                            PlayButton(
                                "Gallery",
                                onClick = {
                                    if (geminiKey.isBlank()) needKey = true
                                    else pickPicture.launch(androidx.activity.result.PickVisualMediaRequest(
                                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !analysing, modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest, contentColor = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (analysing) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Looking at your plate…", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        photoError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                        photoNote?.let {
                            Text("Gemini says: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "Amounts it understands: 2 roti, half katori, big bowl, 1 plate, a glass, 150 g. " +
                                "With no amount it uses a normal portion. Check those and correct them.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (parsed && items.isEmpty()) {
                item { Text("Didn't find any food in that. Try naming dishes, like \"dal\" or \"2 roti\".") }
            }
            if (parsed) {
                MEALS.indices.forEach { m ->
                    val idx = items.indices.filter { items[it].meal == m }
                    if (idx.isEmpty()) return@forEach
                    item(key = "h$m") {
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            DoodleIcon(MEAL_DOODLES[m], size = 24.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(MEALS[m], style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("${idx.sumOf { items[it].n.kcal }.f0()} kcal", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    idx.forEach { i ->
                        item(key = "i$i") {
                            ItemCard(
                                item = items[i],
                                color = fc.meals[m],
                                onGrams = { g -> items[i] = items[i].copy(grams = g, portion = "${g.clean()} g", assumed = false) },
                                onMeal = { nm -> items[i] = items[i].copy(meal = nm) },
                                onFix = { fixing = i },
                                onRemove = { items.removeAt(i) },
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    photo?.let { uri ->
        PhotoDialog(
            uri = uri,
            onRecognise = { note -> photo = null; recognise(uri, note) },
            onDismiss = { photo = null },
        )
    }
    if (needKey) {
        AlertDialog(
            onDismissRequest = { needKey = false },
            title = { Text("Photos need a Gemini key") },
            text = {
                Text("Recognising food in a photo uses Google's Gemini. Get a free API key at aistudio.google.com " +
                    "and paste it in Settings → Food photos.")
            },
            confirmButton = { TextButton(onClick = { needKey = false }) { Text("OK") } },
        )
    }

    fixing?.let { i ->
        val it0 = items.getOrNull(i) ?: run { fixing = null; return@let }
        val word = it0.said.split(' ').filter { w -> w.any(Char::isLetter) && w.lowercase() !in setOf("a", "an", "of", "big", "small") }
            .joinToString(" ")
        FixDialog(
            said = it0.said,
            word = word,
            onPick = { food, remember ->
                fixing = null
                val grams = if (it0.food == null || it0.grams <= 0) (food.pieceG ?: food.servingG ?: 100.0) else it0.grams
                items[i] = it0.copy(food = food, grams = grams, portion = food.servingLabel?.let { l -> "$l ≈ ${grams.clean()} g" } ?: "${grams.clean()} g")
                if (remember && word.isNotBlank()) scope.launch {
                    val fresh = db.foods().get(food.id) ?: return@launch
                    val list = (fresh.aliases?.split(',')?.map(String::trim) ?: emptyList()) + word.lowercase()
                    db.foods().update(fresh.copy(aliases = list.distinct().filter(String::isNotBlank).joinToString(", ")))
                }
            },
            onDismiss = { fixing = null },
        )
    }
}

@Composable
private fun ItemCard(
    item: ParsedItem,
    color: Color,
    onGrams: (Double) -> Unit,
    onMeal: (Int) -> Unit,
    onFix: () -> Unit,
    onRemove: () -> Unit,
) {
    val fc = LocalFun.current
    val unknown = item.food == null
    var grams by remember(item.grams) { mutableStateOf(if (item.grams > 0) item.grams.clean() else "") }
    var mealMenu by remember { mutableStateOf(false) }
    PlayCard(tint = if (unknown) fc.red else color) {
        Column(Modifier.padding(start = 14.dp, top = 10.dp, end = 4.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable(onClick = onFix).padding(vertical = 2.dp)) {
                    Text(
                        if (unknown) "Not sure what this is" else item.food!!.name,
                        style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        when {
                            item.fromPhoto && item.food?.source == FoodSource.AI -> "seen in the photo · Gemini's numbers · tap to use one of your foods"
                            item.fromPhoto -> "seen in the photo as \"${item.said}\" · your numbers · tap to change"
                            else -> "you wrote \"${item.said}\"" + if (unknown) " · tap to pick the food" else " · tap to change"
                        },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onRemove) { Icon(Icons.Filled.Close, "Remove") }
            }
            if (!unknown) {
                Row(Modifier.padding(top = 6.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        grams,
                        { s -> grams = s.filter { it.isDigit() || it == '.' }; grams.num()?.let { if (it > 0) onGrams(it) } },
                        suffix = { Text("g") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                        modifier = Modifier.width(110.dp),
                        textStyle = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        FitText("${item.n.kcal.f0()} kcal", MaterialTheme.typography.titleMedium)
                        Text(macroLine(item.n), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(Modifier.padding(top = 6.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val shape = MaterialTheme.shapes.small
                    Text(
                        (if (item.assumed) "Guessed: " else "") + item.portion,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                            .let { if (item.assumed) it.clip(shape).background(wash(fc.yellow)).border(1.5.dp, fc.ink, shape).padding(horizontal = 8.dp, vertical = 2.dp) else it },
                    )
                    Spacer(Modifier.weight(0.01f))
                    Box {
                        TextButton(onClick = { mealMenu = true }) { Text(MEALS[item.meal], maxLines = 1) }
                        DropdownMenu(mealMenu, { mealMenu = false }) {
                            MEALS.forEachIndexed { k, m ->
                                DropdownMenuItem(text = { Text("Move to $m") }, onClick = { mealMenu = false; onMeal(k) })
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Pick the right food for something the parser didn't know (or got wrong), and optionally remember the word. */
@Composable
private fun FixDialog(said: String, word: String, onPick: (Food, Boolean) -> Unit, onDismiss: () -> Unit) {
    var chosen by remember { mutableStateOf<Food?>(null) }
    var rememberIt by remember { mutableStateOf(true) }
    val c = chosen
    if (c == null) {
        IngredientPicker(
            onPick = { f, _ -> chosen = f },
            onDismiss = onDismiss,
            title = "Which food is \"$said\"?",
            initialQuery = word,
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(c.name, maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${c.per100.kcal.f0()} kcal per 100 g · ${macroLine(c.per100)}", style = MaterialTheme.typography.bodySmall)
                    if (word.isNotBlank() && !c.name.equals(word, ignoreCase = true)) {
                        Row(Modifier.clickable { rememberIt = !rememberIt }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(rememberIt, { rememberIt = it })
                            Text("Next time, \"$word\" means this")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onPick(c, rememberIt) }) { Text("Use it") } },
            dismissButton = { TextButton(onClick = { chosen = null }) { Text("Pick another") } },
        )
    }
}

/** Shows the picked photo, takes an optional note ("cooked in 1 tbsp ghee"), then sends it. */
@Composable
private fun PhotoDialog(uri: android.net.Uri, onRecognise: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var note by remember { mutableStateOf("") }
    var preview by remember(uri) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        preview = runCatching {
            val bytes = FoodVision.loadJpeg(ctx, uri)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                .asImageBitmap()
        }.getOrNull()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What's on the plate?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                preview?.let {
                    androidx.compose.foundation.Image(
                        it, contentDescription = "Your photo",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(MaterialTheme.shapes.small),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                } ?: Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                OutlinedTextField(
                    note, { note = it }, label = { Text("Anything the photo can't show? (optional)") },
                    placeholder = { Text("e.g. dal has 1 tbsp ghee, rotis are small") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Gemini guesses grams from the plate size. Check them, or weigh for precision.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { onRecognise(note) }) { Text("Recognise") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
