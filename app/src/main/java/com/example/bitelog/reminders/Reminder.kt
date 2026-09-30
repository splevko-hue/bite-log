package com.example.bitelog.reminders

enum class Reminder(
    val id: Int,
    val label: String,
    val title: String,
    val text: String,
    val defaultHour: Int,
    val defaultMinute: Int,
    val destination: String
) {
    LUNCH(1, "Lunch", "Log lunch?", "Tap to add what you had for lunch.", 13, 30, "log_meal"),
    DINNER(2, "Dinner", "Log dinner?", "Tap to add what you had for dinner.", 20, 30, "log_meal"),
    CHECK_IN(3, "Evening check-in", "Evening check-in",
        "How was today? Rate sleep, mood and energy.", 21, 30, "log_wellbeing");

    companion object {
        fun fromId(id: Int) = entries.firstOrNull { it.id == id }
    }
}

data class ReminderConfig(val enabled: Boolean, val hour: Int, val minute: Int)
