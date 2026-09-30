package com.example.bitelog.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.bitelog.BiteLogApp
import com.example.bitelog.MainActivity
import com.example.bitelog.R
import com.example.bitelog.utils.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BiteLogApp
        when (intent.action) {
            // Alarms don't survive a reboot or an app update.
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED ->
                ReminderScheduler.scheduleAll(context, app.settings.reminders.value)

            ACTION_REMIND -> {
                val reminder = Reminder.fromId(intent.getIntExtra(EXTRA_REMINDER_ID, -1)) ?: return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // One-shot alarm: queue tomorrow's before anything else can fail.
                        ReminderScheduler.apply(context, reminder, app.settings.reminders.value.getValue(reminder))
                        if (!alreadyLogged(app, reminder)) show(context, reminder)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private suspend fun alreadyLogged(app: BiteLogApp, reminder: Reminder): Boolean {
        val now = System.currentTimeMillis()
        return when (reminder) {
            Reminder.LUNCH, Reminder.DINNER -> app.repository.countMealsSince(now - 3 * 3_600_000L) > 0
            Reminder.CHECK_IN -> app.repository.countWellbeingSince(DateUtils.startOfDay(now)) > 0
        }
    }

    private fun show(context: Context, reminder: Reminder) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_DESTINATION, reminder.destination)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val contentIntent = PendingIntent.getActivity(
            context, reminder.id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(reminder.title)
            .setContentText(reminder.text)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(reminder.id, notification)
        } catch (e: SecurityException) {
            // Notification permission was revoked between the check and the call.
        }
    }

    companion object {
        const val ACTION_REMIND = "com.example.bitelog.action.REMIND"
        const val EXTRA_REMINDER_ID = "reminder_id"
        private const val CHANNEL_ID = "reminders"
    }
}
