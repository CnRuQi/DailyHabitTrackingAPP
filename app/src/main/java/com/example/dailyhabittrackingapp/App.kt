package com.example.dailyhabittrackingapp

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.dailyhabittrackingapp.data.legacy.ImportResult
import com.example.dailyhabittrackingapp.data.legacy.LegacyDatabaseImporter
import com.example.dailyhabittrackingapp.data.local.AppDatabase
import com.example.dailyhabittrackingapp.data.repository.AuthRepository
import com.example.dailyhabittrackingapp.data.repository.SessionStore
import com.example.dailyhabittrackingapp.data.repository.HabitRepository
import com.example.dailyhabittrackingapp.data.repository.SettingsRepository
import com.example.dailyhabittrackingapp.domain.model.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class HabitApplication : Application() {
    val appContainer: AppContainer by lazy { AppContainer(this) }
}

private val Context.sessionDataStore by preferencesDataStore(name = "session.preferences")

class DataStoreSessionStore(private val context: Context) : SessionStore {
    private object Keys {
        val userId = longPreferencesKey("user_id")
        val username = stringPreferencesKey("username")
    }

    override suspend fun read(): Session? = context.sessionDataStore.data
        .map { preferences ->
            val userId = preferences[Keys.userId]
            val username = preferences[Keys.username]
            if (userId != null && !username.isNullOrBlank()) Session(userId, username) else null
        }
        .first()

    override suspend fun write(session: Session) {
        context.sessionDataStore.edit { preferences ->
            preferences[Keys.userId] = session.userId
            preferences[Keys.username] = session.username
        }
    }

    override suspend fun clear() {
        context.sessionDataStore.edit { preferences ->
            preferences.remove(Keys.userId)
            preferences.remove(Keys.username)
        }
    }
}

class AppContainer(application: Application) {
    private val context = application.applicationContext
    val database: AppDatabase = AppDatabase.create(context)
    private val sessionStore = DataStoreSessionStore(context)
    val authRepository = AuthRepository(database.userDao(), sessionStore)
    val habitRepository = HabitRepository(database)
    val settingsRepository = SettingsRepository(database.userSettingsDao())

    suspend fun initialize(): ImportResult = withContext(Dispatchers.IO) {
        LegacyDatabaseImporter.importIfNeeded(context, database)
    }
}
