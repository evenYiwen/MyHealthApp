package com.example.myhealthapp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodEntryDao {
    @Query("SELECT * FROM food_entries WHERE date = :date ORDER BY timestamp DESC")
    fun observeEntriesByDate(date: String): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries WHERE date = :date ORDER BY timestamp DESC")
    suspend fun getEntriesByDate(date: String): List<FoodEntryEntity>

    @Query("SELECT * FROM food_entries WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC, timestamp ASC")
    fun observeEntriesInRange(startDate: String, endDate: String): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC, timestamp ASC")
    suspend fun getEntriesInRange(startDate: String, endDate: String): List<FoodEntryEntity>

    @Query("SELECT * FROM food_entries ORDER BY date DESC, timestamp DESC")
    suspend fun getAllEntries(): List<FoodEntryEntity>

    @Query(
        """
        SELECT date, COALESCE(SUM(calories), 0) AS totalCalories
        FROM food_entries
        WHERE date >= :startDate AND date <= :endDate
        GROUP BY date
        """
    )
    fun observeDailyCaloriesInRange(startDate: String, endDate: String): Flow<List<DailyCaloriesSum>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FoodEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<FoodEntryEntity>)

    @Update
    suspend fun update(entry: FoodEntryEntity)

    @Delete
    suspend fun delete(entry: FoodEntryEntity)

    @Query("DELETE FROM food_entries")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM food_entries")
    suspend fun countAll(): Int
}

@Dao
interface CustomFoodDao {
    @Query("SELECT * FROM custom_foods ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomFoodEntity>>

    @Query("SELECT * FROM custom_foods ORDER BY createdAt DESC")
    suspend fun getAll(): List<CustomFoodEntity>

    @Query("SELECT * FROM custom_foods WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): CustomFoodEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(food: CustomFoodEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(foods: List<CustomFoodEntity>)

    @Update
    suspend fun update(food: CustomFoodEntity)

    @Delete
    suspend fun delete(food: CustomFoodEntity)

    @Query("DELETE FROM custom_foods")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM custom_foods")
    suspend fun countAll(): Int
}

@Dao
interface DailyAdviceDao {
    @Query("SELECT * FROM daily_advice WHERE date = :date LIMIT 1")
    fun observeAdviceByDate(date: String): Flow<DailyAdviceEntity?>

    @Query("SELECT * FROM daily_advice WHERE date = :date LIMIT 1")
    suspend fun getAdviceByDate(date: String): DailyAdviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(advice: DailyAdviceEntity)
}

@Dao
interface DailyActivityDao {
    @Query("SELECT * FROM daily_activity WHERE date = :date LIMIT 1")
    fun observeActivityByDate(date: String): Flow<DailyActivityEntity?>

    @Query("SELECT * FROM daily_activity WHERE date = :date LIMIT 1")
    suspend fun getActivityByDate(date: String): DailyActivityEntity?

    @Query("SELECT * FROM daily_activity WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC")
    fun observeActivitiesInRange(startDate: String, endDate: String): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC")
    suspend fun getActivitiesInRange(startDate: String, endDate: String): List<DailyActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(activity: DailyActivityEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(activities: List<DailyActivityEntity>)

    @Query("SELECT COUNT(*) FROM daily_activity")
    suspend fun countAll(): Int
}

@Dao
interface WeeklyReportDao {
    @Query("SELECT * FROM weekly_reports ORDER BY createdAt DESC")
    fun observeAllReports(): Flow<List<WeeklyReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: WeeklyReportEntity): Long

    @Delete
    suspend fun delete(report: WeeklyReportEntity)
}
