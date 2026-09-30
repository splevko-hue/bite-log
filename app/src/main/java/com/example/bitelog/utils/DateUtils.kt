package com.example.bitelog.utils

import android.content.Context
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

object DateUtils {
    private fun timePattern(context: Context) =
        if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"

    private fun todayFormat(context: Context) =
        SimpleDateFormat(timePattern(context), Locale.getDefault())

    private fun fullFormat(context: Context) =
        SimpleDateFormat("MMM d, ${timePattern(context)}", Locale.getDefault())

    private val dateOnlyFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    private fun timeOnlyFormat(context: Context) =
        SimpleDateFormat(timePattern(context), Locale.getDefault())

    private fun fullDateTimeFormat(context: Context) =
        SimpleDateFormat("MMM d, yyyy ${timePattern(context)}", Locale.getDefault())

    fun formatTimestamp(millis: Long, context: Context): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val todayCal = Calendar.getInstance()
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

        return when {
            isSameDay(cal, todayCal) -> "Today, ${todayFormat(context).format(Date(millis))}"
            isSameDay(cal, yesterdayCal) -> "Yesterday, ${todayFormat(context).format(Date(millis))}"
            else -> fullFormat(context).format(Date(millis))
        }
    }

    fun formatDate(millis: Long): String = dateOnlyFormat.format(Date(millis))
    fun formatDayHeader(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return when {
            isSameDay(cal, today) -> "Today"
            isSameDay(cal, yesterday) -> "Yesterday"
            cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) ->
                SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(millis))
            else -> SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date(millis))
        }
    }

    fun formatWeekday(millis: Long): String = SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(millis))
    fun formatTime(millis: Long, context: Context): String = timeOnlyFormat(context).format(Date(millis))
    fun formatDateTime(millis: Long, context: Context): String = fullDateTimeFormat(context).format(Date(millis))

    fun mealLabel(millis: Long): String =
        when (Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)) {
            in 5..10 -> "Breakfast"
            in 11..16 -> "Lunch"
            in 18..23 -> "Dinner"
            else -> "Snack"
        }

    fun formatDurationHours(startMillis: Long, endMillis: Long): String {
        val diff = endMillis - startMillis
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun addDays(millis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    fun dayOfYear(): Int {
        return Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    }
}
