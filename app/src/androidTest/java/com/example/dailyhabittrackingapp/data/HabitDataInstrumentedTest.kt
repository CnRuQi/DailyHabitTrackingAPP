package com.example.dailyhabittrackingapp.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyhabittrackingapp.data.legacy.ImportResult
import com.example.dailyhabittrackingapp.data.legacy.LegacyDatabaseImporter
import com.example.dailyhabittrackingapp.data.local.AppDatabase
import com.example.dailyhabittrackingapp.data.local.CheckInEntity
import com.example.dailyhabittrackingapp.data.local.HabitEntity
import com.example.dailyhabittrackingapp.data.local.UserEntity
import com.example.dailyhabittrackingapp.data.repository.HabitRepository
import com.example.dailyhabittrackingapp.data.security.PasswordHasher
import com.example.dailyhabittrackingapp.domain.model.HabitInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class HabitDataInstrumentedTest {
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase("habit.db")
    }

    @Test
    fun repositoryKeepsUsersIsolatedAndCheckInIsUnique() = runBlocking {
        database.userDao().insertAll(
            listOf(
                UserEntity(1, "alice", "hash", "salt"),
                UserEntity(2, "bob", "hash", "salt")
            )
        )
        database.habitDao().insertAll(
            listOf(
                HabitEntity(11, 1, "阅读", "书", null, "2026-09-01", "20:00"),
                HabitEntity(22, 2, "跑步", "操场", null, "2026-09-01", "07:00")
            )
        )
        val repository = HabitRepository(
            database,
            Clock.fixed(Instant.parse("2026-09-15T10:00:00Z"), ZoneOffset.UTC)
        )

        repository.setTodayCheckIn(1, 11, true)
        repository.setTodayCheckIn(1, 11, true)

        val aliceHabits = repository.observeHabits(1).first()
        val bobHabits = repository.observeHabits(2).first()
        assertEquals(listOf("阅读"), aliceHabits.map { it.title })
        assertEquals(listOf("跑步"), bobHabits.map { it.title })
        assertEquals(1, database.checkInDao().findForHabit(1, 11).size)
        assertEquals(1, repository.observeTodayProgress(1).first().completed)
        assertEquals(0, repository.observeTodayProgress(2).first().completed)
    }

    @Test
    fun legacyImportHashesPasswordsAndIsIdempotent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val legacy = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath("habit.db"), null)
        legacy.execSQL("CREATE TABLE tb_user (id INTEGER PRIMARY KEY, username TEXT NOT NULL UNIQUE, password TEXT NOT NULL)")
        legacy.execSQL("CREATE TABLE tb_habit (id INTEGER PRIMARY KEY, user_id INTEGER, title TEXT NOT NULL, content TEXT, imageuri TEXT, date TEXT, time TEXT)")
        legacy.execSQL("CREATE TABLE tb_checkin (id INTEGER PRIMARY KEY, user_id INTEGER, habit_id INTEGER, checkin_date TEXT)")
        legacy.insertOrThrow("tb_user", null, ContentValues().apply {
            put("id", 5)
            put("username", "alice")
            put("password", "secret")
        })
        legacy.insertOrThrow("tb_habit", null, ContentValues().apply {
            put("id", 8)
            put("user_id", 5)
            put("title", "阅读")
            put("content", "十页")
            put("date", "2026/09/01")
            put("time", "20:00")
        })
        legacy.insertOrThrow("tb_checkin", null, ContentValues().apply {
            put("id", 13)
            put("user_id", 5)
            put("habit_id", 8)
            put("checkin_date", "2026-09-15")
        })
        legacy.close()

        val first = LegacyDatabaseImporter.importIfNeeded(context, database)
        val second = LegacyDatabaseImporter.importIfNeeded(context, database)

        assertEquals(ImportResult.Imported(1, 1, 1), first)
        assertEquals(ImportResult.AlreadyImported, second)
        val importedUser = database.userDao().findByUsername("alice")
        assertNotNull(importedUser)
        assertEquals(5L, importedUser?.id)
        assertEquals(8L, database.habitDao().findById(5, 8)?.id)
        assertEquals(1, database.checkInDao().findForHabit(5, 8).size)
        assertEquals(
            true,
            PasswordHasher.verify(
                "secret".toCharArray(),
                com.example.dailyhabittrackingapp.data.security.PasswordDigest(
                    salt = importedUser!!.passwordSalt,
                    hash = importedUser.passwordHash
                )
            )
        )
        assertEquals("complete", database.migrationMetaDao().valueFor("legacy_import_v1"))
    }

    @Test
    fun failedImportDoesNotWritePartialRowsOrMarker() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val legacy = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath("habit.db"), null)
        legacy.execSQL("CREATE TABLE tb_user (id INTEGER PRIMARY KEY, username TEXT NOT NULL UNIQUE, password TEXT NOT NULL)")
        legacy.execSQL("CREATE TABLE tb_habit (id INTEGER PRIMARY KEY, user_id INTEGER, title TEXT NOT NULL, content TEXT, imageuri TEXT, date TEXT, time TEXT)")
        legacy.execSQL("CREATE TABLE tb_checkin (id INTEGER PRIMARY KEY, user_id INTEGER, habit_id INTEGER, checkin_date TEXT)")
        legacy.execSQL("INSERT INTO tb_user VALUES (1, 'alice', 'secret')")
        legacy.execSQL("INSERT INTO tb_habit VALUES (2, 1, '阅读', '', NULL, '', '')")
        legacy.execSQL("INSERT INTO tb_checkin VALUES (3, 1, 2, 'broken-date')")
        legacy.close()

        val result = LegacyDatabaseImporter.importIfNeeded(context, database)

        assert(result is ImportResult.Failed)
        assertNull(database.userDao().findByUsername("alice"))
        assertNull(database.migrationMetaDao().valueFor("legacy_import_v1"))
    }
}
