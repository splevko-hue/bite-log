package com.example.bitelog.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object ReminderScheduler {
    private const val WINDOW_MS = 10 * 60_000L

    fun scheduleAll(context: Context, configs: Map<Reminder, ReminderConfig>) {
        configs.forEach { (reminder, config) -> apply(context, reminder, config) }
    }

    /** Schedules the next occurrence, or cancels it when the reminder is off. */
    fun apply(context: Context, reminder: Reminder, config: ReminderConfig) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = pendingIntent(context, reminder)
        alarmManager.cancel(pendingIntent)
        if (!config.enabled) return
        // A window alarm needs no exact-alarm permission and still fires within ~10 minutes.
        alarmManager.setWindow(
            AlarmManager.RTC_WAKEUP,
            nextTrigger(config.hour, config.minute, System.currentTimeMillis()),
            WINDOW_MS,
            pendingIntent
        )
    }

    fun nextTrigger(hour: Int, minute: Int, now: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    private fun pendingIntent(context: Context, reminder: Reminder): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
            .putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
        return PendingIntent.getBroadcast(
            context, reminder.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
