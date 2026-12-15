package com.trackyourshit.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MealParserTest {
    private val parser = MealParser(BuiltInFoods.all + DishBook.all)

    private fun parse(s: String, meal: Int = 0) = parser.parse(s, meal).also { items ->
        println("\n> $s")
        items.forEach {
            println("  [${MEALS[it.meal]}] '${it.said}' -> ${it.food?.name ?: "??"} | ${it.portion} | " +
                "${"%.0f".format(it.n.kcal)} kcal${if (it.assumed) " (assumed)" else ""}")
        }
        println("  total ${"%.0f".format(items.sumOf { it.n.kcal })} kcal")
    }

    @Test fun wholeDayFromTheUser() {
        val items = parse(
            "for breakfast I had a big bowl filled with poha, in noon I ate 2 chapati, baingan sabzi, dal chawal " +
                "and in night I just ate gobhi sabzi and 3 rotis"
        )
        assertEquals(listOf("Poha", "Roti / chapati", "Baingan sabzi", "Dal (toor / arhar)", "Rice (cooked)", "Gobhi sabzi", "Roti / chapati"),
            items.map { it.food?.name })
        assertEquals(listOf(0, 1, 1, 1, 1, 2, 2), items.map { it.meal })
        assertEquals(350.0, items[0].grams, 0.01)          // big bowl
        assertEquals(76.0, items[1].grams, 0.01)           // 2 x 38 g
        assertEquals(114.0, items[6].grams, 0.01)          // 3 rotis
    }

    @Test fun amountsAfterTheFoodAndGrams() {
        val items = parse("rice 200g, poha one small plate, 2 roti with ghee, half katori dal")
        assertEquals(200.0, items[0].grams, 0.01)
        assertEquals(175.0, items[1].grams, 0.01)          // 0.7 x 250
        assertEquals("Roti with ghee", items[2].food?.name)
        assertEquals(86.0, items[2].grams, 0.01)
        assertEquals(75.0, items[3].grams, 0.01)
    }

    @Test fun typosHindiAndNoCommas() {
        val items = parse("2 chappati baigan bharta ek katori rajma chawal aur ek glass chaas")
        assertEquals(listOf("Roti / chapati", "Baingan bharta", "Rajma", "Rice (cooked)", "Chaas"), items.map { it.food?.name })
        assertEquals(150.0, items[2].grams, 0.01)
    }

    @Test fun unknownWordsAreFlagged() {
        val items = parse("1 bowl of xyzzy curry and a cup of chai")
        assertNull(items[0].food)
        assertNotNull(items[1].food)
    }

    @Test fun moreExamples() {
        parse("morning 2 boiled eggs and 2 slices of brown bread, chai. lunch rajma chawal, salad. evening snack samosa. dinner 2 egg omelette, 1 paratha and curd")
        parse("3 idli with sambar and coconut chutney")
        parse("1.5 bowl khichdi, 1/2 cup curd")
    }
}
