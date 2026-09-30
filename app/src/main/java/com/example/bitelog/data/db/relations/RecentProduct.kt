package com.example.bitelog.data.db.relations

import androidx.room.Embedded
import com.example.bitelog.data.db.entities.Product

data class RecentProduct(
    @Embedded val product: Product,
    val lastWeightGrams: Double?,
    val lastUsed: Long
)
