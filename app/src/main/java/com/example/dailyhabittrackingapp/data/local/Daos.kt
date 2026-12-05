package com.example.dailyhabittrackingapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun findByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun findById(userId: Long): UserEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(user: UserEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(users: List<UserEntity>)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE userId = :userId ORDER BY id DESC")
    fun observeForUser(userId: Long): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :habitId AND userId = :userId LIMIT 1")
    suspend fun findById(userId: Long, habitId: Long): HabitEntity?

    @Insert
    suspend fun insert(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWithId(habit: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(habits: List<HabitEntity>)

    @Query("UPDATE habits SET title = :title, content = :content, imageUri = :imageUri, date = :date, time = :time WHERE id = :habitId AND userId = :userId")
    suspend fun updateForUser(
        userId: Long,
        habitId: Long,
        title: String,
        content: String,
        imageUri: String?,
        date: String,
        time: String
    ): Int

    @Query("DELETE FROM habits WHERE id = :habitId AND userId = :userId")
    suspend fun deleteForUser(userId: Long, habitId: Long): Int
}

@Dao
interface CheckInDao {
    @Query("SELECT * FROM check_ins WHERE userId = :userId ORDER BY checkinDate DESC")
    fun observeForUser(userId: Long): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins WHERE userId = :userId AND habitId = :habitId")
    suspend fun findForHabit(userId: Long, habitId: Long): List<CheckInEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM check_ins WHERE userId = :userId AND habitId = :habitId AND checkinDate = :date)")
    suspend fun exists(userId: Long, habitId: Long, date: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(checkIn: CheckInEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(checkIns: List<CheckInEntity>)

    @Query("DELETE FROM check_ins WHERE userId = :userId AND habitId = :habitId AND checkinDate = :date")
    suspend fun delete(userId: Long, habitId: Long, date: String): Int

    @Query("DELETE FROM check_ins WHERE userId = :userId AND habitId = :habitId")
    suspend fun deleteForHabit(userId: Long, habitId: Long): Int

    @Query("DELETE FROM check_ins WHERE userId = :userId AND checkinDate = :date")
    suspend fun deleteForDate(userId: Long, date: String): Int
}

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE userId = :userId LIMIT 1")
    suspend fun find(userId: Long): UserSettingsEntity?

    @Query("SELECT * FROM user_settings WHERE userId = :userId LIMIT 1")
    fun observe(userId: Long): Flow<UserSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: UserSettingsEntity)

    @Query("SELECT * FROM user_settings WHERE reminderEnabled = 1")
    suspend fun findReminderEnabled(): List<UserSettingsEntity>
}

@Dao
interface MigrationMetaDao {
    @Query("SELECT value FROM migration_meta WHERE `key` = :key LIMIT 1")
    suspend fun valueFor(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: MigrationMetaEntity)
}
