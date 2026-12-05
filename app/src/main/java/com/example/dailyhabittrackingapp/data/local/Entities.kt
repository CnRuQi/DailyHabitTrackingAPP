package com.example.dailyhabittrackingapp.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val username: String,
    val passwordHash: String,
    val passwordSalt: String
)

@Entity(
    tableName = "habits",
    indices = [Index(value = ["userId", "id"])],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    val title: String,
    val content: String,
    val imageUri: String?,
    val date: String,
    val time: String
)

@Entity(
    tableName = "check_ins",
    indices = [
        Index(value = ["userId", "habitId", "checkinDate"], unique = true),
        Index(value = ["userId", "checkinDate"]),
        Index(value = ["habitId"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CheckInEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    val habitId: Long,
    val checkinDate: String
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    val userId: Long,
    val themeMode: String,
    val reminderEnabled: Boolean,
    val reminderTime: String
)

@Entity(tableName = "migration_meta")
data class MigrationMetaEntity(
    @PrimaryKey
    val key: String,
    val value: String
)
