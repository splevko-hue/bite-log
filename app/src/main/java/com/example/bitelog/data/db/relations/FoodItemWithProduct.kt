package com.example.bitelog.data.db.relations

import androidx.room.Embedded
import androidx.room.Relation
import com.example.bitelog.data.db.entities.FoodItem
import com.example.bitelog.data.db.entities.Product

data class FoodItemWithProduct(
    @Embedded val foodItem: FoodItem,
    @Relation(
        parentColumn = "productId",
        entityColumn = "id"
    )
    val product: Product?
)
