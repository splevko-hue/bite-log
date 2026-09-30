package com.example.bitelog.data

import android.content.Context
import com.example.bitelog.reminders.Reminder
import com.example.bitelog.reminders.ReminderConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NutritionGoals(
    val calories: Double = 2500.0,
    val fat: Double = 70.0,
    val saturatedFat: Double = 22.0,
    val carbs: Double = 300.0,
    val sugar: Double = 50.0,
    val fiber: Double = 32.0,
    val protein: Double = 150.0
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("bitelog", Context.MODE_PRIVATE)

    private val _goals = MutableStateFlow(loadGoals())
    val goals: StateFlow<NutritionGoals> = _goals.asStateFlow()

    private val _reminders = MutableStateFlow(Reminder.entries.associateWith { loadReminder(it) })
    val reminders: StateFlow<Map<Reminder, ReminderConfig>> = _reminders.asStateFlow()

    fun updateReminder(reminder: Reminder, config: ReminderConfig) {
        prefs.edit()
            .putBoolean("reminder_${reminder.name}_enabled", config.enabled)
            .putInt("reminder_${reminder.name}_hour", config.hour)
            .putInt("reminder_${reminder.name}_minute", config.minute)
            .apply()
        _reminders.value = _reminders.value + (reminder to config)
    }

    private fun loadReminder(reminder: Reminder) = ReminderConfig(
        enabled = prefs.getBoolean("reminder_${reminder.name}_enabled", false),
        hour = prefs.getInt("reminder_${reminder.name}_hour", reminder.defaultHour),
        minute = prefs.getInt("reminder_${reminder.name}_minute", reminder.defaultMinute)
    )

    private val _lastBackupAt =MutableStateFlow(prefs.getLong(KEY_LAST_BACKUP, 0L).takeIf { it > 0 })
    val lastBackupAt: StateFlow<Long?> = _lastBackupAt.asStateFlow()

    fun markBackedUp(at: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_BACKUP, at).apply()
        _lastBackupAt.value = at
    }

    fun updateGoals(goals: NutritionGoals) {
        prefs.edit()
            .putFloat(KEY_CALORIES, goals.calories.toFloat())
            .putFloat(KEY_FAT, goals.fat.toFloat())
            .putFloat(KEY_SAT_FAT, goals.saturatedFat.toFloat())
            .putFloat(KEY_CARBS, goals.carbs.toFloat())
            .putFloat(KEY_SUGAR, goals.sugar.toFloat())
            .putFloat(KEY_FIBER, goals.fiber.toFloat())
            .putFloat(KEY_PROTEIN, goals.protein.toFloat())
            .apply()
        _goals.value = goals
    }

    private fun loadGoals(): NutritionGoals {
        val d = NutritionGoals()
        fun get(key: String, default: Double) = prefs.getFloat(key, default.toFloat()).toDouble()
        return NutritionGoals(
            calories = get(KEY_CALORIES, d.calories),
            fat = get(KEY_FAT, d.fat),
            saturatedFat = get(KEY_SAT_FAT, d.saturatedFat),
            carbs = get(KEY_CARBS, d.carbs),
            sugar = get(KEY_SUGAR, d.sugar),
            fiber = get(KEY_FIBER, d.fiber),
            protein = get(KEY_PROTEIN, d.protein)
        )
    }

    private companion object {
        const val KEY_CALORIES = "goal_calories"
        const val KEY_FAT = "goal_fat"
        const val KEY_SAT_FAT = "goal_saturated_fat"
        const val KEY_CARBS = "goal_carbs"
        const val KEY_SUGAR = "goal_sugar"
        const val KEY_FIBER = "goal_fiber"
        const val KEY_PROTEIN = "goal_protein"
        const val KEY_LAST_BACKUP = "last_backup_at"
    }
}
