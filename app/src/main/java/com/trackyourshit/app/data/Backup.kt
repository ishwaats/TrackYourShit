package com.trackyourshit.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Full JSON export/import of everything in the app. */
object Backup {
    private fun Nutrients.json(o: JSONObject) = o.apply {
        put("kcal", kcal); put("protein", protein); put("carbs", carbs); put("fat", fat)
        put("fiber", fiber); put("sugar", sugar); put("sodiumMg", sodiumMg)
    }

    private fun JSONObject.nutrients() = Nutrients(
        optDouble("kcal", 0.0), optDouble("protein", 0.0), optDouble("carbs", 0.0), optDouble("fat", 0.0),
        optDouble("fiber", 0.0), optDouble("sugar", 0.0), optDouble("sodiumMg", 0.0),
    )

    private fun JSONObject.optD(k: String): Double? = if (isNull(k)) null else optDouble(k).takeUnless { it.isNaN() }
    private fun JSONObject.optS(k: String): String? = if (isNull(k)) null else optString(k)

    suspend fun export(ctx: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val db = Graph.db
        val root = JSONObject()
        root.put("app", "TrackYourShit"); root.put("version", 3); root.put("exportedAt", System.currentTimeMillis())
        val g = Graph.prefs.goals.value
        root.put("goals", Nutrients(g.kcal, g.protein, g.carbs, g.fat, g.fiber, g.sugar, g.sodiumMg).json(JSONObject()))
        val p = Graph.prefs.profile.value
        root.put("profile", JSONObject().put("male", p.male).put("age", p.age).put("heightCm", p.heightCm).put("activity", p.activity)
            .put("goalWeightKg", p.goalWeightKg ?: JSONObject.NULL).put("paceKg", p.paceKg).put("maintenanceKcal", p.maintenanceKcal))
        root.put("foods", JSONArray().apply {
            db.foods().all().forEach { f ->
                put(f.per100.json(JSONObject()).apply {
                    put("id", f.id); put("name", f.name); put("brand", f.brand ?: JSONObject.NULL)
                    put("barcode", f.barcode ?: JSONObject.NULL); put("source", f.source)
                    put("servingG", f.servingG ?: JSONObject.NULL); put("servingLabel", f.servingLabel ?: JSONObject.NULL)
                    put("cookedWeightG", f.cookedWeightG ?: JSONObject.NULL); put("potWeightG", f.potWeightG ?: JSONObject.NULL)
                    put("archived", f.archived); put("updatedAt", f.updatedAt)
                    put("aliases", f.aliases ?: JSONObject.NULL); put("pieceG", f.pieceG ?: JSONObject.NULL)
                })
            }
        })
        root.put("recipeItems", JSONArray().apply {
            db.foods().allItems().forEach {
                put(JSONObject().put("id", it.id).put("recipeId", it.recipeId).put("foodId", it.foodId).put("grams", it.grams))
            }
        })
        root.put("log", JSONArray().apply {
            db.log().all().forEach { e ->
                put(e.n.json(JSONObject()).apply {
                    put("id", e.id); put("day", e.day); put("meal", e.meal); put("name", e.name)
                    put("foodId", e.foodId ?: JSONObject.NULL); put("grams", e.grams ?: JSONObject.NULL)
                    put("createdAt", e.createdAt)
                })
            }
        })
        root.put("weights", JSONArray().apply {
            db.weights().allOnce().forEach { put(JSONObject().put("day", it.day).put("kg", it.kg)) }
        })
        root.put("exercises", JSONArray().apply {
            db.gym().allExercises().forEach {
                put(JSONObject().put("id", it.id).put("name", it.name).put("muscle", it.muscle).put("archived", it.archived))
            }
        })
        root.put("workoutSets", JSONArray().apply {
            db.gym().allSets().forEach {
                put(JSONObject().put("id", it.id).put("day", it.day).put("exerciseId", it.exerciseId)
                    .put("weightKg", it.weightKg).put("reps", it.reps).put("note", it.note ?: JSONObject.NULL)
                    .put("createdAt", it.createdAt))
            }
        })
        root.put("cardio", JSONArray().apply {
            db.gym().allCardio().forEach {
                put(JSONObject().put("id", it.id).put("day", it.day).put("activity", it.activity).put("minutes", it.minutes)
                    .put("distanceKm", it.distanceKm ?: JSONObject.NULL).put("kcal", it.kcal)
                    .put("note", it.note ?: JSONObject.NULL).put("createdAt", it.createdAt))
            }
        })
        ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(root.toString(1).toByteArray()) }
    }

    /** Replaces ALL data with the backup's contents. Returns a short summary. */
    suspend fun import(ctx: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val text = ctx.contentResolver.openInputStream(uri)!!.use { it.bufferedReader().readText() }
        val root = JSONObject(text)
        require(root.optString("app") == "TrackYourShit") { "Not a TrackYourShit backup file" }

        fun JSONArray.objs() = (0 until length()).map { getJSONObject(it) }
        val foods = root.getJSONArray("foods").objs().map { o ->
            Food(
                id = o.getLong("id"), name = o.getString("name"), brand = o.optS("brand"), barcode = o.optS("barcode"),
                source = o.getString("source"), per100 = o.nutrients(), servingG = o.optD("servingG"),
                servingLabel = o.optS("servingLabel"), cookedWeightG = o.optD("cookedWeightG"),
                potWeightG = o.optD("potWeightG"), archived = o.optBoolean("archived"), updatedAt = o.optLong("updatedAt"),
                aliases = if (o.has("aliases")) o.optS("aliases") else null,
                pieceG = if (o.has("pieceG")) o.optD("pieceG") else null,
            )
        }
        val items = root.getJSONArray("recipeItems").objs().map {
            RecipeItem(it.getLong("id"), it.getLong("recipeId"), it.getLong("foodId"), it.getDouble("grams"))
        }
        val log = root.getJSONArray("log").objs().map { o ->
            LogEntry(
                id = o.getLong("id"), day = o.getLong("day"), meal = o.getInt("meal"), name = o.getString("name"),
                foodId = if (o.isNull("foodId")) null else o.getLong("foodId"), grams = o.optD("grams"),
                n = o.nutrients(), createdAt = o.optLong("createdAt"),
            )
        }
        val weights = root.getJSONArray("weights").objs().map { WeightEntry(it.getLong("day"), it.getDouble("kg")) }

        // Gym data exists from backup version 2; older files leave the gym log as it is.
        val exercises = root.optJSONArray("exercises")?.objs()?.map {
            Exercise(it.getLong("id"), it.getString("name"), it.optString("muscle"), it.optBoolean("archived"))
        }
        val sets = root.optJSONArray("workoutSets")?.objs()?.map {
            WorkoutSet(
                id = it.getLong("id"), day = it.getLong("day"), exerciseId = it.getLong("exerciseId"),
                weightKg = it.getDouble("weightKg"), reps = it.getInt("reps"), note = it.optS("note"),
                createdAt = it.optLong("createdAt"),
            )
        }

        // Cardio exists from backup version 3.
        val cardio = root.optJSONArray("cardio")?.objs()?.map {
            CardioSession(
                id = it.getLong("id"), day = it.getLong("day"), activity = it.getString("activity"),
                minutes = it.getDouble("minutes"), distanceKm = it.optD("distanceKm"), kcal = it.getDouble("kcal"),
                note = it.optS("note"), createdAt = it.optLong("createdAt"),
            )
        }

        val db = Graph.db
        db.withTransaction {
            if (cardio != null) { db.gym().clearCardio(); db.gym().insertCardios(cardio) }
            if (exercises != null && sets != null) {
                db.gym().clearSets(); db.gym().clearExercises()
                db.gym().insertExercises(exercises); db.gym().insertSets(sets)
            }
            db.foods().clearAllItems(); db.foods().clear(); db.log().clear(); db.weights().clear()
            db.foods().insertAll(foods); db.foods().insertItems(items)
            db.log().insertAll(log); db.weights().insertAll(weights)
        }
        root.optJSONObject("goals")?.nutrients()?.let {
            Graph.prefs.saveGoals(Goals(it.kcal, it.protein, it.carbs, it.fat, it.fiber, it.sugar, it.sodiumMg))
        }
        root.optJSONObject("profile")?.let {
            Graph.prefs.saveProfile(Profile(
                it.optBoolean("male", true), it.optInt("age", 25), it.optDouble("heightCm", 170.0), it.optDouble("activity", 1.2),
                it.optD("goalWeightKg"), it.optDouble("paceKg", 0.5), it.optDouble("maintenanceKcal", 0.0),
            ))
        }
        "Restored ${foods.size} foods, ${log.size} diary entries, ${weights.size} weigh-ins" +
            (sets?.let { ", ${it.size} gym sets" } ?: "") + (cardio?.let { ", ${it.size} cardio sessions" } ?: "")
    }
}
