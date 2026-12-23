package com.trackyourshit.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Nutrient amounts. In a [Food] these are per 100 g; in a [LogEntry] they are the eaten amount. */
data class Nutrients(
    val kcal: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    val fiber: Double = 0.0,
    val sugar: Double = 0.0,
    val sodiumMg: Double = 0.0,
) {
    operator fun plus(o: Nutrients) = Nutrients(
        kcal + o.kcal, protein + o.protein, carbs + o.carbs, fat + o.fat,
        fiber + o.fiber, sugar + o.sugar, sodiumMg + o.sodiumMg,
    )

    operator fun times(f: Double) = Nutrients(
        kcal * f, protein * f, carbs * f, fat * f, fiber * f, sugar * f, sodiumMg * f,
    )

    /** Treating this as per-100 g values, the amount in [grams]. */
    fun forGrams(grams: Double) = this * (grams / 100.0)

    /** Energy implied by the macros (Atwater 4/4/9). */
    val kcalFromMacros get() = protein * 4 + carbs * 4 + fat * 9
}

fun Iterable<Nutrients>.total(): Nutrients = fold(Nutrients()) { a, b -> a + b }

object FoodSource {
    const val CUSTOM = "custom"
    const val OFF = "off"
    const val BUILTIN = "builtin"
    const val RECIPE = "recipe"
    /** Home-style Indian dishes from the built-in food book. */
    const val DISH = "dish"
    /** A one-off estimate from a photo; never stored in the foods table. */
    const val AI = "ai"
}

@Entity(tableName = "foods", indices = [Index("barcode"), Index("name")])
data class Food(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String? = null,
    val barcode: String? = null,
    val source: String = FoodSource.CUSTOM,
    /** Always per 100 g (or 100 ml). */
    @Embedded val per100: Nutrients = Nutrients(),
    val servingG: Double? = null,
    val servingLabel: String? = null,
    /** Recipes: net weight of the finished dish. */
    val cookedWeightG: Double? = null,
    /** Recipes: weight of the pot/container, remembered for next time. */
    val potWeightG: Double? = null,
    val archived: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    /** Other names this food is typed as, comma-separated ("chapati, phulka"). */
    val aliases: String? = null,
    /** Weight of one piece for countable foods (one roti, one idli). */
    val pieceG: Double? = null,
)

fun Food.isRecipe() = source == FoodSource.RECIPE

@Entity(tableName = "recipe_items", indices = [Index("recipeId")])
data class RecipeItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val foodId: Long,
    val grams: Double,
)

/** A diary line. Nutrients are snapshotted so editing a food later never rewrites history. */
@Entity(tableName = "log", indices = [Index("day")])
data class LogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** LocalDate.toEpochDay() */
    val day: Long,
    val meal: Int,
    val name: String,
    val foodId: Long? = null,
    val grams: Double? = null,
    @Embedded val n: Nutrients,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "weights")
data class WeightEntry(
    @PrimaryKey val day: Long,
    val kg: Double,
)

data class DayTotal(
    val day: Long,
    @Embedded val n: Nutrients,
)

data class DayKcal(val day: Long, val kcal: Double)

val MEALS = listOf("Breakfast", "Lunch", "Dinner", "Snacks")
