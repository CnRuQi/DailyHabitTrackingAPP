package com.example.dailyhabittrackingapp.reminder

import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSchedulerTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun reminderBeforeCurrentTimeMovesToTomorrow() {
        val now = ZonedDateTime.of(2026, 9, 15, 20, 1, 0, 0, zone)

        val result = nextReminderAt(now, LocalTime.of(20, 0))

        assertEquals("2026-09-16T20:00+08:00[Asia/Shanghai]", result.toString())
    }

    @Test
    fun reminderLaterTodayStaysOnToday() {
        val now = ZonedDateTime.of(2026, 9, 15, 19, 59, 0, 0, zone)

        val result = nextReminderAt(now, LocalTime.of(20, 0))

        assertEquals("2026-09-15T20:00+08:00[Asia/Shanghai]", result.toString())
    }

    @Test
    fun reminderAtTheExactMinuteMovesToTheNextDay() {
        val now = ZonedDateTime.of(2026, 9, 15, 20, 0, 0, 0, zone)

        val result = nextReminderAt(now, LocalTime.of(20, 0))

        assertEquals("2026-09-16T20:00+08:00[Asia/Shanghai]", result.toString())
    }
}
