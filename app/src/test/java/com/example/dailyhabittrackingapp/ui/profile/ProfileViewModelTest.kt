@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyhabittrackingapp.ui.profile

import com.example.dailyhabittrackingapp.data.repository.HabitStatsSource
import com.example.dailyhabittrackingapp.data.repository.SettingsStore
import com.example.dailyhabittrackingapp.domain.model.HabitStats
import com.example.dailyhabittrackingapp.domain.model.SettingsUpdate
import com.example.dailyhabittrackingapp.domain.model.ThemeMode
import com.example.dailyhabittrackingapp.domain.model.UserSettings
import com.example.dailyhabittrackingapp.reminder.ReminderController
import com.example.dailyhabittrackingapp.reminder.ReminderScheduleResult
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProfileViewModelTest {
    private lateinit var dispatcher: TestDispatcher

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsStatsAndSettingsForTheCurrentUser() = runTest(dispatcher) {
        val settings = FakeSettingsStore(9)
        val viewModel = createViewModel(settings = settings)

        advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.stats.totalHabits)
        assertEquals(ThemeMode.SYSTEM, viewModel.uiState.value.settings.themeMode)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun refreshingPermissionDoesNotEnableReminder() = runTest(dispatcher) {
        val settings = FakeSettingsStore(9)
        val reminders = FakeReminderController()
        val viewModel = createViewModel(
            settings = settings,
            reminders = reminders,
            initialPermissionState = NotificationPermissionState.DENIED
        )
        advanceUntilIdle()

        viewModel.refreshPermissionState(granted = true)

        assertEquals(NotificationPermissionState.GRANTED, viewModel.uiState.value.permissionState)
        assertFalse(settings.value.reminderEnabled)
        assertTrue(reminders.scheduled.isEmpty())
    }

    @Test
    fun grantingPermissionEnablesAndSchedulesReminder() = runTest(dispatcher) {
        val settings = FakeSettingsStore(9)
        val reminders = FakeReminderController()
        val viewModel = createViewModel(settings = settings, reminders = reminders)
        advanceUntilIdle()

        viewModel.onPermissionStateChanged(granted = true)
        advanceUntilIdle()

        assertTrue(settings.value.reminderEnabled)
        assertEquals(listOf(9L to LocalTime.of(20, 0)), reminders.scheduled)
    }

    private fun createViewModel(
        settings: FakeSettingsStore = FakeSettingsStore(9),
        reminders: FakeReminderController = FakeReminderController(),
        initialPermissionState: NotificationPermissionState = NotificationPermissionState.GRANTED
    ) = ProfileViewModel(
        userId = 9,
        username = "alice",
        habitRepository = FakeHabitStatsSource(),
        settingsRepository = settings,
        reminderScheduler = reminders,
        initialPermissionState = initialPermissionState
    )

    private class FakeHabitStatsSource : HabitStatsSource {
        override fun observeStats(userId: Long): Flow<HabitStats> = MutableStateFlow(
            HabitStats(totalHabits = 3, totalCheckIns = 12, completedToday = 2, maxStreak = 8)
        )
    }

    private class FakeSettingsStore(userId: Long) : SettingsStore {
        val state = MutableStateFlow(UserSettings(userId))
        val value: UserSettings get() = state.value

        override fun observeSettings(userId: Long): Flow<UserSettings> = state

        override suspend fun updateSettings(userId: Long, update: SettingsUpdate): UserSettings {
            val current = state.value
            val next = current.copy(
                themeMode = update.themeMode ?: current.themeMode,
                reminderEnabled = update.reminderEnabled ?: current.reminderEnabled,
                reminderTime = update.reminderTime ?: current.reminderTime
            )
            state.value = next
            return next
        }
    }

    private class FakeReminderController : ReminderController {
        val scheduled = mutableListOf<Pair<Long, LocalTime>>()

        override fun schedule(userId: Long, time: LocalTime): ReminderScheduleResult {
            scheduled += userId to time
            return ReminderScheduleResult.Scheduled
        }

        override fun cancel(userId: Long) = Unit
    }
}
