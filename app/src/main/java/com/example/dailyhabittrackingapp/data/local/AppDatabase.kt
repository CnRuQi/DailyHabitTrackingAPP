package com.example.dailyhabittrackingapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        HabitEntity::class,
        CheckInEntity::class,
        UserSettingsEntity::class,
        MigrationMetaEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun habitDao(): HabitDao
    abstract fun checkInDao(): CheckInDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun migrationMetaDao(): MigrationMetaDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "habit_room.db"
            ).build()
    }
}
