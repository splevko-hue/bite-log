package com.example.bitelog.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val caloriesPer100g: Double? = null,
    val proteinPer100g: Double? = null,
    val fatPer100g: Double? = null,
    val saturatedFatPer100g: Double? = null,
    val carbsPer100g: Double? = null,
    val sugarPer100g: Double? = null,
    val fiberPer100g: Double? = null,
    val category: String? = null,
    val servingGrams: Double? = null,
    // Archived instead of deleted so past meals keep their nutrition data.
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false
)
