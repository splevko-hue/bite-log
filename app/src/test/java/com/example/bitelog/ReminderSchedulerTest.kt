package com.example.bitelog

import com.example.bitelog.reminders.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ReminderSchedulerTest {

    private fun at(day: Int, hour: Int, minute: Int): Long = Calendar.getInstance().apply {
        set(2026, Calendar.MARCH, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun `later today stays today`() {
        assertEquals(at(10, 13, 30), ReminderScheduler.nextTrigger(13, 30, at(10, 9, 0)))
    }

    @Test
    fun `already passed today moves to tomorrow`() {
        assertEquals(at(11, 13, 30), ReminderScheduler.nextTrigger(13, 30, at(10, 14, 0)))
    }

    @Test
    fun `exactly now counts as passed`() {
        // The receiver reschedules while its own alarm is firing; it must not re-fire immediately.
        assertEquals(at(11, 13, 30), ReminderScheduler.nextTrigger(13, 30, at(10, 13, 30)))
    }
}
