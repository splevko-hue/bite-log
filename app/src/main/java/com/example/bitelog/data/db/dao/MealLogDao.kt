package com.example.bitelog.data.db.dao

import androidx.room.*
import com.example.bitelog.data.db.entities.MealLog
import com.example.bitelog.data.db.relations.MealLogWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface MealLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(mealLog: MealLog): Long

    @Update
    suspend fun update(mealLog: MealLog)

    @Delete
    suspend fun delete(mealLog: MealLog)

    @Query("SELECT * FROM meal_logs ORDER BY timestamp DESC")
    fun getAllMealLogs(): Flow<List<MealLog>>

    @Query("SELECT COUNT(*) FROM meal_logs WHERE timestamp >= :since")
    suspend fun countSince(since: Long): Int

    @Query("SELECT * FROM meal_logs WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    suspend fun getMealLogsInRange(startTime: Long, endTime: Long): List<MealLog>

    @Transaction
    @Query("SELECT * FROM meal_logs WHERE id = :id")
    suspend fun getMealLogWithItems(id: Long): MealLogWithItems?

    @Transaction
    @Query("SELECT * FROM meal_logs ORDER BY timestamp DESC")
    fun getAllMealLogsWithItems(): Flow<List<MealLogWithItems>>

    @Transaction
    @Query("SELECT * FROM meal_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentMealLogsWithItems(limit: Int): Flow<List<MealLogWithItems>>

    @Transaction
    @Query("SELECT * FROM meal_logs WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    suspend fun getMealLogsWithItemsInRange(startTime: Long, endTime: Long): List<MealLogWithItems>

    @Transaction
    @Query("SELECT * FROM meal_logs WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    fun getMealLogsWithItemsInRangeFlow(startTime: Long, endTime: Long): Flow<List<MealLogWithItems>>
}
