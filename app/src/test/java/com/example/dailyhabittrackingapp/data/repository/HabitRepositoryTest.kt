package com.example.dailyhabittrackingapp.data.repository

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HabitRepositoryTest {
    private val today = LocalDate.of(2026, 9, 15)

    @Test
    fun streakStartsTodayWhenTodayIsChecked() {
        val dates = setOf(today, today.minusDays(1), today.minusDays(2))

        assertEquals(3, HabitRepository.calculateStreak(dates, today))
    }

    @Test
    fun streakCanContinueFromYesterdayWhenTodayIsNotChecked() {
        val dates = setOf(today.minusDays(1), today.minusDays(2))

        assertEquals(2, HabitRepository.calculateStreak(dates, today))
    }

    @Test
    fun maxStreakFindsHistoricalRun() {
        val dates = setOf(
            today.minusDays(10),
            today.minusDays(9),
            today.minusDays(8),
            today.minusDays(2),
            today.minusDays(1)
        )

        assertEquals(3, HabitRepository.calculateMaxStreak(dates))
    }

    @Test
    fun missingDatesProduceZeroStreak() {
        assertEquals(0, HabitRepository.calculateStreak(emptySet(), today))
    }
}
