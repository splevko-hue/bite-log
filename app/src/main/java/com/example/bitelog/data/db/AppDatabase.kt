package com.example.bitelog.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.bitelog.data.db.dao.*
import com.example.bitelog.data.db.entities.*

@Database(
    entities = [
        Product::class,
        MealLog::class,
        FoodItem::class,
        WellbeingEntry::class,
        AllergyEpisode::class
    ],
    version = AppDatabase.VERSION,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun foodItemDao(): FoodItemDao
    abstract fun wellbeingDao(): WellbeingDao
    abstract fun allergyDao(): AllergyDao

    companion object {
        const val VERSION = 8
        const val NAME = "bitelog.db"
    }
}
