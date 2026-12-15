package com.trackyourshit.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trackyourshit.app.data.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FoodsScreen(onOpen: (Food) -> Unit, onNewFood: () -> Unit, onNewRecipe: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var fabMenu by remember { mutableStateOf(false) }
    val all by remember(query) { Graph.db.foods().search(query.trim()) }.collectAsState(initial = emptyList())
    val filters = listOf("All", "Dishes", "Recipes", "My foods", "Packaged", "Basics")
    val shown = all.filter {
        when (filter) {
            1 -> it.source == FoodSource.DISH
            2 -> it.source == FoodSource.RECIPE
            3 -> it.source == FoodSource.CUSTOM
            4 -> it.source == FoodSource.OFF
            5 -> it.source == FoodSource.BUILTIN
            else -> true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { PaperHeader("Foods", Doodle.Apple) },
        floatingActionButton = {
            Box {
                PlayButton("+ New", onClick = { fabMenu = true }, color = MaterialTheme.colorScheme.secondary)
                DropdownMenu(expanded = fabMenu, onDismissRequest = { fabMenu = false }) {
                    DropdownMenuItem(text = { Text("Food (from a label)") }, onClick = { fabMenu = false; onNewFood() })
                    DropdownMenuItem(text = { Text("Recipe (home-cooked dish)") }, onClick = { fabMenu = false; onNewRecipe() })
                }
            }
        },
    ) { p ->
        Column(Modifier.padding(p).fillMaxSize()) {
            OutlinedTextField(
                query, { query = it },
                placeholder = { Text("Search") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, "Clear") } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
            FlowRow(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filters.forEachIndexed { i, f -> PlayChip(selected = filter == i, onClick = { filter = i }, label = { Text(f) }) }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)) {
                items(shown, key = { it.id }) { f -> FoodRow(f) { onOpen(f) } }
                if (shown.isEmpty()) item { Text("Nothing here yet", Modifier.padding(16.dp)) }
            }
        }
    }
}
