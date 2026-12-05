package com.example.dailyhabittrackingapp.data.legacy

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.example.dailyhabittrackingapp.data.local.AppDatabase
import com.example.dailyhabittrackingapp.data.local.CheckInEntity
import com.example.dailyhabittrackingapp.data.local.HabitEntity
import com.example.dailyhabittrackingapp.data.local.MigrationMetaEntity
import com.example.dailyhabittrackingapp.data.local.UserEntity
import com.example.dailyhabittrackingapp.data.security.PasswordHasher
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed interface ImportResult {
    data object AlreadyImported : ImportResult
    data object NoLegacyDatabase : ImportResult
    data class Imported(val users: Int, val habits: Int, val checkIns: Int) : ImportResult
    data class Failed(val reason: String, val error: Throwable? = null) : ImportResult
}

object LegacyDatabaseImporter {
    private const val LEGACY_DATABASE_NAME = "habit.db"
    private const val IMPORT_KEY = "legacy_import_v1"
    private const val IMPORT_COMPLETE = "complete"
    private val LEGACY_DATE_FORMATTER = DateTimeFormatter.ofPattern("uuuu/MM/dd")

    suspend fun importIfNeeded(context: Context, database: AppDatabase): ImportResult {
        if (database.migrationMetaDao().valueFor(IMPORT_KEY) == IMPORT_COMPLETE) {
            return ImportResult.AlreadyImported
        }

        val databaseFile = context.getDatabasePath(LEGACY_DATABASE_NAME)
        if (!databaseFile.exists()) {
            markComplete(database)
            return ImportResult.NoLegacyDatabase
        }

        val snapshot = try {
            readSnapshot(databaseFile)
        } catch (error: Throwable) {
            return ImportResult.Failed("无法读取旧版数据", error)
        }

        val validated = try {
            validate(snapshot)
        } catch (error: IllegalArgumentException) {
            return ImportResult.Failed(error.message ?: "旧版数据校验失败", error)
        }

        return try {
            database.withTransaction {
                database.userDao().insertAll(validated.users.map { user ->
                    val password = user.password.toCharArray()
                    try {
                        val digest = PasswordHasher.hash(password)
                        UserEntity(
                            id = user.id,
                            username = user.username,
                            passwordHash = digest.hash,
                            passwordSalt = digest.salt
                        )
                    } finally {
                        password.fill('\u0000')
                    }
                })
                database.habitDao().insertAll(validated.habits.map { habit ->
                    HabitEntity(
                        id = habit.id,
                        userId = habit.userId,
                        title = habit.title,
                        content = habit.content,
                        imageUri = habit.imageUri,
                        date = habit.date,
                        time = habit.time
                    )
                })
                database.checkInDao().insertAll(validated.checkIns.map { checkIn ->
                    CheckInEntity(
                        id = checkIn.id,
                        userId = checkIn.userId,
                        habitId = checkIn.habitId,
                        checkinDate = checkIn.date.toString()
                    )
                })
                markComplete(database)
            }
            ImportResult.Imported(
                users = validated.users.size,
                habits = validated.habits.size,
                checkIns = validated.checkIns.size
            )
        } catch (error: Throwable) {
            ImportResult.Failed("导入旧版数据失败", error)
        }
    }

    private suspend fun markComplete(database: AppDatabase) {
        database.migrationMetaDao().upsert(MigrationMetaEntity(IMPORT_KEY, IMPORT_COMPLETE))
    }

    private fun readSnapshot(databaseFile: java.io.File): LegacySnapshot {
        val database = SQLiteDatabase.openDatabase(
            databaseFile.path,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        return try {
            val requiredTables = listOf("tb_user", "tb_habit", "tb_checkin")
            if (requiredTables.any { table -> !hasTable(database, table) }) {
                throw IllegalArgumentException("旧版数据库缺少必要的数据表")
            }
            LegacySnapshot(
                users = database.query("tb_user", null, null, null, null, null, "id ASC").use {
                    it.toList { cursor ->
                        LegacyUser(
                            id = cursor.requiredLong("id"),
                            username = cursor.requiredString("username"),
                            password = cursor.requiredString("password")
                        )
                    }
                },
                habits = database.query("tb_habit", null, null, null, null, null, "id ASC").use {
                    it.toList { cursor ->
                        LegacyHabit(
                            id = cursor.requiredLong("id"),
                            userId = cursor.optionalLong("user_id"),
                            title = cursor.requiredString("title"),
                            content = cursor.optionalString("content").orEmpty(),
                            imageUri = cursor.optionalString("imageuri"),
                            date = cursor.optionalString("date").orEmpty(),
                            time = cursor.optionalString("time").orEmpty()
                        )
                    }
                },
                checkIns = database.query("tb_checkin", null, null, null, null, null, "id ASC").use {
                    it.toList { cursor ->
                        LegacyCheckIn(
                            id = cursor.requiredLong("id"),
                            userId = cursor.optionalLong("user_id"),
                            habitId = cursor.requiredLong("habit_id"),
                            dateValue = cursor.requiredString("checkin_date")
                        )
                    }
                }
            )
        } finally {
            database.close()
        }
    }

    private fun hasTable(database: SQLiteDatabase, name: String): Boolean =
        database.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(name)
        ).use { it.moveToFirst() }

    private fun validate(snapshot: LegacySnapshot): ValidatedLegacyData {
        require(snapshot.users.map { it.id }.distinct().size == snapshot.users.size) {
            "旧版用户 id 重复"
        }
        require(snapshot.users.map { it.username }.distinct().size == snapshot.users.size) {
            "旧版用户名重复"
        }
        require(snapshot.users.all { it.id > 0 && it.username.isNotBlank() && it.password.isNotEmpty() }) {
            "旧版用户数据不完整"
        }

        val usersById = snapshot.users.associateBy(LegacyUser::id)
        require(snapshot.habits.map { it.id }.distinct().size == snapshot.habits.size) {
            "旧版习惯 id 重复"
        }
        require(snapshot.habits.all { habit ->
            habit.id > 0 && habit.userId != null && usersById.containsKey(habit.userId) && habit.title.isNotBlank()
        }) { "旧版习惯缺少有效的用户关联" }

        val habitsById = snapshot.habits.associateBy(LegacyHabit::id)
        require(snapshot.checkIns.map { it.id }.distinct().size == snapshot.checkIns.size) {
            "旧版打卡 id 重复"
        }
        val checkIns = snapshot.checkIns.map { checkIn ->
            val habit = habitsById[checkIn.habitId]
                ?: throw IllegalArgumentException("旧版打卡缺少习惯关联")
            val userId = checkIn.userId ?: habit.userId
            require(userId != null && usersById.containsKey(userId)) { "旧版打卡缺少用户关联" }
            require(userId == habit.userId) { "旧版打卡的用户和习惯关联不一致" }
            require(checkIn.id > 0) { "旧版打卡 id 无效" }
            LegacyValidatedCheckIn(
                id = checkIn.id,
                userId = userId,
                habitId = checkIn.habitId,
                date = parseDate(checkIn.dateValue)
            )
        }.distinctBy { Triple(it.userId, it.habitId, it.date) }

        return ValidatedLegacyData(
            users = snapshot.users,
            habits = snapshot.habits.map { habit ->
                LegacyValidatedHabit(
                    id = habit.id,
                    userId = requireNotNull(habit.userId),
                    title = habit.title,
                    content = habit.content,
                    imageUri = habit.imageUri,
                    date = normalizeHabitDate(habit.date),
                    time = habit.time
                )
            },
            checkIns = checkIns
        )
    }

    private fun parseDate(value: String): LocalDate {
        val normalized = value.trim()
        return runCatching { LocalDate.parse(normalized) }
            .recoverCatching {
                LocalDate.parse(normalized, LEGACY_DATE_FORMATTER)
            }
            .getOrElse { throw IllegalArgumentException("旧版打卡日期无效: $value", it) }
    }

    internal fun validateSnapshotForTest(snapshot: LegacySnapshot) {
        validate(snapshot)
    }

    internal fun normalizeHabitDateForTest(value: String): String = normalizeHabitDate(value)

    private fun normalizeHabitDate(value: String): String {
        val normalized = value.trim()
        if (normalized.isEmpty()) return ""
        return runCatching { LocalDate.parse(normalized).toString() }
            .recoverCatching { LocalDate.parse(normalized, LEGACY_DATE_FORMATTER).toString() }
            .getOrDefault(normalized)
    }
}

internal data class LegacySnapshot(
    val users: List<LegacyUser>,
    val habits: List<LegacyHabit>,
    val checkIns: List<LegacyCheckIn>
)

internal data class LegacyUser(val id: Long, val username: String, val password: String)

internal data class LegacyHabit(
    val id: Long,
    val userId: Long?,
    val title: String,
    val content: String,
    val imageUri: String?,
    val date: String,
    val time: String
)

internal data class LegacyCheckIn(
    val id: Long,
    val userId: Long?,
    val habitId: Long,
    val dateValue: String
)

private data class ValidatedLegacyData(
    val users: List<LegacyUser>,
    val habits: List<LegacyValidatedHabit>,
    val checkIns: List<LegacyValidatedCheckIn>
)

private data class LegacyValidatedHabit(
    val id: Long,
    val userId: Long,
    val title: String,
    val content: String,
    val imageUri: String?,
    val date: String,
    val time: String
)

private data class LegacyValidatedCheckIn(
    val id: Long,
    val userId: Long,
    val habitId: Long,
    val date: LocalDate
)

private inline fun <T> Cursor.toList(transform: (Cursor) -> T): List<T> {
    val result = mutableListOf<T>()
    while (moveToNext()) result += transform(this)
    return result
}

private fun Cursor.requiredString(column: String): String {
    val index = getColumnIndex(column)
    require(index >= 0 && !isNull(index)) { "旧版数据库缺少字段: $column" }
    return getString(index)
}

private fun Cursor.optionalString(column: String): String? {
    val index = getColumnIndex(column)
    return if (index < 0 || isNull(index)) null else getString(index)
}

private fun Cursor.requiredLong(column: String): Long = requiredString(column).toLongOrNull()
    ?: throw IllegalArgumentException("旧版字段无效: $column")

private fun Cursor.optionalLong(column: String): Long? = optionalString(column)?.toLongOrNull()
