package com.example.dailyhabittrackingapp.ui.habit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyhabittrackingapp.data.repository.HabitRepository
import com.example.dailyhabittrackingapp.domain.model.HabitInput
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class HabitEditorUiState(
    val title: String = "",
    val content: String = "",
    val imageUri: String? = null,
    val date: String = LocalDate.now().toString(),
    val time: String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

sealed interface SaveResult {
    data object Saved : SaveResult
}

class HabitEditorViewModel(
    private val userId: Long,
    private val habitId: Long?,
    private val repository: HabitRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(HabitEditorUiState(isLoading = habitId != null))
    val uiState: StateFlow<HabitEditorUiState> = _uiState.asStateFlow()
    private val _events = MutableSharedFlow<SaveResult>(extraBufferCapacity = 1)
    val events: SharedFlow<SaveResult> = _events.asSharedFlow()

    init {
        if (habitId != null) loadHabit(habitId)
    }

    fun onTitleChanged(value: String) = _uiState.update { it.copy(title = value, errorMessage = null) }
    fun onContentChanged(value: String) = _uiState.update { it.copy(content = value, errorMessage = null) }
    fun onImageUriChanged(value: String?) = _uiState.update { it.copy(imageUri = value, errorMessage = null) }
    fun onDateChanged(value: String) = _uiState.update { it.copy(date = value, errorMessage = null) }
    fun onTimeChanged(value: String) = _uiState.update { it.copy(time = value, errorMessage = null) }
    fun showError(message: String) = _uiState.update { it.copy(errorMessage = message) }

    fun save() {
        val current = _uiState.value
        if (current.title.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "请输入习惯名称") }
            return
        }
        if (current.isSaving || current.isLoading) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                val input = HabitInput(
                    title = current.title,
                    content = current.content,
                    imageUri = current.imageUri,
                    date = current.date,
                    time = current.time
                )
                if (habitId == null) repository.addHabit(userId, input)
                else checkNotNull(repository.updateHabit(userId, habitId, input).takeIf { it })
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false) }
                _events.tryEmit(SaveResult.Saved)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = error.message ?: "保存失败")
                }
            }
        }
    }

    private fun loadHabit(id: Long) {
        viewModelScope.launch {
            runCatching { repository.findHabit(userId, id) }
                .fold(
                    onSuccess = { habit ->
                        if (habit == null) {
                            _uiState.update { it.copy(isLoading = false, errorMessage = "找不到这条习惯") }
                        } else {
                            _uiState.value = HabitEditorUiState(
                                title = habit.title,
                                content = habit.content,
                                imageUri = habit.imageUri,
                                date = habit.date,
                                time = habit.time,
                                isLoading = false
                            )
                        }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(isLoading = false, errorMessage = error.message ?: "加载习惯失败")
                        }
                    }
                )
            }
    }
}
