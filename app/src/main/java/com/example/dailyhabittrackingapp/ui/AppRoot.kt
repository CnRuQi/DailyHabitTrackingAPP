package com.example.dailyhabittrackingapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dailyhabittrackingapp.AppContainer
import com.example.dailyhabittrackingapp.data.legacy.ImportResult
import com.example.dailyhabittrackingapp.domain.model.SessionState
import com.example.dailyhabittrackingapp.domain.model.ThemeMode
import com.example.dailyhabittrackingapp.ui.auth.AuthViewModel
import com.example.dailyhabittrackingapp.ui.navigation.AuthNavGraph
import com.example.dailyhabittrackingapp.ui.navigation.MainNavGraph
import com.example.dailyhabittrackingapp.ui.theme.DailyHabitTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()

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

    // ThemeMode 全局唯一事实源：未登录恒为 SYSTEM；SignedIn 时订阅该用户 UserSettings.themeMode。
    // 根节点一次性转换成 dark: Boolean，用同一套 colors/textStyles 包覆启动态、登录态与主界面全部内容。
    val signedInUserId = (sessionState as? SessionState.SignedIn)?.session?.userId
    val themeModeFlow = remember(container, signedInUserId) {
        if (signedInUserId != null) {
            container.settingsRepository.observeSettings(signedInUserId).map { it.themeMode }
        } else {
            flowOf(ThemeMode.SYSTEM)
        }
    }
    val themeMode by themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)

    DailyHabitTheme(themeMode = themeMode) {
        when (val init = initialization) {
            InitializationState.Loading -> StartupScreen("正在准备数据")
            is InitializationState.Failed -> StartupErrorScreen(init.message) { retryToken++ }
            InitializationState.Ready -> when (val state = sessionState) {
                SessionState.Loading -> StartupScreen("正在恢复登录状态")
                SessionState.SignedOut -> AuthNavGraph(authViewModel)
                is SessionState.SignedIn -> MainNavGraph(
                    container = container,
                    session = state.session,
                    authViewModel = authViewModel,
                    notificationEvents = notificationEvents
                )
            }
        }
    }
}

private sealed interface InitializationState {
    data object Loading : InitializationState
    data object Ready : InitializationState
    data class Failed(val message: String) : InitializationState
}

@Composable
private fun StartupScreen(message: String) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MiuixTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(progress = null, size = 40.dp, strokeWidth = 4.dp)
            Text(
                text = message,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                modifier = Modifier.padding(top = 20.dp)
            )
        }
    }
}

@Composable
private fun StartupErrorScreen(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.errorContainer,
                contentColor = MiuixTheme.colorScheme.onErrorContainer
            ),
            insideMargin = androidx.compose.foundation.layout.PaddingValues(24.dp)
        ) {
            Text(
                text = "数据准备失败",
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.onErrorContainer
            )
            Text(
                text = message,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(top = 12.dp)
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 20.dp)
            ) {
                Text("重试", color = MiuixTheme.colorScheme.onPrimary)
            }
        }
    }
}
