package com.example.dailyhabittrackingapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dailyhabittrackingapp.AppContainer
import com.example.dailyhabittrackingapp.data.legacy.ImportResult
import com.example.dailyhabittrackingapp.domain.model.SessionState
import com.example.dailyhabittrackingapp.domain.model.UserSettings
import com.example.dailyhabittrackingapp.ui.auth.AuthViewModel
import com.example.dailyhabittrackingapp.ui.navigation.AuthNavGraph
import com.example.dailyhabittrackingapp.ui.navigation.MainNavGraph
import com.example.dailyhabittrackingapp.ui.theme.DailyHabitTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun DailyHabitApp(
    container: AppContainer,
    notificationEvents: Flow<Long> = emptyFlow()
) {
    val authViewModel: AuthViewModel = viewModel(
        factory = remember(container) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    AuthViewModel(container.authRepository) as T
            }
        }
    )
    var retryToken by remember { mutableIntStateOf(0) }
    var initialization by remember { mutableStateOf<InitializationState>(InitializationState.Loading) }

    LaunchedEffect(container, retryToken) {
        initialization = InitializationState.Loading
        initialization = when (val result = runCatching { container.initialize() }.getOrElse {
            ImportResult.Failed("数据准备失败", it)
        }) {
            is ImportResult.Failed -> InitializationState.Failed(result.reason)
            else -> {
                authViewModel.restoreSession()
                InitializationState.Ready
            }
        }
    }

    when (val init = initialization) {
        InitializationState.Loading -> DailyHabitTheme { StartupScreen("正在准备数据") }
        is InitializationState.Failed -> DailyHabitTheme {
            StartupErrorScreen(init.message) { retryToken++ }
        }
        InitializationState.Ready -> {
            val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
            when (val state = sessionState) {
                SessionState.Loading -> DailyHabitTheme { StartupScreen("正在恢复登录状态") }
                SessionState.SignedOut -> DailyHabitTheme { AuthNavGraph(authViewModel) }
                is SessionState.SignedIn -> SignedInApp(
                    container = container,
                    state = state,
                    authViewModel = authViewModel,
                    notificationEvents = notificationEvents
                )
            }
        }
    }
}

@Composable
private fun SignedInApp(
    container: AppContainer,
    state: SessionState.SignedIn,
    authViewModel: AuthViewModel,
    notificationEvents: Flow<Long>
) {
    val settings by container.settingsRepository
        .observeSettings(state.session.userId)
        .collectAsStateWithLifecycle(initialValue = UserSettings(state.session.userId))
    DailyHabitTheme(settings.themeMode) {
        MainNavGraph(
            container = container,
            session = state.session,
            authViewModel = authViewModel,
            notificationEvents = notificationEvents
        )
    }
}

private sealed interface InitializationState {
    data object Loading : InitializationState
    data object Ready : InitializationState
    data class Failed(val message: String) : InitializationState
}

@Composable
private fun StartupScreen(message: String) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun StartupErrorScreen(message: String, onRetry: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("数据准备失败", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            Button(onClick = onRetry, modifier = Modifier.padding(top = 20.dp)) {
                Text("重试")
            }
        }
    }
}
