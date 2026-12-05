package com.example.dailyhabittrackingapp.data.repository

import com.example.dailyhabittrackingapp.data.local.UserDao
import com.example.dailyhabittrackingapp.data.local.UserEntity
import com.example.dailyhabittrackingapp.data.security.PasswordHasher
import com.example.dailyhabittrackingapp.domain.model.Session
import com.example.dailyhabittrackingapp.domain.model.SessionState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

interface SessionStore {
    suspend fun read(): Session?
    suspend fun write(session: Session)
    suspend fun clear()
}

sealed interface AuthResult {
    data class Success(val session: Session) : AuthResult
    data object InvalidInput : AuthResult
    data object UsernameTaken : AuthResult
    data object InvalidCredentials : AuthResult
    data class Failure(val error: Throwable) : AuthResult
}

interface AuthGateway {
    val sessionState: StateFlow<SessionState>

    suspend fun restoreSession()
    suspend fun register(username: String, password: CharArray): AuthResult
    suspend fun login(username: String, password: CharArray, remember: Boolean = true): AuthResult
    suspend fun logout()
}

class AuthRepository(
    private val userDao: UserDao,
    private val sessionStore: SessionStore
) : AuthGateway {
    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    override val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    override suspend fun restoreSession() {
        if (_sessionState.value !is SessionState.Loading) return
        _sessionState.value = runCatching { sessionStore.read() }
            .fold(
                onSuccess = { session ->
                    session?.let { saved ->
                        userDao.findById(saved.userId)
                            ?.takeIf { it.username == saved.username }
                            ?.let { SessionState.SignedIn(saved) }
                    } ?: SessionState.SignedOut
                },
                onFailure = { SessionState.SignedOut }
            )
    }

    override suspend fun register(username: String, password: CharArray): AuthResult =
        withContext(Dispatchers.IO) {
            val normalizedUsername = username.trim()
            if (normalizedUsername.isEmpty() || password.isEmpty()) {
                password.fill('\u0000')
                return@withContext AuthResult.InvalidInput
            }
            try {
                if (userDao.findByUsername(normalizedUsername) != null) {
                    return@withContext AuthResult.UsernameTaken
                }
                val digest = PasswordHasher.hash(password)
                val id = userDao.insert(
                    UserEntity(
                        username = normalizedUsername,
                        passwordHash = digest.hash,
                        passwordSalt = digest.salt
                    )
                )
                if (id == -1L) AuthResult.UsernameTaken
                else AuthResult.Success(Session(id, normalizedUsername))
            } catch (error: Throwable) {
                AuthResult.Failure(error)
            } finally {
                password.fill('\u0000')
            }
        }

    override suspend fun login(
        username: String,
        password: CharArray,
        remember: Boolean
    ): AuthResult = withContext(Dispatchers.IO) {
        val normalizedUsername = username.trim()
        if (normalizedUsername.isEmpty() || password.isEmpty()) {
            password.fill('\u0000')
            return@withContext AuthResult.InvalidInput
        }
        try {
            val user = userDao.findByUsername(normalizedUsername)
            val valid = user != null && PasswordHasher.verify(
                password,
                com.example.dailyhabittrackingapp.data.security.PasswordDigest(
                    salt = user.passwordSalt,
                    hash = user.passwordHash
                )
            )
            if (!valid) {
                AuthResult.InvalidCredentials
            } else {
                val session = Session(user.id, user.username)
                if (remember) sessionStore.write(session) else sessionStore.clear()
                _sessionState.value = SessionState.SignedIn(session)
                AuthResult.Success(session)
            }
        } catch (error: Throwable) {
            AuthResult.Failure(error)
        } finally {
            password.fill('\u0000')
        }
    }

    suspend fun login(username: String, password: CharArray): AuthResult =
        login(username, password, remember = true)

    override suspend fun logout() {
        withContext(Dispatchers.IO) { sessionStore.clear() }
        _sessionState.value = SessionState.SignedOut
    }
}
