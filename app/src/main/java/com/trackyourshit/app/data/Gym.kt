package com.trackyourshit.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "exercises", indices = [Index("name")])
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscle: String = "",
    val archived: Boolean = false,
)

/** One set: [weightKg] x [reps] of an exercise on a day. Bodyweight moves use added weight (0 = just bodyweight). */
@Entity(tableName = "workout_sets", indices = [Index("day"), Index("exerciseId")])
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val exerciseId: Long,
    val weightKg: Double,
    val reps: Int,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Epley estimated one-rep max. */
fun WorkoutSet.est1RM(): Double = if (reps <= 1) weightKg else weightKg * (1 + reps / 30.0)
fun WorkoutSet.volume(): Double = weightKg * reps

/**
 * One cardio session. [kcal] is what it burned on top of resting (so it never double-counts the burn
 * you'd have had anyway), worked out from the activity's MET value and your weight, or typed in.
 */
@Entity(tableName = "cardio", indices = [Index("day")])
data class CardioSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val activity: String,
    val minutes: Double,
    val distanceKm: Double? = null,
    val kcal: Double,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

object CardioActivities {
    data class Activity(val name: String, val detail: String, val met: Double)

    /** MET values from the 2011 Compendium of Physical Activities. The plan's suggestions come first. */
    val all: List<Activity> = Plan.CARDIO.map { Activity(it.name, it.detail, it.met) } + listOf(
        Activity("Walk", "normal pace, about 4.5 km/h", 3.5),
        Activity("Run", "about 10 km/h", 9.8),
        Activity("Cycling outdoors", "about 20 km/h", 8.0),
        Activity("Rowing machine", "moderate effort", 7.0),
        Activity("HIIT / circuit", "hard intervals", 8.0),
        Activity("Hiking", "trail, some climbing", 6.0),
        Activity("Badminton", "social game", 5.5),
        Activity("Football", "casual game", 7.0),
        Activity("Cricket", "batting and bowling", 4.8),
        Activity("Yoga", "hatha, gentle", 2.5),
    )

    fun byName(name: String) = all.firstOrNull { it.name.equals(name, ignoreCase = true) }

    /** kcal above resting for [minutes] of [met] at [kg] (MET − 1, since resting burn is already counted). */
    fun kcal(met: Double, minutes: Double, kg: Double) = minutes * (met - 1).coerceAtLeast(0.0) * 3.5 * kg / 200
}

data class DayExercise(val day: Long, val exerciseId: Long)
data class ExerciseBest(val exerciseId: Long, val best: Double)

@Dao
interface GymDao {
    @Insert suspend fun insertExercise(e: Exercise): Long
    @Insert suspend fun insertExercises(e: List<Exercise>)
    @Update suspend fun updateExercise(e: Exercise)
    @Query("SELECT * FROM exercises WHERE id = :id") suspend fun exercise(id: Long): Exercise?
    @Query("SELECT * FROM exercises WHERE id = :id") fun exerciseFlow(id: Long): Flow<Exercise?>
    @Query("SELECT * FROM exercises WHERE archived = 0 ORDER BY name COLLATE NOCASE") fun exercises(): Flow<List<Exercise>>
    @Query("SELECT * FROM exercises") fun allExercisesIncludingArchived(): Flow<List<Exercise>>
    @Query("SELECT COUNT(*) FROM exercises") suspend fun exerciseCount(): Int

    @Insert suspend fun insertSet(s: WorkoutSet): Long
    @Insert suspend fun insertSets(s: List<WorkoutSet>)
    @Update suspend fun updateSet(s: WorkoutSet)
    @Delete suspend fun deleteSet(s: WorkoutSet)

    @Query("SELECT * FROM workout_sets WHERE day = :day ORDER BY createdAt") fun setsForDay(day: Long): Flow<List<WorkoutSet>>
    @Query("SELECT * FROM workout_sets WHERE exerciseId = :id ORDER BY day DESC, createdAt") fun setsForExercise(id: Long): Flow<List<WorkoutSet>>

    /** Every set of every exercise from the most recent session before [day]; grouped in code. */
    @Query(
        """SELECT s.* FROM workout_sets s
           WHERE s.day = (SELECT MAX(day) FROM workout_sets t WHERE t.exerciseId = s.exerciseId AND t.day < :day)
           ORDER BY s.createdAt"""
    )
    fun previousSessions(day: Long): Flow<List<WorkoutSet>>

    @Query("SELECT DISTINCT day, exerciseId FROM workout_sets WHERE day < :day ORDER BY day DESC, createdAt LIMIT 300")
    suspend fun pastDayExercises(day: Long): List<DayExercise>

    /** Best estimated 1RM per exercise before [day] (same Epley formula as [est1RM]). */
    @Query(
        """SELECT exerciseId, MAX(CASE WHEN reps <= 1 THEN weightKg ELSE weightKg * (1 + reps / 30.0) END) AS best
           FROM workout_sets WHERE day < :day GROUP BY exerciseId"""
    )
    fun bestsBefore(day: Long): Flow<List<ExerciseBest>>

    /** Days with any training (lifting or cardio). */
    @Query(
        """SELECT COUNT(*) FROM (SELECT day FROM workout_sets WHERE day BETWEEN :from AND :to
           UNION SELECT day FROM cardio WHERE day BETWEEN :from AND :to)"""
    )
    fun workoutDays(from: Long, to: Long): Flow<Int>

    @Query("SELECT * FROM workout_sets WHERE day BETWEEN :from AND :to") fun setsBetween(from: Long, to: Long): Flow<List<WorkoutSet>>

    @Insert suspend fun insertCardio(c: CardioSession): Long
    @Insert suspend fun insertCardios(c: List<CardioSession>)
    @Update suspend fun updateCardio(c: CardioSession)
    @Delete suspend fun deleteCardio(c: CardioSession)
    @Query("SELECT * FROM cardio WHERE day = :day ORDER BY createdAt") fun cardioForDay(day: Long): Flow<List<CardioSession>>
    @Query("SELECT * FROM cardio WHERE day BETWEEN :from AND :to ORDER BY day") fun cardioBetween(from: Long, to: Long): Flow<List<CardioSession>>
    @Query("SELECT * FROM cardio WHERE activity = :activity ORDER BY day DESC, createdAt DESC LIMIT 1")
    suspend fun lastCardio(activity: String): CardioSession?
    @Query("SELECT * FROM cardio") suspend fun allCardio(): List<CardioSession>
    @Query("DELETE FROM cardio") suspend fun clearCardio()

    @Query("SELECT * FROM exercises") suspend fun allExercises(): List<Exercise>
    @Query("SELECT * FROM workout_sets") suspend fun allSets(): List<WorkoutSet>
    @Query("DELETE FROM exercises") suspend fun clearExercises()
    @Query("DELETE FROM workout_sets") suspend fun clearSets()
}

object DefaultExercises {
    private val groups = mapOf(
        "Chest" to listOf("Bench Press", "Incline Bench Press", "Dumbbell Bench Press", "Incline Dumbbell Press",
            "Chest Fly / Pec Deck", "Cable Crossover", "Push-up"),
        "Back" to listOf("Deadlift", "Barbell Row", "Dumbbell Row", "Lat Pulldown", "Seated Cable Row",
            "Pull-up", "Chin-up", "T-Bar Row"),
        "Legs" to listOf("Squat", "Front Squat", "Leg Press", "Romanian Deadlift", "Leg Extension", "Leg Curl",
            "Walking Lunge", "Bulgarian Split Squat", "Calf Raise", "Hip Thrust"),
        "Shoulders" to listOf("Overhead Press", "Dumbbell Shoulder Press", "Lateral Raise", "Rear Delt Fly",
            "Face Pull", "Shrug"),
        "Arms" to listOf("Barbell Curl", "Dumbbell Curl", "Hammer Curl", "Preacher Curl", "Tricep Pushdown",
            "Skull Crusher", "Overhead Tricep Extension", "Dips"),
        "Core" to listOf("Hanging Leg Raise", "Cable Crunch", "Ab Wheel"),
    )
    val muscles = groups.keys.toList() + "Other"
    val all = groups.flatMap { (m, names) -> names.map { Exercise(name = it, muscle = m) } }
}
