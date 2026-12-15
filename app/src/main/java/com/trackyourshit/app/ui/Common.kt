package com.trackyourshit.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Formatting ----------

fun Double.f0(): String = String.format(Locale.US, "%.0f", this)
fun Double.f1(): String = String.format(Locale.US, "%.1f", this)

/** For text fields: 12.0 -> "12", 12.25 -> "12.25". */
fun Double.clean(): String =
    if (this == Math.floor(this) && !isInfinite()) this.toLong().toString()
    else String.format(Locale.US, "%.2f", this).trimEnd('0').trimEnd('.')

fun String.num(): Double? = trim().replace(',', '.').toDoubleOrNull()

fun today(): Long = LocalDate.now().toEpochDay()

fun dayLabel(day: Long): String = when (day - today()) {
    0L -> "Today"
    -1L -> "Yesterday"
    1L -> "Tomorrow"
    else -> LocalDate.ofEpochDay(day).let { d ->
        d.format(DateTimeFormatter.ofPattern(if (d.year == LocalDate.now().year) "EEE d MMM" else "EEE d MMM yy", Locale.UK))
    }
}

fun shortDate(day: Long): String = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("d MMM"))

fun macroLine(n: Nutrients) = "P ${n.protein.f1()} · C ${n.carbs.f1()} · F ${n.fat.f1()}"

// ---------- Inputs ----------

@Composable
fun NumField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { s -> onChange(s.filter { it.isDigit() || it == '.' || it == ',' }) },
        label = { Text(label, maxLines = 1) },
        suffix = suffix?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        modifier = modifier.let { m -> focusRequester?.let { m.focusRequester(it) } ?: m },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealChips(selected: Int, onSelect: (Int) -> Unit) {
    // Wraps instead of scrolling, so no chip is ever half off-screen.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MEALS.forEachIndexed { i, m ->
            PlayChip(selected = selected == i, onClick = { onSelect(i) }, label = { Text(m) })
        }
    }
}

// ---------- Display ----------

@Composable
fun MacroBar(label: String, value: Double, goal: Double, unit: String, color: Color) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                "${value.f0()} / ${goal.f0()} $unit",
                style = MonoMd,
                color = if (value > goal) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        }
        PlayBar(if (goal > 0) (value / goal).toFloat() else 0f, color, Modifier.padding(top = 4.dp), height = 12.dp)
    }
}

@Composable
fun NutrientTable(n: Nutrients) {
    Column(Modifier.fillMaxWidth()) {
        @Composable
        fun row(label: String, v: String, bold: Boolean = false) {
            Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                Text(label, Modifier.weight(1f), fontWeight = if (bold) FontWeight.Bold else null)
                Text(v, fontWeight = if (bold) FontWeight.Bold else null)
            }
        }
        row("Calories", "${n.kcal.f1()} kcal", bold = true)
        row("Protein", "${n.protein.f1()} g")
        row("Carbs", "${n.carbs.f1()} g")
        row("Fat", "${n.fat.f1()} g")
    }
}

@Composable
fun FoodRow(food: Food, onClick: () -> Unit) {
    val tag = when (food.source) {
        FoodSource.RECIPE -> "Recipe"
        FoodSource.OFF -> "Packaged"
        FoodSource.BUILTIN -> "Basic"
        FoodSource.DISH -> "Dish"
        else -> "Mine"
    }
    val fc = LocalFun.current
    val tagColor = when (food.source) {
        FoodSource.RECIPE -> CrayonGreen
        FoodSource.OFF -> fc.meals[2]
        FoodSource.DISH -> CrayonYellow
        FoodSource.BUILTIN -> fc.orange
        else -> fc.pink
    }
    // A small paper scrap per food: name, mono numbers, and a coloured source sticker.
    PlayCard(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        onClick = onClick,
        seed = (food.id % 3).toInt(),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(food.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(food.brand, "${food.per100.kcal.f0()} kcal/100g", macroLine(food.per100)).joinToString(" · "),
                    style = MonoSm, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Sticker(tag, tagColor, solid = true)
        }
    }
}

/** "Today's page", "Yesterday's workout", or a short date for anything further away. */
fun dayTitle(day: Long, noun: String): String = when (day - today()) {
    0L -> "Today's $noun"
    -1L -> "Yesterday's $noun"
    1L -> "Tomorrow's $noun"
    else -> dayLabel(day)
}

/** The app's little brand mark: a crayon-yellow badge with a paintbrush, stuck on at a tilt. */
@Composable
fun BrandMark(size: Dp = 40.dp) {
    val ink = LocalFun.current.ink
    Box(
        Modifier.size(size).rotate(-6f)
            .drawBehind { drawCircle(ink, this.size.minDimension / 2, center + Offset(2.dp.toPx(), 2.dp.toPx())) }
            .clip(CircleShape).background(CrayonYellow).border(2.dp, ink, CircleShape),
        contentAlignment = Alignment.Center,
    ) { OnCrayon { DoodleIcon(Doodle.Brush, size = size * 0.6f) } }
}

/** "★ 5 day row" streak sticker. */
@Composable
fun StreakBadge(days: Int, modifier: Modifier = Modifier) {
    val ink = LocalFun.current.ink
    val shape = RoundedCornerShape(50)
    Row(
        modifier.padding(end = 2.dp, bottom = 2.dp).rotate(1f)
            .drawBehind { translate(2.dp.toPx(), 2.dp.toPx()) { drawOutline(shape.createOutline(size, layoutDirection, this), ink) } }
            .clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLowest).border(2.dp, ink, shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DoodleIcon(Doodle.Star, size = 18.dp, colored = days > 0, fillColor = MaterialTheme.colorScheme.primaryContainer)
        Spacer(Modifier.width(6.dp))
        Text("$days day row", style = MonoSm, maxLines = 1)
    }
}

/**
 * Page header shared by Diary and Gym, after the design's top bar:
 * brand + streak on top, then a big "Today's page" title with round arrow stamps to flip days.
 * The title shrinks rather than overflowing, however far you step.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayTopBar(
    day: Long,
    onDayChange: (Long) -> Unit,
    noun: String,
    summary: String? = null,
    streak: Int? = null,
    action: Pair<Doodle, () -> Unit>? = null,
    /** Inside a list that already has page margins and status-bar padding. */
    embedded: Boolean = false,
) {
    var picker by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth()
            .let { if (embedded) it else it.windowInsetsPadding(WindowInsets.statusBars) }
            .padding(start = if (embedded) 0.dp else 20.dp, end = if (embedded) 0.dp else 18.dp, top = 12.dp, bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark()
            Spacer(Modifier.width(10.dp))
            FitText("TrackYourShit", MaterialTheme.typography.headlineSmall, Modifier.weight(1f))
            if (streak != null) { StreakBadge(streak); Spacer(Modifier.width(8.dp)) }
            if (action != null) StampIconButton(onClick = action.second) { DoodleIcon(action.first, size = 24.dp) }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { picker = true }) {
                FitText(dayTitle(day, noun), MaterialTheme.typography.displaySmall)
                if (summary != null) {
                    Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }
            Spacer(Modifier.width(8.dp))
            StampIconButton(onClick = { onDayChange(day - 1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous day", modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(6.dp))
            StampIconButton(onClick = { onDayChange(day + 1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next day", modifier = Modifier.size(26.dp))
            }
        }
        // A way home that never competes with the title for room.
        val off = day - today()
        if (off != 0L) {
            Sticker(
                if (off > 0) "$off ${if (off == 1L) "day" else "days"} ahead · back to today"
                else "${-off} ${if (off == -1L) "day" else "days"} ago · back to today",
                CrayonYellow, solid = true, tilt = -1f,
                modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).clickable { onDayChange(today()) },
            )
        }
    }
    if (picker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = day * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { picker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDayChange(it / 86_400_000L) }
                    picker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picker = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

/** A section heading inside a card: doodle + marker-lettered title, never wraps. */
@Composable
fun CardTitle(text: String, doodle: Doodle? = null, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (doodle != null) { DoodleIcon(doodle, size = 28.dp); Spacer(Modifier.width(8.dp)) }
        FitText(text, MaterialTheme.typography.headlineSmall, Modifier.weight(1f))
        trailing()
    }
}

/** Screen header drawn on the paper: round back stamp, brand-style doodle badge, big marker title. */
@Composable
fun PaperHeader(title: String, doodle: Doodle? = null, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    val ink = LocalFun.current.ink
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).heightIn(min = 64.dp)
            .padding(start = if (onBack != null) 16.dp else 20.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            StampIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
        }
        if (doodle != null) {
            Box(
                Modifier.size(40.dp).rotate(-6f)
                    .drawBehind { drawCircle(ink, size.minDimension / 2, center + Offset(2.dp.toPx(), 2.dp.toPx())) }
                    .clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLowest).border(2.dp, ink, CircleShape),
                contentAlignment = Alignment.Center,
            ) { DoodleIcon(doodle, size = 26.dp) }
            Spacer(Modifier.width(12.dp))
        }
        FitText(title, MaterialTheme.typography.displaySmall, Modifier.weight(1f))
        actions()
    }
}
