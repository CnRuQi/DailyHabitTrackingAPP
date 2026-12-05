package com.example.dailyhabittrackingapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyhabittrackingapp.data.repository.HabitRepository
import com.example.dailyhabittrackingapp.domain.model.DeletedHabit
import com.example.dailyhabittrackingapp.domain.model.Habit
import com.example.dailyhabittrackingapp.domain.model.HabitStatus
import com.example.dailyhabittrackingapp.domain.model.TodayProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val habits: List<Habit> = emptyList(),
    val query: String = "",
    val status: HabitStatus = HabitStatus.ALL,
    val todayProgress: TodayProgress = TodayProgress(0, 0),
    val calendarCheckIns: Set<LocalDate> = emptySet(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val pendingDeletedHabit: DeletedHabit? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val userId: Long,
    private val repository: HabitRepository
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val status = MutableStateFlow(HabitStatus.ALL)
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        val filteredHabits = combine(query, status) { text, selectedStatus ->
            text to selectedStatus
        }.distinctUntilChanged().flatMapLatest { (text, selectedStatus) ->
            repository.observeHabits(userId, text, selectedStatus)
        }
        viewModelScope.launch {
            combine(
                filteredHabits,
                repository.observeTodayProgress(userId),
                repository.observeCheckInDates(userId)
            ) { habits, progress, checkIns -> Triple(habits, progress, checkIns) }
                .onStart { _uiState.update { it.copy(isLoading = true) } }
                .catch { error ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "无法加载习惯")
                    }
                }
                .collect { (habits, progress, checkIns) ->
                    _uiState.update {
                        it.copy(
                            habits = habits,
                            todayProgress = progress,
                            calendarCheckIns = checkIns,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
        }
    }

    fun onQueryChanged(value: String) {
        query.value = value
        _uiState.update { it.copy(query = value, errorMessage = null) }
    }

    fun onStatusChanged(value: HabitStatus) {
        status.value = value
        _uiState.update { it.copy(status = value, errorMessage = null) }
    }

    fun onCheckInChanged(habitId: Long, checked: Boolean) {
        val previousHabits = _uiState.value.habits
        val previousHabit = previousHabits.firstOrNull { it.id == habitId } ?: return
        val updatedHabits = previousHabits.map { habit ->
            if (habit.id == habitId) habit.copy(isFinishedToday = checked) else habit
        }
        val progress = _uiState.value.todayProgress
        val nextCompleted = (
            progress.completed +
                (if (checked && !previousHabit.isFinishedToday) 1 else 0) -
                (if (!checked && previousHabit.isFinishedToday) 1 else 0)
            )
            .coerceIn(0, progress.total)
        _uiState.update {
            it.copy(habits = updatedHabits, todayProgress = progress.copy(completed = nextCompleted))
        }
        viewModelScope.launch {
            runCatching { repository.setTodayCheckIn(userId, habitId, checked) }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            habits = previousHabits,
                            todayProgress = progress,
                            errorMessage = error.message ?: "保存打卡失败"
                        )
                    }
                }
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteHabit(userId, habitId) }
                .onSuccess { deleted ->
                    if (deleted != null) {
                        _uiState.update {
                            it.copy(
                                pendingDeletedHabit = deleted,
                                snackbarMessage = "已删除「${deleted.habit.title}」"
                            )
                        }
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message ?: "删除失败") }
                }
        }
    }

    fun undoLastDelete() {
        val deleted = _uiState.value.pendingDeletedHabit ?: return
        _uiState.update { it.copy(pendingDeletedHabit = null, snackbarMessage = null) }
        viewModelScope.launch {
            runCatching { repository.restoreDeletedHabit(userId, deleted) }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message ?: "撤销删除失败") }
                }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun resetToday() {
        viewModelScope.launch {
            runCatching { repository.resetToday(userId) }
                .onSuccess { _uiState.update { it.copy(snackbarMessage = "今日打卡已重置") } }
                .onFailure { error -> _uiState.update { it.copy(errorMessage = error.message ?: "重置失败") } }
        }
    }
}
