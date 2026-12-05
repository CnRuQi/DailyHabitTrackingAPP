package com.example.dailyhabittrackingapp.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.app.NotificationManagerCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.dailyhabittrackingapp.AppContainer
import com.example.dailyhabittrackingapp.domain.model.Session
import com.example.dailyhabittrackingapp.reminder.ReminderScheduler
import com.example.dailyhabittrackingapp.ui.auth.AuthViewModel
import com.example.dailyhabittrackingapp.ui.habit.HabitEditorScreen
import com.example.dailyhabittrackingapp.ui.habit.HabitEditorViewModel
import com.example.dailyhabittrackingapp.ui.home.HomeScreen
import com.example.dailyhabittrackingapp.ui.home.HomeViewModel
import com.example.dailyhabittrackingapp.ui.profile.NotificationPermissionState
import com.example.dailyhabittrackingapp.ui.profile.ProfileScreen
import com.example.dailyhabittrackingapp.ui.profile.ProfileViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun MainNavGraph(
    container: AppContainer,
    session: Session,
    authViewModel: AuthViewModel,
    notificationEvents: Flow<Long> = emptyFlow()
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val context = LocalContext.current
    val permissionState = remember {
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            NotificationPermissionState.GRANTED
        } else {
            NotificationPermissionState.DENIED
        }
    }

    LaunchedEffect(notificationEvents, session.userId) {
        notificationEvents.collect { notificationUserId ->
            if (notificationUserId == session.userId) navController.navigateHome()
        }
    }

    Scaffold(
        bottomBar = {
            if (route == AppRoute.Home || route == AppRoute.Profile) {
                NavigationBar {
                    NavigationBarItem(
                        selected = route == AppRoute.Home,
                        onClick = { navController.navigateHome() },
                        icon = { androidx.compose.material3.Icon(Icons.Outlined.Home, contentDescription = null) },
                        label = { Text("首页") },
                        modifier = Modifier.semantics { contentDescription = "首页" }
                    )
                    NavigationBarItem(
                        selected = route == AppRoute.Profile,
                        onClick = {
                            navController.navigate(AppRoute.Profile) {
                                popUpTo(AppRoute.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { androidx.compose.material3.Icon(Icons.Outlined.Person, contentDescription = null) },
                        label = { Text("我的") },
                        modifier = Modifier.semantics { contentDescription = "我的" }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.Home,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            composable(AppRoute.Home) {
                val factory = remember(session.userId) {
                    viewModelFactory { HomeViewModel(session.userId, container.habitRepository) }
                }
                val viewModel: HomeViewModel = viewModel(factory = factory)
                HomeScreen(
                    viewModel = viewModel,
                    username = session.username,
                    onAddHabit = { navController.navigate(AppRoute.AddHabit) },
                    onEditHabit = { navController.navigate(AppRoute.editHabit(it)) }
                )
            }
            composable(AppRoute.Profile) {
                val factory = remember(session.userId) {
                    viewModelFactory {
                        ProfileViewModel(
                            userId = session.userId,
                            username = session.username,
                            habitRepository = container.habitRepository,
                            settingsRepository = container.settingsRepository,
                            reminderScheduler = ReminderScheduler(context),
                            initialPermissionState = permissionState
                        )
                    }
                }
                val viewModel: ProfileViewModel = viewModel(factory = factory)
                ProfileScreen(
                    viewModel = viewModel,
                    onLogout = {
                        ReminderScheduler(context).cancel(session.userId)
                        authViewModel.logout()
                    }
                )
            }
            composable(AppRoute.AddHabit) {
                val factory = remember(session.userId) {
                    viewModelFactory {
                        HabitEditorViewModel(
                            userId = session.userId,
                            habitId = null,
                            repository = container.habitRepository
                        )
                    }
                }
                val viewModel: HabitEditorViewModel = viewModel(factory = factory)
                HabitEditorScreen(
                    viewModel = viewModel,
                    isEditing = false,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
            composable(
                route = AppRoute.EditHabit,
                arguments = listOf(navArgument("habitId") { type = NavType.LongType })
            ) { backStackEntry ->
                val habitId = backStackEntry.arguments?.getLong("habitId") ?: return@composable
                val factory = remember(session.userId, habitId) {
                    viewModelFactory {
                        HabitEditorViewModel(
                            userId = session.userId,
                            habitId = habitId,
                            repository = container.habitRepository
                        )
                    }
                }
                val viewModel: HabitEditorViewModel = viewModel(factory = factory)
                HabitEditorScreen(
                    viewModel = viewModel,
                    isEditing = true,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
        }
    }
}

private fun <T : ViewModel> viewModelFactory(create: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = create() as VM
    }

private fun NavHostController.navigateHome() {
    navigate(AppRoute.Home) {
        popUpTo(AppRoute.Home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
