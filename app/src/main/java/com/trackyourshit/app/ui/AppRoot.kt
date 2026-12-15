package com.trackyourshit.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.trackyourshit.app.data.isRecipe

private data class TabDef(val route: String, val label: String, val doodle: Doodle)

private val TABS = listOf(
    TabDef("diary", "Diary", Doodle.Book),
    TabDef("foods", "Foods", Doodle.Apple),
    TabDef("gym", "Gym", Doodle.Dumbbell),
    TabDef("progress", "Progress", Doodle.Chart),
    TabDef("settings", "Settings", Doodle.Palette),
)

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    var day by rememberSaveable { mutableLongStateOf(today()) }
    var gymDay by rememberSaveable { mutableLongStateOf(today()) }
    val ink = LocalFun.current.ink
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    fun newFood(barcode: String?) = nav.navigate(if (barcode.isNullOrBlank()) "food/0" else "food/0?barcode=$barcode")

    PaperBackground(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
        bottomBar = {
            if (TABS.any { it.route == route }) {
                DoodleNavBar(route) { r ->
                    nav.navigate(r) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
    ) { p ->
        NavHost(nav, startDestination = "diary", modifier = Modifier.padding(p).consumeWindowInsets(p)) {
            composable("diary") {
                DiaryScreen(
                    day = day, onDayChange = { day = it },
                    onAdd = { meal -> nav.navigate("add/$day/$meal") },
                    onDescribe = { meal -> nav.navigate("describe/$day/$meal") },
                    onPlan = { nav.navigate("plan") },
                )
            }
            composable(
                "describe/{day}/{meal}",
                arguments = listOf(navArgument("day") { type = NavType.LongType }, navArgument("meal") { type = NavType.IntType }),
            ) { b ->
                DescribeScreen(
                    day = b.arguments!!.getLong("day"),
                    meal = b.arguments!!.getInt("meal"),
                    onBack = { nav.popBackStack() },
                )
            }
            composable("plan") { PlanScreen(onBack = { nav.popBackStack() }) }
            composable(
                "add/{day}/{meal}",
                arguments = listOf(navArgument("day") { type = NavType.LongType }, navArgument("meal") { type = NavType.IntType }),
            ) { b ->
                AddFoodScreen(
                    day = b.arguments!!.getLong("day"),
                    meal = b.arguments!!.getInt("meal"),
                    onBack = { nav.popBackStack() },
                    onNewFood = ::newFood,
                    onNewRecipe = { nav.navigate("recipe/0") },
                    onDescribe = { nav.navigate("describe/${b.arguments!!.getLong("day")}/${b.arguments!!.getInt("meal")}") },
                )
            }
            composable(
                "food/{id}?barcode={barcode}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("barcode") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { b ->
                FoodEditScreen(
                    id = b.arguments!!.getLong("id"),
                    barcode = b.arguments?.getString("barcode"),
                    onDone = { nav.popBackStack() },
                )
            }
            composable("recipe/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { b ->
                RecipeEditScreen(id = b.arguments!!.getLong("id"), onDone = { nav.popBackStack() })
            }
            composable("foods") {
                FoodsScreen(
                    onOpen = { f -> nav.navigate(if (f.isRecipe()) "recipe/${f.id}" else "food/${f.id}") },
                    onNewFood = { newFood(null) },
                    onNewRecipe = { nav.navigate("recipe/0") },
                )
            }
            composable("gym") {
                GymScreen(day = gymDay, onDayChange = { gymDay = it }, onOpenExercise = { nav.navigate("exercise/$it") })
            }
            composable("exercise/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { b ->
                ExerciseScreen(id = b.arguments!!.getLong("id"), onBack = { nav.popBackStack() })
            }
            composable("progress") { ProgressScreen() }
            composable("settings") { SettingsScreen(onPlan = { nav.navigate("plan") }) }
        }
    }
    }
}

/** Paper bottom bar with an ink top rule; the current tab is a crayon-yellow scrap. */
@Composable
private fun DoodleNavBar(route: String?, onSelect: (String) -> Unit) {
    val ink = LocalFun.current.ink
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier.fillMaxWidth()
            .background(if (LocalIsDark.current) Color(0xFF1F0F0E) else Color(0xFFFFFDF7))
            .drawBehind { drawLine(ink, Offset(0f, 0f), Offset(size.width, 0f), 2.dp.toPx()) }
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TABS.forEach { t ->
            val sel = route == t.route
            Column(
                Modifier.weight(1f).clip(shape)
                    .then(if (sel) Modifier.background(CrayonYellow).border(2.dp, ink, shape) else Modifier)
                    .clickable { onSelect(t.route) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DoodleIcon(t.doodle, size = 26.dp, colored = sel)
                FitText(
                    t.label, MaterialTheme.typography.labelSmall,
                    color = if (sel) InkOnCrayon else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}
