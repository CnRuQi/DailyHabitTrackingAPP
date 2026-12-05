@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyhabittrackingapp.ui.auth

import com.example.dailyhabittrackingapp.data.repository.AuthGateway
import com.example.dailyhabittrackingapp.data.repository.AuthResult
import com.example.dailyhabittrackingapp.domain.model.Session
import com.example.dailyhabittrackingapp.domain.model.SessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

class AuthViewModelTest {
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
    fun emptyLoginIsRejectedBeforeCallingRepository() = runTest(dispatcher) {
        val gateway = FakeAuthGateway()
        val viewModel = AuthViewModel(gateway)

        viewModel.login()

        assertEquals("请输入用户名", viewModel.uiState.value.errorMessage)
        assertEquals(0, gateway.loginCalls)
    }

    @Test
    fun successfulLoginUpdatesSessionAndStopsSubmitting() = runTest(dispatcher) {
        val gateway = FakeAuthGateway()
        val viewModel = AuthViewModel(gateway)
        viewModel.onUsernameChanged("alice")
        viewModel.onPasswordChanged("secret")

        viewModel.login()
        advanceUntilIdle()

        assertEquals(SessionState.SignedIn(Session(7, "alice")), gateway.sessionState.value)
        assertFalse(viewModel.uiState.value.isSubmitting)
        assertEquals(1, gateway.loginCalls)
    }

    @Test
    fun logoutClearsFormBeforeReturningToSignedOutState() = runTest(dispatcher) {
        val gateway = FakeAuthGateway()
        val viewModel = AuthViewModel(gateway)
        viewModel.onUsernameChanged("alice")
        viewModel.onPasswordChanged("secret")

        viewModel.logout()
        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.username)
        assertEquals("", viewModel.uiState.value.password)
        assertTrue(gateway.logoutCalled)
        assertEquals(SessionState.SignedOut, gateway.sessionState.value)
    }

    private class FakeAuthGateway : AuthGateway {
        private val state = MutableStateFlow<SessionState>(SessionState.SignedOut)
        override val sessionState: StateFlow<SessionState> = state.asStateFlow()
        var loginCalls = 0
        var logoutCalled = false

        override suspend fun restoreSession() = Unit

        override suspend fun register(username: String, password: CharArray): AuthResult {
            password.fill('\u0000')
            return AuthResult.Success(Session(7, username))
        }

        override suspend fun login(
            username: String,
            password: CharArray,
            remember: Boolean
        ): AuthResult {
            loginCalls++
            password.fill('\u0000')
            val session = Session(7, username)
            state.value = SessionState.SignedIn(session)
            return AuthResult.Success(session)
        }

        override suspend fun logout() {
            logoutCalled = true
            state.value = SessionState.SignedOut
        }
    }
}
