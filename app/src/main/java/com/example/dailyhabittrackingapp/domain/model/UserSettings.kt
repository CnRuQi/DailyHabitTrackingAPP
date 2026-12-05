package com.example.dailyhabittrackingapp.domain.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserSettings(
    val userId: Long,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reminderEnabled: Boolean = false,
    val reminderTime: String = "20:00"
)

data class SettingsUpdate(
    val themeMode: ThemeMode? = null,
    val reminderEnabled: Boolean? = null,
    val reminderTime: String? = null
)
