package com.example.bitelog

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.bitelog.data.DatabaseBackup
import com.example.bitelog.data.SettingsStore
import com.example.bitelog.data.db.AppDatabase
import com.example.bitelog.reminders.ReminderScheduler
import com.example.bitelog.data.repository.BiteLogRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BiteLogApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Re-arm reminders in case they were dropped (force stop, reinstall).
        ReminderScheduler.scheduleAll(this, settings.reminders.value)
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = getSharedPreferences("bitelog", MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_PRESETS_SEEDED, false)) {
                if (database.productDao().countByCategory("restaurant") == 0) {
                    database.productDao().insertAll(RestaurantPresets.all)
                }
                prefs.edit().putBoolean(KEY_PRESETS_SEEDED, true).apply()
            }
        }
    }

    private companion object {
        const val KEY_PRESETS_SEEDED = "restaurant_presets_seeded"
    }

    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            AppDatabase.NAME
        )
        .addMigrations(
            object : Migration(7, 8) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    // SQLite can't drop NOT NULL in place, so rebuild the table to make scores optional.
                    db.execSQL(
                        """CREATE TABLE wellbeing_entries_new (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            timestamp INTEGER NOT NULL,
                            stress INTEGER, energy INTEGER, sleepQuality INTEGER, mood INTEGER,
                            generalWellbeing INTEGER, physicalActivity INTEGER, outdoorExposure INTEGER
                        )"""
                    )
                    db.execSQL(
                        """INSERT INTO wellbeing_entries_new
                            SELECT id, timestamp, stress, energy, sleepQuality, mood,
                                   generalWellbeing, physicalActivity, outdoorExposure
                            FROM wellbeing_entries"""
                    )
                    db.execSQL("DROP TABLE wellbeing_entries")
                    db.execSQL("ALTER TABLE wellbeing_entries_new RENAME TO wellbeing_entries")

                    db.execSQL("ALTER TABLE allergy_episodes ADD COLUMN symptoms TEXT")
                    db.execSQL("ALTER TABLE allergy_episodes ADD COLUMN notes TEXT")
                    db.execSQL("ALTER TABLE allergy_episodes ADD COLUMN tookMedication INTEGER NOT NULL DEFAULT 0")
                }
            },
            object : Migration(6, 7) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE products ADD COLUMN servingGrams REAL")
                    RestaurantPresets.servingGrams.forEach { (name, grams) ->
                        db.execSQL(
                            "UPDATE products SET servingGrams = ? WHERE name = ? AND category = 'restaurant'",
                            arrayOf(grams, name)
                        )
                    }
                }
            },
            object : Migration(5, 6) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE products ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                }
            },
            object : Migration(4, 5) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE food_items ADD COLUMN caloriesPer100g REAL")
                }
            },
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE products ADD COLUMN saturatedFatPer100g REAL")
                }
            },
            object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    // Back-fill saturated fat for restaurant presets already in the DB
                    val updates = mapOf(
                        "Big Mac (generic)" to 5.0, "Cheeseburger" to 4.5,
                        "Double Cheeseburger" to 7.0, "Chicken Burger" to 2.5,
                        "Veggie Burger" to 1.5, "Fish Burger" to 2.0,
                        "Margherita Pizza" to 4.5, "Pepperoni Pizza" to 5.5,
                        "4 Cheese Pizza" to 7.0, "Veggie Pizza" to 3.5,
                        "BBQ Chicken Pizza" to 4.0, "Hawaiian Pizza" to 4.0,
                        "Spaghetti Carbonara" to 5.5, "Spaghetti Bolognese" to 2.0,
                        "Penne Arrabiata" to 0.5, "Pasta Alfredo" to 7.0,
                        "Lasagna" to 3.0, "Pasta Primavera" to 1.0,
                        "California Roll" to 0.5, "Salmon Nigiri" to 1.0,
                        "Tuna Roll" to 0.5, "Cucumber Roll" to 0.0,
                        "Salmon Sashimi" to 1.0, "Prawn Tempura Roll" to 1.0,
                        "Club Sandwich" to 3.0, "BLT Sandwich" to 3.5,
                        "Chicken Caesar Wrap" to 2.5, "Tuna Sandwich" to 1.5,
                        "Veggie Wrap" to 1.0, "Ham & Cheese Sandwich" to 4.0,
                        "French Fries" to 2.0, "Onion Rings" to 2.5,
                        "Chicken Nuggets" to 3.0, "Hot Dog with Bun" to 6.0,
                        "Chicken Wings (fried)" to 5.0, "Mozzarella Sticks" to 8.0,
                        "Chicken Burrito" to 1.5, "Beef Taco" to 3.5,
                        "Chicken Quesadilla" to 7.0, "Nachos with Cheese" to 7.0,
                        "Guacamole" to 2.0, "Fried Rice" to 1.0,
                        "Pad Thai" to 1.5, "Spring Roll (fried)" to 2.0,
                        "Sweet & Sour Chicken" to 1.5, "Ramen (broth + noodles)" to 0.5,
                        "Fried Dumplings" to 2.5, "Dim Sum Har Gow" to 0.5,
                        "Chicken Tikka Masala" to 3.0, "Butter Chicken" to 3.5,
                        "Chicken Biryani" to 2.0, "Naan Bread" to 1.0,
                        "Palak Paneer" to 3.5, "Dal Tadka" to 0.5,
                        "Chicken Shawarma" to 3.0, "Doner Kebab" to 5.5,
                        "Falafel" to 2.0, "Shish Kebab (chicken)" to 2.0,
                        "Caesar Salad" to 2.5, "Greek Salad" to 2.5,
                        "Nicoise Salad" to 1.0, "Coleslaw" to 1.0
                    )
                    updates.forEach { (name, satFat) ->
                        db.execSQL(
                            "UPDATE products SET saturatedFatPer100g = ? WHERE name = ? AND category = 'restaurant'",
                            arrayOf(satFat, name)
                        )
                    }
                }
            }
            ,
            object : Migration(3, 4) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE products ADD COLUMN sugarPer100g REAL")
                    val updates = mapOf(
                        "Big Mac (generic)" to 5.0, "Cheeseburger" to 5.5,
                        "Double Cheeseburger" to 5.0, "Chicken Burger" to 4.5,
                        "Veggie Burger" to 4.0, "Fish Burger" to 4.5,
                        "Margherita Pizza" to 3.5, "Pepperoni Pizza" to 3.0,
                        "4 Cheese Pizza" to 2.5, "Veggie Pizza" to 4.5,
                        "BBQ Chicken Pizza" to 6.0, "Hawaiian Pizza" to 5.0,
                        "Spaghetti Carbonara" to 1.5, "Spaghetti Bolognese" to 3.0,
                        "Penne Arrabiata" to 3.5, "Pasta Alfredo" to 1.0,
                        "Lasagna" to 3.5, "Pasta Primavera" to 3.0,
                        "California Roll" to 2.0, "Salmon Nigiri" to 1.0,
                        "Tuna Roll" to 1.5, "Cucumber Roll" to 1.5,
                        "Salmon Sashimi" to 0.0, "Prawn Tempura Roll" to 2.0,
                        "Club Sandwich" to 4.0, "BLT Sandwich" to 3.5,
                        "Chicken Caesar Wrap" to 3.0, "Tuna Sandwich" to 3.0,
                        "Veggie Wrap" to 4.5, "Ham & Cheese Sandwich" to 3.5,
                        "French Fries" to 0.5, "Onion Rings" to 3.5,
                        "Chicken Nuggets" to 1.0, "Hot Dog with Bun" to 4.0,
                        "Chicken Wings (fried)" to 0.0, "Mozzarella Sticks" to 2.0,
                        "Chicken Burrito" to 2.5, "Beef Taco" to 2.0,
                        "Chicken Quesadilla" to 2.0, "Nachos with Cheese" to 3.0,
                        "Guacamole" to 0.5, "Fried Rice" to 1.5,
                        "Pad Thai" to 5.0, "Spring Roll (fried)" to 2.5,
                        "Sweet & Sour Chicken" to 10.0, "Ramen (broth + noodles)" to 1.0,
                        "Fried Dumplings" to 2.0, "Dim Sum Har Gow" to 0.5,
                        "Chicken Tikka Masala" to 3.5, "Butter Chicken" to 3.0,
                        "Chicken Biryani" to 2.0, "Naan Bread" to 3.0,
                        "Palak Paneer" to 2.0, "Dal Tadka" to 2.0,
                        "Chicken Shawarma" to 3.0, "Doner Kebab" to 4.0,
                        "Falafel" to 1.5, "Shish Kebab (chicken)" to 1.0,
                        "Caesar Salad" to 2.5, "Greek Salad" to 4.0,
                        "Nicoise Salad" to 3.0, "Coleslaw" to 8.0
                    )
                    updates.forEach { (name, sugar) ->
                        db.execSQL(
                            "UPDATE products SET sugarPer100g = ? WHERE name = ? AND category = 'restaurant'",
                            arrayOf(sugar, name)
                        )
                    }
                }
            }
        )
        .build()
    }

    val settings: SettingsStore by lazy { SettingsStore(this) }
    val backup: DatabaseBackup by lazy { DatabaseBackup(this) { database } }

    val repository: BiteLogRepository by lazy {
        BiteLogRepository(
            productDao = database.productDao(),
            mealLogDao = database.mealLogDao(),
            foodItemDao = database.foodItemDao(),
            wellbeingDao = database.wellbeingDao(),
            allergyDao = database.allergyDao()
        )
    }
}
