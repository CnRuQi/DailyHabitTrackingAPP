package com.example.dailyhabittrackingapp.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyhabittrackingapp.data.repository.HabitStatsSource
import com.example.dailyhabittrackingapp.data.repository.SettingsStore
import com.example.dailyhabittrackingapp.domain.model.HabitStats
import com.example.dailyhabittrackingapp.domain.model.SettingsUpdate
import com.example.dailyhabittrackingapp.domain.model.ThemeMode
import com.example.dailyhabittrackingapp.domain.model.UserSettings
import com.example.dailyhabittrackingapp.reminder.ReminderScheduleResult
import com.example.dailyhabittrackingapp.reminder.ReminderController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime

enum class NotificationPermissionState {
    GRANTED,
    DENIED,
    UNKNOWN
}

private const val NOTIFICATION_PERMISSION_ERROR = "通知权限未开启，可以在系统设置中允许"

data class ProfileUiState(
    val username: String,
    val stats: HabitStats = HabitStats(0, 0, 0, 0),
    val settings: UserSettings = UserSettings(0),
    val permissionState: NotificationPermissionState = NotificationPermissionState.UNKNOWN,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class ProfileViewModel(
    private val userId: Long,
    username: String,
    private val habitRepository: HabitStatsSource,
    private val settingsRepository: SettingsStore,
    private val reminderScheduler: ReminderController,
    initialPermissionState: NotificationPermissionState
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ProfileUiState(
            username = username,
            settings = UserSettings(userId),
            permissionState = initialPermissionState
        )
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                habitRepository.observeStats(userId),
                settingsRepository.observeSettings(userId)
            ) { stats, settings -> stats to settings }
                .catch { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message ?: "无法加载个人数据") }
                }
                .collect { (stats, settings) ->
                    _uiState.update { it.copy(stats = stats, settings = settings, isLoading = false) }
                }
        }
    }

    fun onPermissionStateChanged(granted: Boolean) {
        _uiState.update {
            it.copy(
                permissionState = if (granted) NotificationPermissionState.GRANTED else NotificationPermissionState.DENIED,
                errorMessage = if (granted) null else NOTIFICATION_PERMISSION_ERROR
            )
        }
        if (granted) setReminderEnabled(true)
    }

    fun refreshPermissionState(granted: Boolean) {
        _uiState.update {
            it.copy(
                permissionState = if (granted) NotificationPermissionState.GRANTED else NotificationPermissionState.DENIED,
                errorMessage = if (granted && it.errorMessage == NOTIFICATION_PERMISSION_ERROR) null else it.errorMessage
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            updateSettings(SettingsUpdate(themeMode = mode))
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) {
                updateSettings(SettingsUpdate(reminderEnabled = false))
                reminderScheduler.cancel(userId)
                return@launch
            }
            val time = parseReminderTime(_uiState.value.settings.reminderTime)
            when (val result = reminderScheduler.schedule(userId, time)) {
                ReminderScheduleResult.Scheduled,
                ReminderScheduleResult.ScheduledInexactly -> {
                    updateSettings(SettingsUpdate(reminderEnabled = true))
                    if (result == ReminderScheduleResult.ScheduledInexactly) {
                        _uiState.update { it.copy(errorMessage = "提醒已开启，系统将在合适时间发送") }
                    }
                }
                is ReminderScheduleResult.Failed -> {
                    _uiState.update { it.copy(errorMessage = "提醒开启失败，请稍后重试") }
                }
            }
        }
    }

    fun updateReminderTime(time: String) {
        val parsed = runCatching { LocalTime.parse(time) }.getOrNull() ?: return
        viewModelScope.launch {
            updateSettings(SettingsUpdate(reminderTime = parsed.toString()))
            if (_uiState.value.settings.reminderEnabled) reminderScheduler.schedule(userId, parsed)
        }
    }

    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    private suspend fun updateSettings(update: SettingsUpdate) {
        runCatching { settingsRepository.updateSettings(userId, update) }
            .onFailure { error -> _uiState.update { it.copy(errorMessage = error.message ?: "保存设置失败") } }
    }

    private fun parseReminderTime(value: String): LocalTime =
        runCatching { LocalTime.parse(value) }.getOrDefault(LocalTime.of(20, 0))
}
