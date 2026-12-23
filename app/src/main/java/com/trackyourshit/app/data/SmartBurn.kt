package com.trackyourshit.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads what [Expenditure] needs from the database and the plan, and applies a weekly check-in. */
object SmartBurn {
    /** How often the Diary offers to update the target. */
    const val CHECKIN_DAYS = 7

    data class Snapshot(val estimate: Expenditure.Estimate, val latestKg: Double)

    /** Null until there is a weigh-in to work from. */
    suspend fun load(asOf: Long, profile: Profile = Graph.prefs.profile.value): Snapshot? = withContext(Dispatchers.IO) {
        val db = Graph.db
        val weights = db.weights().allOnce()
        val latest = weights.maxByOrNull { it.day } ?: return@withContext null
        val from = asOf - Expenditure.WINDOW - 1
        val intake = db.log().kcalByDay(from, asOf).associate { it.day to it.kcal }
        val formula = Plan.formulaMaintenance(profile, latest.kg)
        Snapshot(Expenditure.estimate(asOf, weights.filter { it.day >= from }, intake, formula), latest.kg)
    }

    /** What a check-in would set: the burn (moved at most one step) and the plan built on it. */
    fun proposal(s: Snapshot, profile: Profile): Pair<Double, Plan.Result> {
        val burn = Expenditure.nextBurn(profile.maintenanceKcal, s.estimate.kcal)
        return burn to Plan.compute(profile, s.latestKg, burn)
    }

    fun apply(day: Long, burn: Double, plan: Plan.Result) {
        val prefs = Graph.prefs
        prefs.saveProfile(prefs.profile.value.copy(maintenanceKcal = burn))
        prefs.saveGoals(prefs.goals.value.copy(kcal = plan.target, protein = plan.protein, carbs = plan.carbs, fat = plan.fat))
        prefs.setLastCheckin(day)
    }
}
