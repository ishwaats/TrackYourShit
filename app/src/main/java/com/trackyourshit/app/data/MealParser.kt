package com.trackyourshit.app.data

import java.util.Locale

/** One thing the user said they ate, resolved to a food and a weight (or not recognised). */
data class ParsedItem(
    val meal: Int,
    /** The words it came from, e.g. "2 chapati". */
    val said: String,
    val food: Food?,
    val grams: Double,
    /** Human description of the portion, e.g. "1 big bowl ≈ 350 g". */
    val portion: String,
    /** True when no amount was given and the usual portion was assumed. */
    val assumed: Boolean,
    /** Came from a food photo rather than typed words. */
    val fromPhoto: Boolean = false,
) {
    val n: Nutrients get() = food?.per100?.forGrams(grams) ?: Nutrients()
}

/**
 * Turns "breakfast a big bowl of poha, lunch 2 chapati, baingan sabzi and dal chawal" into items.
 * Entirely offline: matches against the dish book plus the user's own foods and recipes.
 */
class MealParser(foods: List<Food>) {

    private data class Unit(val key: String, val grams: Double?)   // grams == null: piece / serving

    private val index = HashMap<String, Food>()
    private var maxWords = 1

    init {
        // Later sources win: basics < dishes < packaged (aliases only) < the user's own foods and recipes.
        val order = listOf(FoodSource.BUILTIN, FoodSource.DISH, FoodSource.OFF, FoodSource.CUSTOM, FoodSource.RECIPE)
        for (src in order) for (f in foods.filter { it.source == src && !it.archived }) {
            val names = mutableListOf<String>()
            f.aliases?.split(',')?.let(names::addAll)
            when (src) {
                FoodSource.OFF -> {}
                FoodSource.BUILTIN -> {
                    val plain = f.name.replace(Regex("\\(.*?\\)"), "")
                    names += plain
                    names += plain.substringBefore(',')
                }
                else -> names += f.name.replace(Regex("[()/]"), " ")
            }
            for (n in names) {
                val key = normPhrase(n)
                if (key.isBlank()) continue
                index[key] = f
                maxWords = maxOf(maxWords, key.split(' ').size)
            }
        }
    }

    fun parse(text: String, defaultMeal: Int): List<ParsedItem> {
        val out = mutableListOf<ParsedItem>()
        for ((meal, chunk) in splitMeals(text, defaultMeal)) parseChunk(chunk, meal, out)
        return out
    }

    // ---------------- meals ----------------

    private fun splitMeals(text: String, defaultMeal: Int): List<Pair<Int, String>> {
        val lower = text.lowercase(Locale.ROOT)
        val hits = MEAL_WORDS.flatMap { (word, meal) ->
            Regex("\\b$word\\b").findAll(lower).map { Triple(it.range.first, it.range.last + 1, meal) }.toList()
        }.sortedBy { it.first }
        // Drop overlaps ("evening snack": keep the first, longer phrases are listed first)
        val kept = mutableListOf<Triple<Int, Int, Int>>()
        for (h in hits) if (kept.none { h.first < it.second && it.first < h.second }) kept += h
        kept.sortBy { it.first }
        if (kept.isEmpty()) return listOf(defaultMeal to lower)
        val res = mutableListOf<Pair<Int, String>>()
        if (kept.first().first > 0) res += defaultMeal to lower.substring(0, kept.first().first)
        kept.forEachIndexed { i, h ->
            val end = if (i + 1 < kept.size) kept[i + 1].first else lower.length
            res += h.third to lower.substring(h.second, end)
        }
        return res
    }

    // ---------------- items ----------------

    private sealed interface Tok {
        data class Word(val w: String, val raw: String) : Tok
        data object Break : Tok
    }

    private fun tokenize(s: String): List<Tok> {
        val spaced = s.replace("½", " 0.5 ").replace("¼", " 0.25 ")
            .replace(Regex("(\\d),(\\d)"), "$1.$2")
            .replace(Regex("(?<!\\d)\\.|\\.(?!\\d)"), " , ")
            .replace(Regex("[,;!?\\n&+]"), " , ")
            .replace(Regex("[^a-z0-9.,/ ]"), " ")
            .replace(Regex("(\\d)([a-z])"), "$1 $2")      // "200g" -> "200 g", "2x" -> "2 x"
        val toks = mutableListOf<Tok>()
        for (w in spaced.split(Regex("\\s+")).filter { it.isNotEmpty() }) {
            if (w == "," || w in BREAK_WORDS) toks += Tok.Break else toks += Tok.Word(norm(w), w)
        }
        return toks
    }

    private fun parseChunk(chunk: String, meal: Int, out: MutableList<ParsedItem>) {
        val toks = tokenize(chunk)
        var qty: Double? = null
        var qtyWord: String? = null
        var size = 1.0
        var sizeWord: String? = null
        var unit: Unit? = null
        var grams: Double? = null
        val unknown = mutableListOf<String>()
        val segmentItems = mutableListOf<Int>()   // indexes in out for the current comma-segment
        val itemHadMods = HashMap<Int, Boolean>()

        fun hasMods() = qty != null || sizeWord != null || unit != null || grams != null
        fun reset() { qty = null; qtyWord = null; size = 1.0; sizeWord = null; unit = null; grams = null }

        fun emit(food: Food?, said: String) {
            val p = portion(food, qty, qtyWord, size, sizeWord, unit, grams)
            out += ParsedItem(meal, said.trim(), food, p.first, p.second, p.third)
            itemHadMods[out.lastIndex] = hasMods()
            segmentItems += out.lastIndex
            reset()
        }

        fun modsText(): String = listOfNotNull(qtyWord, sizeWord, unit?.key, grams?.let { "${fmt(it)} g" }).joinToString(" ")

        fun flushUnknown() {
            if (unknown.isEmpty()) return
            emit(null, (modsText() + " " + unknown.joinToString(" ")).trim())
            unknown.clear()
        }

        fun endSegment() {
            flushUnknown()
            // "rice 200g", "poha one big bowl": amounts after the food belong to it.
            val last = segmentItems.lastOrNull()
            if (hasMods() && last != null && itemHadMods[last] == false && out[last].food != null) {
                val f = out[last].food
                val p = portion(f, qty, qtyWord, size, sizeWord, unit, grams)
                out[last] = out[last].copy(grams = p.first, portion = p.second, assumed = p.third,
                    said = (out[last].said + " " + modsText()).trim())
            }
            reset()
            segmentItems.clear()
        }

        var i = 0
        while (i < toks.size) {
            val t = toks[i]
            if (t is Tok.Break) { endSegment(); i++; continue }
            t as Tok.Word
            // 1. a food? (longest phrase first)
            val m = matchAt(toks, i)
            if (m != null) {
                flushUnknown()
                val said = (modsText() + " " + (i until i + m.second).joinToString(" ") { (toks[it] as Tok.Word).raw }).trim()
                emit(m.first, said)
                i += m.second
                continue
            }
            val w = t.w
            // 2. an amount?
            val num = number(w)
            when {
                num != null && i + 1 < toks.size && (toks[i + 1] as? Tok.Word)?.w in GRAM_UNITS -> {
                    flushUnknown()
                    val u = (toks[i + 1] as Tok.Word).w
                    grams = num * (if (u == "kg") 1000.0 else 1.0)
                    i += 2; continue
                }
                num != null -> { flushUnknown(); qty = num; qtyWord = t.raw }
                w in SIZES -> { flushUnknown(); size = SIZES.getValue(w); sizeWord = t.raw }
                w in UNITS -> { flushUnknown(); unit = UNITS.getValue(w) }
                w in FILLER -> {}
                w == "x" -> {}
                else -> unknown += t.raw
            }
            i++
        }
        endSegment()
    }

    /**
     * Longest known food phrase starting at [i]; returns the food and how many words it used.
     * Exact names always win (so "dal chawal" is dal + rice, not a near-miss like "dahi chawal");
     * spelling-tolerant matching is only tried when nothing matches exactly.
     */
    private fun matchAt(toks: List<Tok>, i: Int): Pair<Food, Int>? {
        fun phraseOf(n: Int): List<Tok.Word>? {
            if (i + n > toks.size) return null
            val words = (i until i + n).map { toks[it] as? Tok.Word ?: return null }
            return words
        }
        for (n in maxWords downTo 1) {
            val words = phraseOf(n) ?: continue
            index[words.joinToString(" ") { it.w }]?.let { return it to n }
        }
        for (n in maxWords downTo 1) {
            val words = phraseOf(n) ?: continue
            // Only fuzzy-match real words: never let "of poha" or "2 roti" drift onto something else.
            if (words.any { it.w in FILLER || it.w in UNITS || it.w in SIZES || number(it.w) != null }) continue
            fuzzy(words.joinToString(" ") { it.w }, n)?.let { return it to n }
        }
        return null
    }

    private fun fuzzy(phrase: String, words: Int): Food? {
        if (phrase.length < 4) return null
        var best: Food? = null
        var bestScore = 0.0
        for ((k, f) in index) {
            if (k.count { it == ' ' } + 1 != words) continue
            if (kotlin.math.abs(k.length - phrase.length) > 2) continue
            val d = levenshtein(k, phrase)
            val score = 1.0 - d.toDouble() / maxOf(k.length, phrase.length)
            if (score > bestScore) { bestScore = score; best = f }
        }
        return if (bestScore >= 0.8) best else null
    }

    // ---------------- portions ----------------

    /** Returns grams, a description, and whether the amount was assumed. */
    private fun portion(
        food: Food?, qty: Double?, qtyWord: String?, size: Double, sizeWord: String?, unit: Unit?, grams: Double?,
    ): Triple<Double, String, Boolean> {
        val q = qty ?: 1.0
        val qs = qtyText(q)
        val sz = sizeWord?.let { "$it " } ?: ""
        if (grams != null) return Triple(grams, "${fmt(grams)} g", false)
        if (food == null) return Triple(0.0, "", true)
        val name = food.servingLabel?.let { if (it.startsWith("1 ")) it.removePrefix("1 ") else "serving" }
        if (unit != null) {
            if (unit.grams == null) {
                val per = if (unit.key == "piece") (food.pieceG ?: food.servingG ?: 100.0) else (food.servingG ?: 100.0)
                val g = q * size * per
                val label = if (unit.key == "piece") (food.servingLabel?.takeIf { food.pieceG != null }?.removePrefix("1 ") ?: "piece") else "serving"
                return Triple(g, "$qs $sz$label ≈ ${fmt(g)} g", false)
            }
            // The dish's own calibrated unit beats the generic one ("1 bowl" of rice is 180 g, not 250 g).
            val per = if (name != null && name == unit.key && food.servingG != null) food.servingG else unit.grams
            val g = q * size * per
            return Triple(g, "$qs $sz${unit.key} ≈ ${fmt(g)} g", false)
        }
        food.pieceG?.let { pg ->
            val g = q * size * pg
            return Triple(g, "$qs $sz${name ?: "piece"} ≈ ${fmt(g)} g", qty == null)
        }
        food.servingG?.let { sg ->
            val g = q * size * sg
            return Triple(g, "$qs $sz${name ?: "serving"} ≈ ${fmt(g)} g", true)
        }
        val per = basicDefault(food)
        val g = q * size * per
        val what = if (per == 150.0) "$qs ${sz}katori ≈ ${fmt(g)} g" else "${fmt(g)} g"
        return Triple(g, what, true)
    }

    private fun basicDefault(f: Food): Double {
        val n = f.name.lowercase(Locale.ROOT)
        return when {
            n.startsWith("salt") -> 1.0
            n.startsWith("sugar") -> 5.0
            n.startsWith("honey") -> 7.0
            f.per100.kcal > 700 -> 5.0                       // ghee, oil, butter: a teaspoon
            f.per100.kcal > 500 -> 30.0                      // nuts: a handful
            f.source == FoodSource.RECIPE || f.source == FoodSource.CUSTOM -> 150.0   // home dish: a katori
            else -> 100.0
        }
    }

    companion object {
        private val MEAL_WORDS = listOf(
            "evening snacks?" to 3, "evening tea" to 3,
            "breakfast" to 0, "nashta" to 0, "nasta" to 0, "morning" to 0, "subah" to 0,
            "lunch" to 1, "noon" to 1, "afternoon" to 1, "dopahar" to 1, "dophar" to 1,
            "dinner" to 2, "night" to 2, "raat" to 2, "supper" to 2,
            "snacks?" to 3, "evening" to 3, "shaam" to 3,
        )

        private val BREAK_WORDS = setOf("and", "aur", "then", "plus", "also", "n")

        private val FILLER = setOf(
            "i", "had", "have", "has", "ate", "eat", "eaten", "eating", "took", "take", "taken", "drank", "drink",
            "just", "only", "some", "of", "filled", "fill", "full", "the", "my", "for", "in", "at", "on", "around",
            "about", "approx", "approximately", "roughly", "was", "were", "is", "today", "me", "we", "it", "that",
            "this", "there", "ka", "ki", "ke", "wala", "wali", "maine", "khaya", "khayi", "liya", "li", "tha",
            "thi", "ate", "something", "like", "nearly", "almost", "more", "time", "after", "before", "early",
            "late", "lot", "lots", "bit", "sort", "kind", "homemade", "home", "made", "cooked", "fresh", "hot",
            "to", "from", "by", "as", "so", "very", "really", "too", "pretty", "quite", "fairly", "with", "along",
        )

        private val NUMBER_WORDS = mapOf(
            "a" to 1.0, "an" to 1.0, "one" to 1.0, "ek" to 1.0, "single" to 1.0, "two" to 2.0, "couple" to 2.0,
            "pair" to 2.0, "three" to 3.0, "teen" to 3.0, "few" to 3.0, "four" to 4.0, "char" to 4.0,
            "five" to 5.0, "paanch" to 5.0, "six" to 6.0, "seven" to 7.0, "eight" to 8.0, "nine" to 9.0,
            "ten" to 10.0, "eleven" to 11.0, "twelve" to 12.0, "dozen" to 12.0, "half" to 0.5, "aadha" to 0.5,
            "adha" to 0.5, "quarter" to 0.25, "double" to 2.0, "dedh" to 1.5, "dhai" to 2.5,
        )

        private val SIZES = mapOf(
            "small" to 0.7, "chhota" to 0.7, "chota" to 0.7, "little" to 0.7, "thoda" to 0.7, "thodi" to 0.7,
            "medium" to 1.0, "regular" to 1.0, "normal" to 1.0,
            "big" to 1.4, "large" to 1.4, "bada" to 1.4, "badi" to 1.4, "heaped" to 1.3, "heaping" to 1.3,
            "huge" to 1.7, "giant" to 1.7, "extra" to 1.3,
        )

        private val UNITS = mapOf(
            "katori" to Unit("katori", 150.0), "katoris" to Unit("katori", 150.0),
            "bowl" to Unit("bowl", 250.0), "katora" to Unit("bowl", 250.0),
            "plate" to Unit("plate", 250.0), "thali" to Unit("plate", 250.0),
            "glass" to Unit("glass", 250.0), "glasse" to Unit("glass", 250.0),
            "cup" to Unit("cup", 150.0), "mug" to Unit("mug", 250.0),
            "spoon" to Unit("spoon", 15.0), "tablespoon" to Unit("spoon", 15.0), "tbsp" to Unit("spoon", 15.0),
            "chamach" to Unit("spoon", 15.0), "teaspoon" to Unit("teaspoon", 5.0), "tsp" to Unit("teaspoon", 5.0),
            "handful" to Unit("handful", 30.0), "mutthi" to Unit("handful", 30.0),
            "scoop" to Unit("scoop", 70.0), "ladle" to Unit("ladle", 100.0), "karchi" to Unit("ladle", 100.0),
            "piece" to Unit("piece", null), "pc" to Unit("piece", null), "pcs" to Unit("piece", null),
            "no" to Unit("piece", null), "nos" to Unit("piece", null), "slice" to Unit("piece", null),
            "packet" to Unit("piece", null), "pack" to Unit("piece", null),
            "serving" to Unit("serving", null), "portion" to Unit("serving", null), "helping" to Unit("serving", null),
        )

        private val GRAM_UNITS = setOf("g", "gm", "gms", "gram", "grams", "gr", "ml", "kg")

        /** Lower-case, drop plural endings so "rotis", "chapatis", "mangoes" match. */
        fun norm(w: String): String {
            val s = w.lowercase(Locale.ROOT)
            return when {
                s.length > 4 && s.endsWith("oes") -> s.dropLast(2)
                s.length > 4 && s.endsWith("ies") -> s.dropLast(3) + "y"
                s.length > 4 && (s.endsWith("ches") || s.endsWith("shes") || s.endsWith("sses")) -> s.dropLast(2)
                s.length > 3 && s.endsWith("s") && !s.endsWith("ss") && !s.endsWith("us") -> s.dropLast(1)
                else -> s
            }
        }

        fun normPhrase(p: String) =
            p.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9 ]"), " ").split(Regex("\\s+"))
                .filter { it.isNotBlank() }.joinToString(" ") { norm(it) }

        private fun number(w: String): Double? {
            NUMBER_WORDS[w]?.let { return it }
            if (w.contains('/')) {
                val (a, b) = w.split('/', limit = 2)
                val x = a.toDoubleOrNull(); val y = b.toDoubleOrNull()
                return if (x != null && y != null && y != 0.0) x / y else null
            }
            return w.toDoubleOrNull()
        }

        private fun qtyText(q: Double) = when (q) {
            0.5 -> "½"
            0.25 -> "¼"
            1.5 -> "1½"
            else -> fmt(q)
        }

        private fun fmt(d: Double): String =
            if (d == Math.floor(d)) d.toLong().toString() else String.format(Locale.US, "%.1f", d)

        private fun levenshtein(a: String, b: String): Int {
            val dp = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                var prev = dp[0]; dp[0] = i
                for (j in 1..b.length) {
                    val tmp = dp[j]
                    dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                    prev = tmp
                }
            }
            return dp[b.length]
        }

        /** Meal to file un-labelled food under, by time of day. */
        fun mealForHour(h: Int) = when (h) {
            in 4..10 -> 0
            in 11..15 -> 1
            in 16..18 -> 3
            else -> 2
        }
    }
}
