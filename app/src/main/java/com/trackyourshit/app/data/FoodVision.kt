package com.trackyourshit.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Photo → foods, using Google's Gemini with the user's own API key (free tier at aistudio.google.com).
 * The photo goes straight from the phone to Google; nothing else from the app is sent.
 *
 * The model names each item, estimates grams and typical per-100 g values. The Describe screen then
 * prefers the user's own dish book / recipe numbers when a name matches, so home food stays precise.
 */
object FoodVision {
    data class Guess(
        val name: String,
        val grams: Double,
        val per100: Nutrients,
        val portion: String,
        val confidence: Double,
    )

    data class Result(val items: List<Guess>, val note: String?)

    class VisionException(message: String) : Exception(message)

    private const val BASE = "https://generativelanguage.googleapis.com/v1beta"

    private val PROMPT = """
        You are the food-recognition step of a calorie tracker. Most meals are home-cooked Indian food, but
        recognise anything. List every separate food or drink in the photo.

        For each item:
        - name: the short everyday name an Indian home cook would use ("dal tadka", "chapati", "jeera rice",
          "aloo gobi sabzi", "curd", "boiled egg"). One dish per item; split thali components.
        - grams: your best estimate of the edible weight shown. Use the plate (about 26 cm), katori (about
          150 ml), spoons, hands and cutlery for scale. Count pieces (rotis, idlis, eggs) and multiply.
        - portion: how you sized it, e.g. "2 chapati" or "1 katori, about 150 g".
        - kcal_per_100g, protein_per_100g, carbs_per_100g, fat_per_100g: typical values for that dish cooked
          at home with a normal amount of oil or ghee (raw values for raw foods).
        - confidence: 0 to 1, how sure you are of both the dish and the amount.

        Skip plates, cutlery and garnish under 5 g. If the user's note below conflicts with the photo,
        trust the note (it may say what's hidden, like the oil used). If there is no food, return no items.
        In "note", add one short sentence about what is hard to judge (hidden oil, portion depth), or "".
        Reply with JSON only: {"items":[{...}], "note":"..."}
    """.trimIndent()

    private val SCHEMA = JSONObject(
        """
        {"type":"object","properties":{
          "items":{"type":"array","items":{"type":"object","properties":{
            "name":{"type":"string"},
            "grams":{"type":"number"},
            "portion":{"type":"string"},
            "kcal_per_100g":{"type":"number"},
            "protein_per_100g":{"type":"number"},
            "carbs_per_100g":{"type":"number"},
            "fat_per_100g":{"type":"number"},
            "confidence":{"type":"number"}},
            "required":["name","grams","kcal_per_100g","protein_per_100g","carbs_per_100g","fat_per_100g"]}},
          "note":{"type":"string"}},
         "required":["items"]}
        """.trimIndent()
    )

    /** Downscaled JPEG (long side ≤ 1280 px): plenty for recognition, small enough to send quickly. */
    suspend fun loadJpeg(ctx: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val maxSide = 1280
        val bmp: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
            // ImageDecoder applies the photo's rotation for us.
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { dec, info, _ ->
                val (w, h) = info.size.width to info.size.height
                val scale = maxSide.toDouble() / maxOf(w, h)
                if (scale < 1) dec.setTargetSize((w * scale).toInt(), (h * scale).toInt())
                dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            ctx.contentResolver.openInputStream(uri)!!.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: throw IOException("Couldn't read that picture")
        }
        ByteArrayOutputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }

    suspend fun analyse(jpeg: ByteArray, note: String, key: String, model: String): Result = withContext(Dispatchers.IO) {
        if (key.isBlank()) throw VisionException("Add your Gemini API key in Settings first.")
        val b64 = Base64.encodeToString(jpeg, Base64.NO_WRAP)
        val prompt = PROMPT + if (note.isNotBlank()) "\n\nUser's note: ${note.trim()}" else ""

        // The Interactions API is Google's current endpoint; generateContent is the older one, still supported.
        // Try the new one first and fall back if it rejects the request shape.
        val interaction = JSONObject()
            .put("model", model)
            .put("input", JSONArray()
                .put(JSONObject().put("type", "text").put("text", prompt))
                .put(JSONObject().put("type", "image").put("mime_type", "image/jpeg").put("data", b64)))
            .put("response_format", JSONObject().put("type", "text").put("mime_type", "application/json").put("schema", SCHEMA))
        val first = post("$BASE/interactions", key, interaction)
        val response = if (first.code in setOf(400, 404, 405)) {
            val legacy = JSONObject()
                .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray()
                    .put(JSONObject().put("text", prompt))
                    .put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64))))))
                .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
            post("$BASE/models/$model:generateContent", key, legacy)
        } else first

        val code = response.code
        val msg = response.message()
        when {
            code in 200..299 -> {}
            code in setOf(401, 403) || (code == 400 && msg.contains("API key", ignoreCase = true)) ->
                throw VisionException("Gemini refused the API key. Check it in Settings. $msg")
            code == 400 -> throw VisionException("Gemini didn't accept the request. Check the model name in Settings (now \"$model\"). $msg")
            code == 404 -> throw VisionException("Gemini doesn't know the model \"$model\". Change it in Settings.")
            code == 429 -> throw VisionException("Gemini's free limit is used up for now. Try again in a minute (or tomorrow).")
            else -> throw VisionException("Gemini returned an error (HTTP $code). $msg")
        }
        parseResult(extractText(JSONObject(response.body)))
    }

    private class Http(val code: Int, val body: String) {
        fun message(): String = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }
            .getOrNull()?.take(200).orEmpty()
    }

    private fun post(url: String, key: String, body: JSONObject): Http {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 20_000
            c.readTimeout = 90_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("x-goog-api-key", key)
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            return Http(code, stream?.bufferedReader()?.use { it.readText() } ?: "")
        } catch (e: IOException) {
            throw VisionException("Couldn't reach Gemini. Are you online? (${e.message})")
        } finally {
            c.disconnect()
        }
    }

    /**
     * Turns guesses into diary items. When a guessed name matches one of the user's own foods, recipes or
     * the dish book, that food's numbers are used (they're the user's real recipe); the photo only sets
     * the grams. Otherwise the model's per-100 g estimate is used as a one-off entry.
     */
    fun toItems(result: Result, foods: List<Food>, meal: Int): List<ParsedItem> {
        val parser = MealParser(foods)
        return result.items.map { g ->
            val matched = parser.parse(g.name, meal).singleOrNull()?.food
            val food = matched ?: Food(id = 0, name = g.name.replaceFirstChar { it.uppercase() }, source = FoodSource.AI, per100 = g.per100)
            val sure = if (g.confidence < 0.5) "unsure · " else ""
            ParsedItem(
                meal = meal,
                said = g.name,
                food = food,
                grams = Math.round(g.grams).toDouble(),
                portion = sure + (g.portion.ifBlank { "about ${Math.round(g.grams)} g" }),
                assumed = true,
                fromPhoto = true,
            )
        }
    }

    /** The model's text from either API's response. */
    internal fun extractText(r: JSONObject): String {
        val sb = StringBuilder()
        // Interactions API: steps[type=model_output].content[type=text].text
        r.optJSONArray("steps")?.let { steps ->
            for (i in 0 until steps.length()) {
                val step = steps.optJSONObject(i) ?: continue
                if (step.optString("type") != "model_output") continue
                val content = step.optJSONArray("content") ?: continue
                for (j in 0 until content.length()) {
                    val c = content.optJSONObject(j) ?: continue
                    if (c.optString("type") == "text") sb.append(c.optString("text"))
                }
            }
        }
        // generateContent: candidates[0].content.parts[].text
        if (sb.isEmpty()) r.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")?.let { parts ->
            for (i in 0 until parts.length()) sb.append(parts.optJSONObject(i)?.optString("text").orEmpty())
        }
        // Unknown shape: take the first "text" anywhere that looks like our JSON.
        if (sb.isEmpty()) findJsonText(r)?.let { sb.append(it) }
        if (sb.isEmpty()) throw VisionException("Gemini sent back an empty answer. Try again.")
        return sb.toString()
    }

    private fun findJsonText(v: Any?): String? = when (v) {
        is JSONObject -> {
            val t = v.opt("text")
            if (t is String && t.contains("\"items\"")) t
            else v.keys().asSequence().firstNotNullOfOrNull { findJsonText(v.opt(it)) }
        }
        is JSONArray -> (0 until v.length()).firstNotNullOfOrNull { findJsonText(v.opt(it)) }
        else -> null
    }

    /** Parses the model's JSON, tolerating ```json fences or chatter around it. */
    internal fun parseResult(text: String): Result {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) throw VisionException("Couldn't understand Gemini's answer. Try again.")
        val o = JSONObject(text.substring(start, end + 1))
        val arr = o.optJSONArray("items") ?: JSONArray()
        val items = (0 until arr.length()).mapNotNull { i ->
            val it = arr.optJSONObject(i) ?: return@mapNotNull null
            fun d(k: String) = it.optDouble(k, 0.0).takeUnless { v -> v.isNaN() || v < 0 } ?: 0.0
            val name = it.optString("name").trim().ifBlank { return@mapNotNull null }
            val grams = d("grams").takeIf { g -> g > 0 } ?: return@mapNotNull null
            Guess(
                name = name,
                grams = grams,
                per100 = Nutrients(
                    kcal = d("kcal_per_100g").coerceAtMost(900.0),
                    protein = d("protein_per_100g").coerceAtMost(100.0),
                    carbs = d("carbs_per_100g").coerceAtMost(100.0),
                    fat = d("fat_per_100g").coerceAtMost(100.0),
                ),
                portion = it.optString("portion").trim(),
                confidence = it.optDouble("confidence", 0.5).let { c -> if (c.isNaN()) 0.5 else c.coerceIn(0.0, 1.0) },
            )
        }
        return Result(items, o.optString("note").trim().ifBlank { null })
    }
}
