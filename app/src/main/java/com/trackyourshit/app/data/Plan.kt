package com.trackyourshit.app.data

import kotlin.math.max
import kotlin.math.roundToInt

/** Plan maths: maintenance (formula or learned), a deficit or surplus from the chosen pace, macro split. */
object Plan {
    /** kcal in 1 kg of body fat (the usual working figure). */
    const val KCAL_PER_KG = 7700.0

    data class Result(
        val bmr: Double,
        val maintenance: Double,
        val target: Double,
        /** Daily deficit actually planned (after the safety floor). Negative = a surplus, for gaining. */
        val deficit: Double,
        /** The target hit the minimum-intake floor, so the pace is slower than asked. */
        val floored: Boolean,
        val protein: Double,
        val carbs: Double,
        val fat: Double,
        /** Weeks to reach the goal at the planned pace; null if no change is planned. */
        val weeks: Double?,
    )

    /** Gaining faster than this is mostly fat, so the pace is capped when the goal is above current weight. */
    const val MAX_GAIN_PACE = 0.5

    fun bmr(p: Profile, kg: Double) = 10 * kg + 6.25 * p.heightCm - 5 * p.age + if (p.male) 5 else -161

    /** Formula maintenance: Mifflin–St Jeor BMR × activity. */
    fun formulaMaintenance(p: Profile, kg: Double) = bmr(p, kg) * p.activity

    /**
     * @param maintenanceOverride a learned burn (see [Expenditure]); null uses the formula.
     */
    fun compute(p: Profile, currentKg: Double, maintenanceOverride: Double? = null): Result {
        val bmr = bmr(p, currentKg)
        val maintenance = maintenanceOverride ?: (bmr * p.activity)
        val goal = p.goalWeightKg ?: currentKg
        val toLose = (currentKg - goal).coerceAtLeast(0.0)
        val toGain = (goal - currentKg).coerceAtLeast(0.0)
        val gainPace = minOf(p.paceKg, MAX_GAIN_PACE)
        val floor = if (p.male) 1500.0 else 1200.0
        val (target, wanted) = when {
            toLose > 0 -> {
                val wanted = p.paceKg * KCAL_PER_KG / 7
                max(maintenance - wanted, minOf(floor, maintenance)) to wanted
            }
            toGain > 0 -> (maintenance + gainPace * KCAL_PER_KG / 7) to -(gainPace * KCAL_PER_KG / 7)
            else -> maintenance to 0.0
        }
        val deficit = maintenance - target
        val refKg = if (toLose > 0) goal else currentKg
        val protein = (1.8 * refKg).roundToInt().toDouble()
        val fat = (target * 0.25 / 9).roundToInt().toDouble()
        val carbs = ((target - protein * 4 - fat * 9) / 4).coerceAtLeast(0.0).roundToInt().toDouble()
        val weeks = when {
            toLose > 0 && deficit > 0 -> toLose * KCAL_PER_KG / (deficit * 7)
            toGain > 0 && deficit < 0 -> toGain * KCAL_PER_KG / (-deficit * 7)
            else -> null
        }
        return Result(bmr, maintenance, target.roundToInt().toDouble(), deficit, toLose > 0 && deficit < wanted - 1,
            protein, carbs, fat, weeks)
    }

    data class Cardio(val name: String, val detail: String, val met: Double)

    /** MET values from the 2011 Compendium of Physical Activities. */
    val CARDIO = listOf(
        Cardio("Brisk walk", "about 5.5 km/h on flat ground", 4.3),
        Cardio("Incline treadmill walk", "about 5 km/h at 8–12% incline", 8.0),
        Cardio("Exercise bike", "moderate effort", 7.0),
        Cardio("Cross-trainer", "elliptical, moderate effort", 5.0),
        Cardio("Easy jog", "about 8 km/h", 8.3),
        Cardio("Stair climber", "steady pace", 9.0),
        Cardio("Skipping rope", "moderate pace", 11.8),
        Cardio("Swimming laps", "freestyle, easy to moderate", 5.8),
    )

    /** Minutes of [c] to burn [kcal] beyond resting (MET − 1, since resting burn is already counted). */
    fun minutesFor(c: Cardio, kcal: Double, kg: Double) = kcal / ((c.met - 1) * 3.5 * kg / 200)
}
