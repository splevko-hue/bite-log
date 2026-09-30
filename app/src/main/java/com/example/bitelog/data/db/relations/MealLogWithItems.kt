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
)
