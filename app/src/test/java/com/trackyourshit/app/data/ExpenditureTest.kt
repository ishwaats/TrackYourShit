package com.trackyourshit.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExpenditureTest {
    private val today = 20_000L

    /**
     * Someone who truly burns [trueBurn], eats around [intake] a day, and weighs in with realistic noise.
     * Their weight follows energy balance: (intake − burn) / 7700 kg a day.
     */
    private fun simulate(
        days: Int, trueBurn: Double, intake: Double, seed: Int = 1,
        weighEvery: Int = 1, logShare: Double = 1.0, noiseKg: Double = 0.5, intakeNoise: Double = 250.0,
    ): Pair<List<WeightEntry>, Map<Long, Double>> {
        val r = Random(seed)
        var kg = 85.0
        val weights = mutableListOf<WeightEntry>()
        val log = mutableMapOf<Long, Double>()
        for (i in days downTo 1) {
            val d = today - i
            val ate = intake + (r.nextDouble() * 2 - 1) * intakeNoise
            if (r.nextDouble() < logShare) log[d] = ate
            if (i % weighEvery == 0) weights += WeightEntry(d, kg + (r.nextDouble() * 2 - 1) * noiseKg * 1.7)
            kg += (ate - trueBurn) / Plan.KCAL_PER_KG
        }
        weights += WeightEntry(today, kg)
        return weights to log
    }

    @Test fun noDataMeansFormula() {
        val e = Expenditure.estimate(today, emptyList(), emptyMap(), 2400.0)
        assertEquals(2400.0, e.kcal, 0.01)
        assertEquals(Expenditure.Status.NEEDS_DATA, e.status)
        assertNull(e.dataKcal)
    }

    @Test fun learnsATrueBurnFarFromTheFormula() {
        // Formula says 2400, the person really burns 2750 and eats 2250 (a 500 kcal deficit).
        val (w, log) = simulate(days = 35, trueBurn = 2750.0, intake = 2250.0)
        val e = Expenditure.estimate(today, w, log, 2400.0)
        println("learned: $e")
        assertEquals(Expenditure.Status.CONFIDENT, e.status)
        assertEquals(2750.0, e.kcal, 150.0)
        assertTrue("should move well away from the formula", e.kcal > 2600)
        assertEquals(-500 * 7 / Plan.KCAL_PER_KG, e.weeklyChangeKg!!, 0.15)
    }

    @Test fun manySeedsStayAccurate() {
        // Across 30 simulated people, the 4-week estimate should almost always land within 250 kcal.
        val errors = (1..30).map { seed ->
            val burn = 2000.0 + seed * 30
            val (w, log) = simulate(days = 35, trueBurn = burn, intake = burn - 400, seed = seed, logShare = 0.85)
            kotlin.math.abs(Expenditure.estimate(today, w, log, 2400.0).kcal - burn)
        }.sorted()
        println("median error ${errors[15]}, worst ${errors.last()}")
        assertTrue(errors[15] < 150)
        assertTrue(errors[27] < 250)
    }

    @Test fun oneWeekLeansOnTheFormula() {
        val (w, log) = simulate(days = 8, trueBurn = 2900.0, intake = 2400.0)
        val e = Expenditure.estimate(today, w, log, 2400.0)
        println("one week: $e")
        assertTrue("a single week shouldn't be trusted much", e.confidence < 0.6)
    }

    @Test fun halfLoggedDaysAreSkipped() {
        val (w, log) = simulate(days = 28, trueBurn = 2500.0, intake = 2200.0, intakeNoise = 100.0)
        val withPartial = log.toMutableMap().apply { keys.take(6).forEach { put(it, 600.0) } }
        val e = Expenditure.estimate(today, w, withPartial, 2400.0)
        assertEquals(6, e.skippedPartialDays)
        assertEquals(2500.0, e.kcal, 200.0)
    }

    @Test fun sparseWeighInsStillWork() {
        val (w, log) = simulate(days = 35, trueBurn = 2600.0, intake = 2100.0, weighEvery = 3)
        val e = Expenditure.estimate(today, w, log, 2400.0)
        assertTrue(e.status != Expenditure.Status.NEEDS_DATA)
        assertEquals(2600.0, e.kcal, 220.0)
    }

    @Test fun checkInMovesAtMostOneStep() {
        assertEquals(2650.0, Expenditure.nextBurn(2400.0, 3000.0), 0.01)
        assertEquals(2150.0, Expenditure.nextBurn(2400.0, 1900.0), 0.01)
        assertEquals(2400.0, Expenditure.nextBurn(2400.0, 2415.0), 0.01)
        assertEquals(2300.0, Expenditure.nextBurn(0.0, 2300.0), 0.01)
    }

    @Test fun trendFillsGapsAndSmooths() {
        val t = Expenditure.trend(listOf(WeightEntry(0, 80.0), WeightEntry(10, 79.0)))
        assertEquals(11, t.size)
        assertTrue(t.last().second in 79.0..80.0)
    }

    @Test fun planUsesLearnedBurnAndSupportsGaining() {
        val p = Profile(male = true, age = 30, heightCm = 175.0, activity = 1.375, goalWeightKg = 75.0, paceKg = 0.5)
        val lose = Plan.compute(p, 80.0, maintenanceOverride = 2800.0)
        assertEquals(2800.0 - 550.0, lose.target, 1.0)
        val gain = Plan.compute(p.copy(goalWeightKg = 85.0, paceKg = 1.0), 80.0, 2800.0)
        assertEquals(2800.0 + 550.0, gain.target, 1.0) // pace capped at 0.5 kg/week
        assertTrue(gain.deficit < 0)
        assertEquals(5 * 7700 / (550.0 * 7), gain.weeks!!, 0.1)
    }
}
