package com.trackyourshit.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(onPlan: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = Graph.prefs
    val goals by prefs.goals.collectAsState()
    val profile by prefs.profile.collectAsState()

    // goals form
    var kcal by remember(goals) { mutableStateOf(goals.kcal.clean()) }
    var protein by remember(goals) { mutableStateOf(goals.protein.clean()) }
    var carbs by remember(goals) { mutableStateOf(goals.carbs.clean()) }
    var fat by remember(goals) { mutableStateOf(goals.fat.clean()) }
    var fineTune by remember { mutableStateOf(false) }

    var confirmImport by remember { mutableStateOf<android.net.Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            try { Backup.export(ctx, uri); Toast.makeText(ctx, "Backup saved", Toast.LENGTH_SHORT).show() }
            catch (e: Exception) { Toast.makeText(ctx, "Export failed: ${e.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        confirmImport = uri
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { PaperHeader("Settings", Doodle.Palette) },
    ) { p ->
        Column(
            Modifier.padding(p).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------- Look & feel ----------
            PlayCard(tint = MaterialTheme.colorScheme.secondary) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardTitle("Look & feel", Doodle.Palette)
                    val mode by prefs.themeMode.collectAsState()
                    val palette by prefs.palette.collectAsState()
                    Text("Day or night", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Like my phone", "Paper", "Chalkboard").forEachIndexed { i, l ->
                            PlayChip(
                                selected = mode == i, onClick = { prefs.setThemeMode(i) }, label = { Text(l) },
                                leadingIcon = when (i) {
                                    1 -> { { DoodleIcon(Doodle.Sun, size = 18.dp) } }
                                    2 -> { { DoodleIcon(Doodle.Moon, size = 18.dp) } }
                                    else -> null
                                },
                            )
                        }
                    }
                    Text("Colours", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PALETTES.forEachIndexed { i, pal ->
                            val acc = if (LocalIsDark.current) pal.dark else pal.light
                            PlayCard(Modifier.weight(1f), tint = acc.primary, onClick = { prefs.setPalette(i) }) {
                                Column(Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    FitText(pal.name, MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 4.dp)) {
                                        listOf(acc.primary, acc.secondary, acc.tertiary).forEach {
                                            Box(Modifier.size(14.dp).clip(CircleShape).background(it)
                                                .border(1.5.dp, LocalFun.current.ink, CircleShape))
                                        }
                                    }
                                    Text(if (palette == i) "picked" else " ", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // ---------- Plan ----------
            PlayCard(tint = LocalFun.current.green, onClick = onPlan) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardTitle("My plan", Doodle.Heart)
                    if (profile.maintenanceKcal > 0) {
                        Text("${goals.kcal.f0()} kcal a day · you burn about ${profile.maintenanceKcal.f0()}", style = MaterialTheme.typography.bodyMedium)
                        Text("P ${goals.protein.f0()} g · C ${goals.carbs.f0()} g · F ${goals.fat.f0()} g" +
                            (profile.goalWeightKg?.let { " · goal ${it.clean()} kg" } ?: ""),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("Tell it your weight and goal and it works out your daily calories.", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Change plan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }

            // ---------- Fine-tune ----------
            PlayCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardTitle("Fine-tune the numbers", Doodle.Pencil) {
                        TextButton(onClick = { fineTune = !fineTune }) { Text(if (fineTune) "Hide" else "Show") }
                    }
                    if (fineTune) {
                        NumField("Calories", kcal, { kcal = it }, Modifier.fillMaxWidth(), suffix = "kcal")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Protein", protein, { protein = it }, Modifier.weight(1f), suffix = "g")
                            NumField("Carbs", carbs, { carbs = it }, Modifier.weight(1f), suffix = "g")
                            NumField("Fat", fat, { fat = it }, Modifier.weight(1f), suffix = "g")
                        }
                        val macroKcal = (protein.num() ?: 0.0) * 4 + (carbs.num() ?: 0.0) * 4 + (fat.num() ?: 0.0) * 9
                        Text(
                            "Macros add up to ${macroKcal.f0()} kcal" +
                                (kcal.num()?.let { " (${if (macroKcal - it >= 0) "+" else ""}${(macroKcal - it).f0()} vs calories)" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Button(onClick = {
                            prefs.saveGoals(
                                goals.copy(
                                    kcal = kcal.num() ?: goals.kcal, protein = protein.num() ?: goals.protein,
                                    carbs = carbs.num() ?: goals.carbs, fat = fat.num() ?: goals.fat,
                                )
                            )
                            Toast.makeText(ctx, "Saved", Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.fillMaxWidth()) { Text("Save") }
                    }
                }
            }

            // ---------- Photo recognition ----------
            PhotoAiCard()

            // ---------- Backup ----------
            PlayCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardTitle("Backup", Doodle.Book)
                    Text("Everything lives only on this phone (food, weigh-ins and gym log). Export a backup now and then (e.g. to Google Drive).",
                        style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { exportLauncher.launch("trackyourshit-${LocalDate.now()}.json") }) { Text("Export") }
                        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }) { Text("Import") }
                    }
                }
            }

            Text(
                "Indian dishes: typical home recipes (IFCT-style values, normal oil). Basic ingredients: USDA FoodData Central (raw). " +
                    "Packaged foods: Open Food Facts (ODbL). " +
                    "Liquids on Open Food Facts are per 100 ml, treated as 100 g.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    confirmImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmImport = null },
            title = { Text("Replace all data?") },
            text = { Text("Importing replaces every food, recipe, diary entry and weigh-in on this phone with the backup's contents.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = null
                    scope.launch {
                        try { Toast.makeText(ctx, Backup.import(ctx, uri), Toast.LENGTH_LONG).show() }
                        catch (e: Exception) { Toast.makeText(ctx, "Import failed: ${e.message}", Toast.LENGTH_LONG).show() }
                    }
                }) { Text("Replace", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmImport = null }) { Text("Cancel") } },
        )
    }
}

/** Gemini key + model for "snap a photo of your food". The key stays on the phone and out of backups. */
@Composable
private fun PhotoAiCard() {
    val ctx = LocalContext.current
    val prefs = Graph.prefs
    val savedKey by prefs.geminiKey.collectAsState()
    val savedModel by prefs.geminiModel.collectAsState()
    var key by remember(savedKey) { mutableStateOf(savedKey) }
    var model by remember(savedModel) { mutableStateOf(savedModel) }
    var show by remember { mutableStateOf(false) }
    PlayCard(tint = LocalFun.current.blue) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardTitle("Food photos", Doodle.Bowl)
            Text(
                "Snap your plate and Google's Gemini names each food and guesses the grams. It needs your own free " +
                    "API key: go to aistudio.google.com, sign in, tap \"Get API key\", create one and paste it here.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                key, { key = it.trim() }, label = { Text("Gemini API key") }, singleLine = true,
                visualTransformation = if (show) androidx.compose.ui.text.input.VisualTransformation.None
                    else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                trailingIcon = { TextButton(onClick = { show = !show }) { Text(if (show) "Hide" else "Show") } },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(model, { model = it.trim() }, label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text(
                "Only the photo (and any note you add) goes to Google; on the free tier Google may use it to improve " +
                    "its products. Your key stays on this phone and is left out of Export files.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = key != savedKey || model != savedModel, onClick = {
                    prefs.setGemini(key, model)
                    Toast.makeText(ctx, if (key.isBlank()) "Photo recognition off" else "Saved", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
                if (model != DEFAULT_GEMINI_MODEL) {
                    OutlinedButton(onClick = { model = DEFAULT_GEMINI_MODEL }) { Text("Default model") }
                }
            }
        }
    }
}
