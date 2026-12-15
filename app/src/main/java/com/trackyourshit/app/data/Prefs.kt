package com.trackyourshit.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Goals(
    val kcal: Double = 2000.0,
    val protein: Double = 140.0,
    val carbs: Double = 220.0,
    val fat: Double = 65.0,
    val fiber: Double = 30.0,
    val sugar: Double = 50.0,
    val sodiumMg: Double = 2300.0,
)

data class Profile(
    val male: Boolean = true,
    val age: Int = 25,
    val heightCm: Double = 170.0,
    val activity: Double = 1.2,
    val goalWeightKg: Double? = null,
    /** Planned loss per week, kg. */
    val paceKg: Double = 0.5,
    /** Estimated calories burned per day without workouts; 0 until a plan is set. */
    val maintenanceKcal: Double = 0.0,
)

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _goals = MutableStateFlow(loadGoals())
    val goals: StateFlow<Goals> = _goals
    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<Profile> = _profile

    /** 0 = follow phone, 1 = light (paper), 2 = dark (chalkboard). */
    private val _themeMode = MutableStateFlow(sp.getInt("theme_mode", 0))
    val themeMode: StateFlow<Int> = _themeMode
    /** Index into the colour palettes (Crayon, Bubblegum, Jungle). */
    private val _palette = MutableStateFlow(sp.getInt("theme_palette", 0))
    val palette: StateFlow<Int> = _palette

    fun setThemeMode(m: Int) { sp.edit().putInt("theme_mode", m).apply(); _themeMode.value = m }
    fun setPalette(p: Int) { sp.edit().putInt("theme_palette", p).apply(); _palette.value = p }

    private fun d(k: String, def: Double) = sp.getString(k, null)?.toDoubleOrNull() ?: def

    private fun loadGoals() = Goals().let {
        Goals(
            d("g_kcal", it.kcal), d("g_protein", it.protein), d("g_carbs", it.carbs), d("g_fat", it.fat),
            d("g_fiber", it.fiber), d("g_sugar", it.sugar), d("g_sodium", it.sodiumMg),
        )
    }

    private fun loadProfile() = Profile().let {
        Profile(
            sp.getBoolean("p_male", it.male), sp.getInt("p_age", it.age),
            d("p_height", it.heightCm), d("p_activity", it.activity),
            sp.getString("p_goal", null)?.toDoubleOrNull(), d("p_pace", it.paceKg), d("p_maint", it.maintenanceKcal),
        )
    }

    fun saveGoals(g: Goals) {
        sp.edit()
            .putString("g_kcal", g.kcal.toString()).putString("g_protein", g.protein.toString())
            .putString("g_carbs", g.carbs.toString()).putString("g_fat", g.fat.toString())
            .putString("g_fiber", g.fiber.toString()).putString("g_sugar", g.sugar.toString())
            .putString("g_sodium", g.sodiumMg.toString())
            .apply()
        _goals.value = g
    }

    fun saveProfile(p: Profile) {
        sp.edit()
            .putBoolean("p_male", p.male).putInt("p_age", p.age)
            .putString("p_height", p.heightCm.toString()).putString("p_activity", p.activity.toString())
            .putString("p_goal", p.goalWeightKg?.toString()).putString("p_pace", p.paceKg.toString())
            .putString("p_maint", p.maintenanceKcal.toString())
            .apply()
        _profile.value = p
    }
}
