package com.example.bitelog.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bitelog.ui.theme.OnBackground
import com.example.bitelog.ui.theme.OnSurfaceVariant
import com.example.bitelog.ui.theme.Primary
import com.example.bitelog.ui.theme.SurfaceVariant
import com.example.bitelog.utils.DateUtils
import java.util.*

/**
 * Two-chip row: [🕐 2:30 PM] taps to change time only, [📅 Today] taps to change date only.
 * Time is the primary / prominent action since most entries are logged for today.
 */
@Composable
fun DateTimePickerRow(
    timestamp: Long,
    accentColor: androidx.compose.ui.graphics.Color = Primary,
    onTimestampChange: (Long) -> Unit
) {
    val context = LocalContext.current
    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }

    val isToday = run {
        val today = Calendar.getInstance()
        cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    }
    val dateLabel = if (isToday) "Today" else DateUtils.formatDate(timestamp)
    val timeLabel = DateUtils.formatTime(timestamp, context)

    fun openTimePicker() {
        TimePickerDialog(
            context,
            { _, hour, minute ->
                cal.set(Calendar.HOUR_OF_DAY, hour)
                cal.set(Calendar.MINUTE, minute)
                onTimestampChange(cal.timeInMillis)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            DateFormat.is24HourFormat(context)
        ).show()
    }

    fun openDatePicker() {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                cal.set(year, month, day)
                onTimestampChange(cal.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Date chip — left
        Surface(
            modifier = Modifier
                .weight(1f)
                .clickable { openDatePicker() },
            shape = RoundedCornerShape(12.dp),
            color = SurfaceVariant,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Filled.CalendarMonth,
                    contentDescription = "Change date",
                    tint = if (isToday) OnSurfaceVariant else accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isToday) OnSurfaceVariant else OnBackground,
                    fontWeight = if (isToday) FontWeight.Normal else FontWeight.SemiBold
                )
            }
        }

        // Time chip — right, primary, wider
        Surface(
            modifier = Modifier
                .weight(1.4f)
                .clickable { openTimePicker() },
            shape = RoundedCornerShape(12.dp),
            color = SurfaceVariant,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = "Change time", tint = accentColor, modifier = Modifier.size(20.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = OnBackground
                )
            }
        }
    }
}
