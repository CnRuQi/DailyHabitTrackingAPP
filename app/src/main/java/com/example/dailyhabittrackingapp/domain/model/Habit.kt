package com.example.dailyhabittrackingapp.domain.model

import java.time.LocalDate

enum class HabitStatus {
    ALL,
    UNFINISHED,
    FINISHED
}

data class Habit(
    val id: Long,
    val userId: Long,
    val title: String,
    val content: String,
    val imageUri: String?,
    val date: String,
    val time: String,
    val isFinishedToday: Boolean = false,
    val streak: Int = 0
)

data class HabitInput(
    val title: String,
    val content: String = "",
    val imageUri: String? = null,
    val date: String,
    val time: String
)

data class CheckIn(
    val id: Long,
    val userId: Long,
    val habitId: Long,
    val date: LocalDate
)

data class DeletedHabit(
    val habit: Habit,
    val checkIns: List<CheckIn>
)

data class TodayProgress(
    val completed: Int,
    val total: Int
) {
    val percentage: Int
        get() = if (total == 0) 0 else (completed * 100 / total)
}

data class HabitStats(
    val totalHabits: Int,
    val totalCheckIns: Int,
    val completedToday: Int,
    val maxStreak: Int
)
