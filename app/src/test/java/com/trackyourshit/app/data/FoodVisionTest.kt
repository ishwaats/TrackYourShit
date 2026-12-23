package com.trackyourshit.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodVisionTest {
    private val answer = """```json
        {"items":[
          {"name":"chapati","grams":80,"portion":"2 chapati","kcal_per_100g":290,"protein_per_100g":9,"carbs_per_100g":50,"fat_per_100g":7,"confidence":0.9},
          {"name":"paneer tikka masala","grams":180,"portion":"1 katori","kcal_per_100g":210,"protein_per_100g":9,"carbs_per_100g":8,"fat_per_100g":16,"confidence":0.4},
          {"name":"","grams":10},
          {"name":"water","grams":0}
        ],"note":"Oil is hard to judge."}
        ```"""

    @Test fun parsesAndDropsJunk() {
        val r = FoodVision.parseResult(answer)
        assertEquals(2, r.items.size)
        assertEquals(80.0, r.items[0].grams, 0.01)
        assertEquals(290.0, r.items[0].per100.kcal, 0.01)
        assertEquals("Oil is hard to judge.", r.note)
    }

    @Test fun readsBothApiShapes() {
        val interactions = JSONObject("""{"steps":[{"type":"user_input"},{"type":"model_output","content":[{"type":"text","text":"{\"items\":[]}"}]}]}""")
        assertEquals("{\"items\":[]}", FoodVision.extractText(interactions))
        val legacy = JSONObject("""{"candidates":[{"content":{"parts":[{"text":"{\"items\":[]}"}]}}]}""")
        assertEquals("{\"items\":[]}", FoodVision.extractText(legacy))
        val other = JSONObject("""{"outputs":[{"type":"text","text":"{\"items\":[]}"}]}""")
        assertEquals("{\"items\":[]}", FoodVision.extractText(other))
    }

    @Test fun prefersYourOwnFoodsWhenTheNameMatches() {
        val items = FoodVision.toItems(FoodVision.parseResult(answer), BuiltInFoods.all + DishBook.all, meal = 1)
        val roti = items[0]
        assertTrue("chapati should match the dish book", roti.food!!.source == FoodSource.DISH)
        assertEquals(80.0, roti.grams, 0.01)
        assertTrue(roti.fromPhoto)
        items.forEach { println("${it.said} -> ${it.food?.name} (${it.food?.source}) ${it.grams} g, ${it.n.kcal} kcal, ${it.portion}") }
    }
}
