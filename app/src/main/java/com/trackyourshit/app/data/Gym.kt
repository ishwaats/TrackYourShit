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

    @Query("SELECT COUNT(DISTINCT day) FROM workout_sets WHERE day BETWEEN :from AND :to") fun workoutDays(from: Long, to: Long): Flow<Int>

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
