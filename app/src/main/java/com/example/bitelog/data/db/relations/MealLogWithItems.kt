package com.example.bitelog.data.db.relations

import androidx.room.Embedded
import androidx.room.Relation
import com.example.bitelog.data.db.entities.FoodItem
import com.example.bitelog.data.db.entities.MealLog

data class MealLogWithItems(
    @Embedded val mealLog: MealLog,
    @Relation(
        parentColumn = "id",
        entityColumn = "mealLogId",
        entity = FoodItem::class
    )
    val items: List<FoodItemWithProduct>
) {
    val totalCalories: Double
        get() = items.sumOf { item ->
            (item.product?.caloriesPer100g ?: item.foodItem.caloriesPer100g ?: 0.0) *
                (item.foodItem.weightGrams ?: 0.0) / 100.0
        }
}
