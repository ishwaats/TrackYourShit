package com.trackyourshit.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Minimal client for the free Open Food Facts database (https://world.openfoodfacts.org). */
object OpenFoodFacts {
    private const val UA = "TrackYourShit/1.0 (personal Android app)"
    private const val FIELDS =
        "code,product_name,product_name_en,brands,nutriments,serving_quantity,serving_size"

    suspend fun product(barcode: String): Food? = withContext(Dispatchers.IO) {
        val code = URLEncoder.encode(barcode.trim(), "UTF-8")
        val json = get("https://world.openfoodfacts.org/api/v2/product/$code?fields=$FIELDS")
        if (json.optInt("status") != 1) return@withContext null
        json.optJSONObject("product")?.let { parse(it, barcode.trim()) }
    }

    suspend fun search(query: String): List<Food> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        // The legacy cgi/search.pl now requires an account; search-a-licious is the public search API.
        val json = get("https://search.openfoodfacts.org/search?q=$q&page_size=40&fields=$FIELDS")
        val arr = json.optJSONArray("hits") ?: return@withContext emptyList()
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let { p -> parse(p, null) } }
    }

    private fun get(url: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 25_000
            c.setRequestProperty("User-Agent", UA)
            c.setRequestProperty("Accept", "application/json")
            val code = c.responseCode
            if (code == 404) return JSONObject("{\"status\":0}")
            if (code !in 200..299) throw IOException("Open Food Facts returned HTTP $code")
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    private fun parse(p: JSONObject, fallbackCode: String?): Food? {
        val n = p.optJSONObject("nutriments") ?: return null
        fun d(k: String): Double? =
            if (n.has(k) && !n.isNull(k)) n.optDouble(k).takeUnless { it.isNaN() } else null

        val kcal = d("energy-kcal_100g") ?: d("energy_100g")?.let { it / 4.184 } ?: return null
        val name = p.optString("product_name").trim()
            .ifBlank { p.optString("product_name_en").trim() }
            .ifBlank { return null }
        // "brands" is a comma string in the product API and an array of tags ("xx:nutella") in search.
        val brandRaw = p.optJSONArray("brands")?.optString(0) ?: p.optString("brands").split(",").firstOrNull()
        val brand = brandRaw?.substringAfter(':')?.trim()?.ifBlank { null }
        val serving = p.optDouble("serving_quantity").takeIf { !it.isNaN() && it > 0 }
        return Food(
            name = name,
            brand = brand,
            barcode = p.optString("code").ifBlank { fallbackCode },
            source = FoodSource.OFF,
            per100 = Nutrients(
                kcal = kcal,
                protein = d("proteins_100g") ?: 0.0,
                carbs = d("carbohydrates_100g") ?: 0.0,
                fat = d("fat_100g") ?: 0.0,
                fiber = d("fiber_100g") ?: 0.0,
                sugar = d("sugars_100g") ?: 0.0,
                // OFF stores sodium in grams; fall back to salt (salt = sodium x 2.5)
                sodiumMg = d("sodium_100g")?.times(1000) ?: d("salt_100g")?.times(400) ?: 0.0,
            ),
            servingG = serving,
            servingLabel = p.optString("serving_size").trim().ifBlank { null },
        )
    }
}
