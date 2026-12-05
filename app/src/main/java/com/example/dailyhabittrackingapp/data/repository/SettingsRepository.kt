package com.example.dailyhabittrackingapp.data.repository

import com.example.dailyhabittrackingapp.data.local.UserSettingsDao
import com.example.dailyhabittrackingapp.domain.model.SettingsUpdate
import com.example.dailyhabittrackingapp.domain.model.ThemeMode
import com.example.dailyhabittrackingapp.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface SettingsStore {
    fun observeSettings(userId: Long): Flow<UserSettings>
    suspend fun updateSettings(userId: Long, update: SettingsUpdate): UserSettings
}

class SettingsRepository(private val settingsDao: UserSettingsDao) : SettingsStore {
    override fun observeSettings(userId: Long): Flow<UserSettings> = settingsDao.observe(userId)
        .map { entity -> entity?.toDomain() ?: UserSettings(userId) }
        .distinctUntilChanged()

    override suspend fun updateSettings(userId: Long, update: SettingsUpdate): UserSettings {
        val current = settingsDao.find(userId)?.toDomain() ?: UserSettings(userId)
        val next = current.copy(
            themeMode = update.themeMode ?: current.themeMode,
            reminderEnabled = update.reminderEnabled ?: current.reminderEnabled,
            reminderTime = update.reminderTime ?: current.reminderTime
        )
        settingsDao.upsert(next.toEntity())
        return next
    }
}
