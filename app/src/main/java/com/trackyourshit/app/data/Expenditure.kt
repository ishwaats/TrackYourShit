package com.trackyourshit.app.data

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * "Smart burn": how many calories you actually burn, learned from your own data, the way MacroFactor does it.
 *
 * Energy balance says: calories eaten − calories burned = change in stored energy. We know what you ate (the
 * diary) and we can see stored energy change (the weight trend × 7700 kcal per kg), so we can solve for what
 * you burned. That number already includes your workouts, cardio, steps and any metabolic slow-down, so it
 * beats any formula once there are a few weeks of data.
 *
 * Steps:
 * 1. Look at the last [WINDOW] days.
 * 2. Weight trend: a straight line fitted through every weigh-in in the window (least squares). Its slope is
 *    the real rate of change; daily water swings average out, and missed weigh-ins don't matter.
 * 3. Intake: the average of logged days. Unlogged days are skipped (not counted as zero), and days far
 *    below your burn are treated as half-logged and skipped too, since forgetting to log is the usual error.
 * 4. Data estimate = average intake − slope × 7700.
 * 5. Blend it with the formula (Mifflin–St Jeor × activity) by how reliable each is: the formula is
 *    typically off by about ±250 kcal; the data's uncertainty comes from how noisy your weigh-ins and
 *    intake are. Few weigh-ins or noisy ones → leans on the formula. Weeks of steady data → leans on you.
 *
 * Pure Kotlin with no Android code, so it is unit-tested (see ExpenditureTest).
 */
object Expenditure {
    /** Days of history used. Four weeks is long enough to see through water weight, short enough to adapt. */
    const val WINDOW = 28
    /** How far off the formula usually is for one person (1 SD, kcal/day). */
    const val FORMULA_SD = 250.0
    /** Floor on day-to-day weigh-in noise (kg), so three lucky weigh-ins can't look perfectly precise. */
    private const val MIN_NOISE_KG = 0.35
    /** A logged day under this share of your burn is probably half-logged. */
    const val PARTIAL_SHARE = 0.5

    enum class Status { NEEDS_DATA, LEARNING, CONFIDENT }

    data class Estimate(
        /** Best estimate of daily burn (kcal). */
        val kcal: Double,
        /** What the formula alone says. */
        val formulaKcal: Double,
        /** What your data alone says; null when there isn't enough. */
        val dataKcal: Double?,
        /** 0..1: how much of [kcal] comes from your data rather than the formula. */
        val confidence: Double,
        /** Trend line's weekly change (kg/week, negative = losing). */
        val weeklyChangeKg: Double?,
        /** Average intake over logged days in the window. */
        val avgIntake: Double?,
        val loggedDays: Int,
        val skippedPartialDays: Int,
        val weighIns: Int,
        val windowDays: Int,
        val status: Status,
    )

    /**
     * @param asOf today (epoch day). Today's intake is ignored (the day isn't over); today's weigh-in counts.
     * @param weights every weigh-in (any order).
     * @param intake kcal eaten per epoch day; missing or 0 = not logged.
     * @param formulaKcal maintenance from the formula, the starting point.
     */
    fun estimate(asOf: Long, weights: List<WeightEntry>, intake: Map<Long, Double>, formulaKcal: Double): Estimate {
        val end = asOf - 1
        val firstData = listOfNotNull(
            weights.minOfOrNull { it.day },
            intake.filterValues { it > 0 }.keys.minOrNull(),
        ).maxOrNull() ?: asOf
        val start = maxOf(end - WINDOW + 1, firstData)
        val windowDays = (end - start + 1).toInt().coerceAtLeast(0)

        val days = (start..end).mapNotNull { d -> intake[d]?.takeIf { it > 0 }?.let { d to it } }
        val partialCut = formulaKcal * PARTIAL_SHARE
        val full = days.filter { it.second >= partialCut }
        val partial = days.size - full.size
        val w = weights.filter { it.day in start..asOf }.sortedBy { it.day }

        fun none(status: Status = Status.NEEDS_DATA) = Estimate(
            formulaKcal, formulaKcal, null, 0.0, null, full.map { it.second }.averageOrNull(),
            full.size, partial, w.size, windowDays, status,
        )

        // Need at least a week, about half of it logged, and 3 weigh-ins spread over 6+ days.
        if (windowDays < 7 || full.size < maxOf(4, windowDays / 2)) return none()
        if (w.size < 3 || w.last().day - w.first().day < 6) return none()

        // Least-squares line through the weigh-ins.
        val xs = w.map { it.day.toDouble() }
        val ys = w.map { it.kg }
        val mx = xs.average()
        val my = ys.average()
        val sxx = xs.sumOf { (it - mx).pow(2) }
        val slope = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) } / sxx
        val resid = xs.indices.map { ys[it] - (my + slope * (xs[it] - mx)) }
        val noise = maxOf(MIN_NOISE_KG, if (w.size > 2) sqrt(resid.sumOf { it * it } / (w.size - 2)) else MIN_NOISE_KG)
        val slopeSe = noise / sqrt(sxx)

        val kcals = full.map { it.second }
        val avgIntake = kcals.average()
        val intakeSd = if (kcals.size > 1) sqrt(kcals.sumOf { (it - avgIntake).pow(2) } / (kcals.size - 1)) else 300.0
        // Unlogged days are assumed to look like logged ones; the fewer logged, the less we trust the average.
        val coverage = kcals.size.toDouble() / windowDays
        val intakeSe = intakeSd / sqrt(kcals.size.toDouble()) + avgIntake * 0.05 * (1 - coverage)

        val data = avgIntake - slope * Plan.KCAL_PER_KG
        val dataSd = sqrt((slopeSe * Plan.KCAL_PER_KG).pow(2) + intakeSe.pow(2))

        // Precision-weighted blend (a one-step Bayesian update with the formula as the prior).
        val pPrior = 1 / FORMULA_SD.pow(2)
        val pData = 1 / dataSd.pow(2)
        val confidence = pData / (pPrior + pData)
        val blended = (formulaKcal * pPrior + data * pData) / (pPrior + pData)
        // Guard rails: real burns don't sit wildly away from the formula; if they seem to, the data is off.
        val kcal = blended.coerceIn(formulaKcal * 0.65, formulaKcal * 1.5).coerceIn(1000.0, 6000.0)

        return Estimate(
            kcal = kcal,
            formulaKcal = formulaKcal,
            dataKcal = data,
            confidence = confidence,
            weeklyChangeKg = slope * 7,
            avgIntake = avgIntake,
            loggedDays = full.size,
            skippedPartialDays = partial,
            weighIns = w.size,
            windowDays = windowDays,
            status = if (confidence >= 0.6) Status.CONFIDENT else Status.LEARNING,
        )
    }

    /**
     * Smoothed weight trend for charts: weigh-ins with gaps filled in a straight line, then an exponential
     * moving average (10% new, 90% old), so the line follows real change and ignores water swings.
     */
    fun trend(weights: List<WeightEntry>, alpha: Double = 0.1): List<Pair<Long, Double>> {
        val w = weights.sortedBy { it.day }
        if (w.isEmpty()) return emptyList()
        val out = ArrayList<Pair<Long, Double>>()
        var t = w.first().kg
        out += w.first().day to t
        for (i in 1 until w.size) {
            val a = w[i - 1]; val b = w[i]
            for (d in a.day + 1..b.day) {
                val kg = a.kg + (b.kg - a.kg) * (d - a.day) / (b.day - a.day).toDouble()
                t += alpha * (kg - t)
                out += d to t
            }
        }
        return out
    }

    /**
     * The weekly check-in: move the burn toward the new estimate, at most [maxStep] kcal at a time, so one
     * odd week (a salty dinner, a missed weigh-in) can't swing your target wildly.
     */
    fun nextBurn(current: Double, estimate: Double, maxStep: Double = 250.0): Double {
        if (current <= 0) return estimate
        val step = (estimate - current).coerceIn(-maxStep, maxStep)
        return if (abs(step) < 25) current else current + step
    }

    private fun List<Double>.averageOrNull() = if (isEmpty()) null else average()
}
