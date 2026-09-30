package com.example.bitelog.data.db.dao

import androidx.room.*
import com.example.bitelog.data.db.entities.FoodItem
import com.example.bitelog.data.db.relations.FoodItemWithProduct
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(foodItem: FoodItem): Long

    @Update
    suspend fun update(foodItem: FoodItem)

    @Delete
    suspend fun delete(foodItem: FoodItem)

    @Transaction
    @Query("SELECT * FROM food_items WHERE mealLogId = :mealLogId")
    suspend fun getItemsForMealLog(mealLogId: Long): List<FoodItemWithProduct>

    @Transaction
    @Query("""
        SELECT fi.* FROM food_items fi
        INNER JOIN meal_logs ml ON fi.mealLogId = ml.id
        WHERE ml.timestamp BETWEEN :startTime AND :endTime
    """)
    suspend fun getItemsInRange(startTime: Long, endTime: Long): List<FoodItemWithProduct>
}
