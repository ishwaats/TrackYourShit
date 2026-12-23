package com.trackyourshit.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Insert suspend fun insert(f: Food): Long
    @Insert suspend fun insertAll(f: List<Food>)
    @Update suspend fun update(f: Food)

    @Query("SELECT * FROM foods WHERE id = :id") suspend fun get(id: Long): Food?
    @Query("SELECT * FROM foods WHERE id IN (:ids)") suspend fun getMany(ids: List<Long>): List<Food>

    @Query("SELECT * FROM foods WHERE barcode = :code AND archived = 0 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun byBarcode(code: String): Food?

    @Query(
        """SELECT * FROM foods WHERE archived = 0
           AND (name LIKE '%' || :q || '%' OR brand LIKE '%' || :q || '%' OR aliases LIKE '%' || :q || '%')
           ORDER BY CASE source WHEN 'builtin' THEN 2 WHEN 'dish' THEN 1 ELSE 0 END, name COLLATE NOCASE LIMIT 200"""
    )
    fun search(q: String): Flow<List<Food>>

    @Query("SELECT * FROM foods WHERE archived = 0 AND source = 'dish' ORDER BY name COLLATE NOCASE")
    fun dishes(): Flow<List<Food>>

    @Query("SELECT * FROM foods WHERE archived = 0 AND source NOT IN ('builtin', 'dish') ORDER BY updatedAt DESC")
    fun mine(): Flow<List<Food>>

    @Query("SELECT * FROM foods WHERE archived = 0 AND source = 'builtin' ORDER BY name COLLATE NOCASE")
    fun builtin(): Flow<List<Food>>

    @Query(
        """SELECT f.* FROM foods f
           JOIN (SELECT foodId, MAX(createdAt) AS last FROM log WHERE foodId IS NOT NULL GROUP BY foodId) r
           ON f.id = r.foodId WHERE f.archived = 0 ORDER BY r.last DESC LIMIT 25"""
    )
    fun recent(): Flow<List<Food>>

    @Query("SELECT COUNT(*) FROM foods WHERE source = 'builtin'") suspend fun builtinCount(): Int
    @Query("SELECT COUNT(*) FROM foods WHERE source = 'dish'") suspend fun dishCount(): Int
    /** Everything the meal describer can match against. */
    @Query("SELECT * FROM foods WHERE archived = 0") suspend fun allActive(): List<Food>
    @Query("SELECT * FROM foods") suspend fun all(): List<Food>
    @Query("DELETE FROM foods") suspend fun clear()

    @Query("SELECT * FROM recipe_items WHERE recipeId = :id ORDER BY id") suspend fun items(id: Long): List<RecipeItem>
    @Query("DELETE FROM recipe_items WHERE recipeId = :id") suspend fun clearItems(id: Long)
    @Insert suspend fun insertItems(items: List<RecipeItem>)
    @Query("SELECT * FROM recipe_items") suspend fun allItems(): List<RecipeItem>
    @Query("DELETE FROM recipe_items") suspend fun clearAllItems()
}

@Dao
interface LogDao {
    @Insert suspend fun insert(e: LogEntry): Long
    @Insert suspend fun insertAll(e: List<LogEntry>)
    @Update suspend fun update(e: LogEntry)
    @Delete suspend fun delete(e: LogEntry)

    @Query("SELECT * FROM log WHERE day = :day ORDER BY meal, createdAt") fun forDay(day: Long): Flow<List<LogEntry>>
    @Query("SELECT * FROM log WHERE day = :day AND meal = :meal ORDER BY createdAt")
    suspend fun forMeal(day: Long, meal: Int): List<LogEntry>

    @Query(
        """SELECT day, SUM(kcal) AS kcal, SUM(protein) AS protein, SUM(carbs) AS carbs, SUM(fat) AS fat,
           SUM(fiber) AS fiber, SUM(sugar) AS sugar, SUM(sodiumMg) AS sodiumMg
           FROM log WHERE day BETWEEN :from AND :to GROUP BY day ORDER BY day"""
    )
    fun totals(from: Long, to: Long): Flow<List<DayTotal>>

    @Query("SELECT day, SUM(kcal) AS kcal FROM log WHERE day BETWEEN :from AND :to GROUP BY day")
    suspend fun kcalByDay(from: Long, to: Long): List<DayKcal>

    @Query("SELECT * FROM log") suspend fun all(): List<LogEntry>
    @Query("DELETE FROM log") suspend fun clear()
}

@Dao
interface WeightDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(w: WeightEntry)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(w: List<WeightEntry>)
    @Query("DELETE FROM weights WHERE day = :day") suspend fun delete(day: Long)
    @Query("SELECT * FROM weights ORDER BY day DESC") fun all(): Flow<List<WeightEntry>>
    @Query("SELECT * FROM weights") suspend fun allOnce(): List<WeightEntry>
    @Query("DELETE FROM weights") suspend fun clear()
}

@Database(
    entities = [Food::class, RecipeItem::class, LogEntry::class, WeightEntry::class, Exercise::class, WorkoutSet::class, CardioSession::class],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foods(): FoodDao
    abstract fun log(): LogDao
    abstract fun weights(): WeightDao
    abstract fun gym(): GymDao

    companion object {
        fun build(ctx: Context) =
            Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "trackyourshit.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()

        /** v4 adds cardio sessions to the gym log. */
        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `cardio` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, `activity` TEXT NOT NULL, `minutes` REAL NOT NULL, `distanceKm` REAL, `kcal` REAL NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cardio_day` ON `cardio` (`day`)")
            }
        }

        /** v3 lets foods have other names and a per-piece weight, for the meal describer. */
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `foods` ADD COLUMN `aliases` TEXT")
                db.execSQL("ALTER TABLE `foods` ADD COLUMN `pieceG` REAL")
            }
        }

        /** v2 adds the gym log. Existing food/diary/weight data is untouched. */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `muscle` TEXT NOT NULL, `archived` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercises_name` ON `exercises` (`name`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `workout_sets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, `exerciseId` INTEGER NOT NULL, `weightKg` REAL NOT NULL, `reps` INTEGER NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sets_day` ON `workout_sets` (`day`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sets_exerciseId` ON `workout_sets` (`exerciseId`)")
            }
        }
    }
}
