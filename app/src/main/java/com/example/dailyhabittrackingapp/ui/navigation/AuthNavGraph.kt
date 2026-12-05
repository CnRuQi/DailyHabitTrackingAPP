package com.example.dailyhabittrackingapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.dailyhabittrackingapp.ui.auth.AuthEvent
import com.example.dailyhabittrackingapp.ui.auth.AuthViewModel
import com.example.dailyhabittrackingapp.ui.auth.LoginScreen
import com.example.dailyhabittrackingapp.ui.auth.RegisterScreen

@Composable
fun AuthNavGraph(viewModel: AuthViewModel) {
    val navController = rememberNavController()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthEvent.Registered) {
                navController.navigate(AppRoute.Login) {
                    popUpTo(AppRoute.Register) { inclusive = true }
                }
            }
        }
    }
    NavHost(navController = navController, startDestination = AppRoute.Login) {
        composable(AppRoute.Login) {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LoginScreen(
                state = state,
                onUsernameChanged = viewModel::onUsernameChanged,
                onPasswordChanged = viewModel::onPasswordChanged,
                onRememberChanged = viewModel::onRememberChanged,
                onLogin = viewModel::login,
                onRegister = {
                    viewModel.prepareRegister()
                    navController.navigate(AppRoute.Register)
                }
            )
        }
        composable(AppRoute.Register) {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            RegisterScreen(
                state = state,
                onUsernameChanged = viewModel::onUsernameChanged,
                onPasswordChanged = viewModel::onPasswordChanged,
                onConfirmationChanged = viewModel::onConfirmationChanged,
                onRegister = viewModel::register,
                onBack = {
                    viewModel.prepareLogin()
                    navController.popBackStack()
                }
            )
        }
    }
}
