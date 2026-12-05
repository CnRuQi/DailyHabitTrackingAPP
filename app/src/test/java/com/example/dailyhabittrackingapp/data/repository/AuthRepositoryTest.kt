package com.example.dailyhabittrackingapp.data.repository

import com.example.dailyhabittrackingapp.data.local.UserEntity
import com.example.dailyhabittrackingapp.data.local.UserDao
import com.example.dailyhabittrackingapp.domain.model.Session
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryTest {
    @Test
    fun registerHashesPasswordAndLoginRestoresSession() = runBlocking {
        val users = FakeUserDao()
        val store = FakeSessionStore()
        val repository = AuthRepository(users, store)

        val registration = repository.register(" alice ", "secret".toCharArray())
        val login = repository.login("alice", "secret".toCharArray())

        assertTrue(registration is AuthResult.Success)
        assertTrue(login is AuthResult.Success)
        assertEquals("alice", users.users.single().username)
        assertNotEquals("secret", users.users.single().passwordHash)
        assertNotEquals("secret", users.users.single().passwordSalt)
        assertEquals(Session(1, "alice"), store.session)
    }

    @Test
    fun duplicateUsernameAndWrongPasswordAreRejected() = runBlocking {
        val users = FakeUserDao()
        val repository = AuthRepository(users, FakeSessionStore())

        repository.register("alice", "secret".toCharArray())

        assertEquals(AuthResult.UsernameTaken, repository.register("alice", "other".toCharArray()))
        assertEquals(
            AuthResult.InvalidCredentials,
            repository.login("alice", "wrong".toCharArray())
        )
    }

    private class FakeUserDao : UserDao {
        val users = mutableListOf<UserEntity>()

        override suspend fun findByUsername(username: String): UserEntity? =
            users.firstOrNull { it.username == username }

        override suspend fun findById(userId: Long): UserEntity? =
            users.firstOrNull { it.id == userId }

        override suspend fun insert(user: UserEntity): Long {
            if (users.any { it.username == user.username }) return -1L
            val stored = user.copy(id = if (user.id == 0L) users.size + 1L else user.id)
            users += stored
            return stored.id
        }

        override suspend fun insertAll(users: List<UserEntity>) {
            users.forEach { insert(it) }
        }
    }

    private class FakeSessionStore : SessionStore {
        var session: Session? = null

        override suspend fun read(): Session? = session
        override suspend fun write(session: Session) {
            this.session = session
        }
        override suspend fun clear() {
            session = null
        }
    }
}
