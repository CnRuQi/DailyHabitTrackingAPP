package com.example.dailyhabittrackingapp.data.repository

import com.example.dailyhabittrackingapp.data.local.CheckInEntity
import com.example.dailyhabittrackingapp.data.local.HabitEntity
import com.example.dailyhabittrackingapp.data.local.UserEntity
import com.example.dailyhabittrackingapp.data.local.UserSettingsEntity
import com.example.dailyhabittrackingapp.domain.model.CheckIn
import com.example.dailyhabittrackingapp.domain.model.Habit
import com.example.dailyhabittrackingapp.domain.model.ThemeMode
import com.example.dailyhabittrackingapp.domain.model.User
import com.example.dailyhabittrackingapp.domain.model.UserSettings
import java.time.LocalDate

internal fun UserEntity.toDomain(): User = User(id = id, username = username)

internal fun HabitEntity.toDomain(
    isFinishedToday: Boolean,
    streak: Int
): Habit = Habit(
    id = id,
    userId = userId,
    title = title,
    content = content,
    imageUri = imageUri,
    date = date,
    time = time,
    isFinishedToday = isFinishedToday,
    streak = streak
)

internal fun CheckInEntity.toDomainOrNull(): CheckIn? = runCatching {
    CheckIn(
        id = id,
        userId = userId,
        habitId = habitId,
        date = LocalDate.parse(checkinDate)
    )
}.getOrNull()

internal fun UserSettingsEntity.toDomain(): UserSettings = UserSettings(
    userId = userId,
    themeMode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM),
    reminderEnabled = reminderEnabled,
    reminderTime = reminderTime
)

internal fun UserSettings.toEntity(): UserSettingsEntity = UserSettingsEntity(
    userId = userId,
    themeMode = themeMode.name,
    reminderEnabled = reminderEnabled,
    reminderTime = reminderTime
)
