package com.example.dailyhabittrackingapp.data.repository

import androidx.room.withTransaction
import com.example.dailyhabittrackingapp.data.local.AppDatabase
import com.example.dailyhabittrackingapp.data.local.CheckInEntity
import com.example.dailyhabittrackingapp.data.local.HabitEntity
import com.example.dailyhabittrackingapp.domain.model.CheckIn
import com.example.dailyhabittrackingapp.domain.model.DeletedHabit
import com.example.dailyhabittrackingapp.domain.model.Habit
import com.example.dailyhabittrackingapp.domain.model.HabitInput
import com.example.dailyhabittrackingapp.domain.model.HabitStats
import com.example.dailyhabittrackingapp.domain.model.HabitStatus
import com.example.dailyhabittrackingapp.domain.model.TodayProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import java.util.Locale

interface HabitStatsSource {
    fun observeStats(userId: Long): Flow<HabitStats>
}

class HabitRepository(
    private val database: AppDatabase,
    private val clock: Clock = Clock.systemDefaultZone()
) : HabitStatsSource {
    private val habitDao = database.habitDao()
    private val checkInDao = database.checkInDao()

    fun observeHabits(
        userId: Long,
        query: String = "",
        status: HabitStatus = HabitStatus.ALL
    ): Flow<List<Habit>> = combine(
        habitDao.observeForUser(userId),
        checkInDao.observeForUser(userId)
    ) { entities, checkIns ->
        val today = today()
        val datesByHabit = checkIns
            .mapNotNull { entity -> entity.toDomainOrNull()?.takeIf { it.userId == userId } }
            .groupBy(CheckIn::habitId, CheckIn::date)
        val normalizedQuery = query.trim().lowercase(Locale.ROOT)

        entities
            .map { entity ->
                val dates = datesByHabit[entity.id].orEmpty().toSet()
                entity.toDomain(
                    isFinishedToday = today in dates,
                    streak = calculateStreak(dates, today)
                )
            }
            .filter { habit ->
                normalizedQuery.isBlank() ||
                    habit.title.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    habit.content.lowercase(Locale.ROOT).contains(normalizedQuery)
            }
            .filter { habit ->
                when (status) {
                    HabitStatus.ALL -> true
                    HabitStatus.UNFINISHED -> !habit.isFinishedToday
                    HabitStatus.FINISHED -> habit.isFinishedToday
                }
            }
    }.distinctUntilChanged()

    fun observeTodayProgress(userId: Long): Flow<TodayProgress> = combine(
        habitDao.observeForUser(userId),
        checkInDao.observeForUser(userId)
    ) { habits, checkIns ->
        val today = today().toString()
        val completedHabitIds = checkIns
            .asSequence()
            .filter { it.userId == userId && it.checkinDate == today }
            .map(CheckInEntity::habitId)
            .toSet()
        TodayProgress(
            completed = completedHabitIds.count { habitId -> habits.any { it.id == habitId } },
            total = habits.size
        )
    }.distinctUntilChanged()

    fun observeCheckInDates(userId: Long): Flow<Set<LocalDate>> =
        checkInDao.observeForUser(userId).map { checkIns ->
            checkIns.mapNotNull { it.toDomainOrNull()?.date }.toSet()
        }.distinctUntilChanged()

    override fun observeStats(userId: Long): Flow<HabitStats> = combine(
        habitDao.observeForUser(userId),
        checkInDao.observeForUser(userId)
    ) { habits, checkIns ->
        val today = today()
        val datesByHabit = checkIns
            .mapNotNull { it.toDomainOrNull() }
            .groupBy(CheckIn::habitId, CheckIn::date)
        HabitStats(
            totalHabits = habits.size,
            totalCheckIns = checkIns.size,
            completedToday = checkIns
                .filter { it.checkinDate == today.toString() }
                .map(CheckInEntity::habitId)
                .distinct()
                .count { habitId -> habits.any { it.id == habitId } },
            maxStreak = habits.maxOfOrNull { habit ->
                calculateMaxStreak(datesByHabit[habit.id].orEmpty().toSet())
            } ?: 0
        )
    }.distinctUntilChanged()

    suspend fun findHabit(userId: Long, habitId: Long): Habit? {
        val entity = habitDao.findById(userId, habitId) ?: return null
        val dates = checkInDao.findForHabit(userId, habitId)
            .mapNotNull { it.toDomainOrNull()?.date }
            .toSet()
        val today = today()
        return entity.toDomain(today in dates, calculateStreak(dates, today))
    }

    suspend fun addHabit(userId: Long, input: HabitInput): Long {
        val title = input.title.trim()
        require(title.isNotEmpty()) { "Habit title must not be empty" }
        return habitDao.insert(
            HabitEntity(
                userId = userId,
                title = title,
                content = input.content.trim(),
                imageUri = input.imageUri?.trim()?.takeIf(String::isNotEmpty),
                date = input.date,
                time = input.time
            )
        )
    }

    suspend fun updateHabit(userId: Long, habitId: Long, input: HabitInput): Boolean {
        val title = input.title.trim()
        require(title.isNotEmpty()) { "Habit title must not be empty" }
        return habitDao.updateForUser(
            userId = userId,
            habitId = habitId,
            title = title,
            content = input.content.trim(),
            imageUri = input.imageUri?.trim()?.takeIf(String::isNotEmpty),
            date = input.date,
            time = input.time
        ) == 1
    }

    suspend fun setTodayCheckIn(userId: Long, habitId: Long, checked: Boolean) {
        val habit = habitDao.findById(userId, habitId)
            ?: throw IllegalArgumentException("Habit does not belong to this user")
        database.withTransaction {
            val date = today().toString()
            if (checked) {
                checkInDao.insert(
                    CheckInEntity(userId = userId, habitId = habit.id, checkinDate = date)
                )
            } else {
                checkInDao.delete(userId, habitId, date)
            }
        }
    }

    suspend fun deleteHabit(userId: Long, habitId: Long): DeletedHabit? {
        val habit = findHabit(userId, habitId) ?: return null
        val checkIns = checkInDao.findForHabit(userId, habitId).mapNotNull { it.toDomainOrNull() }
        database.withTransaction {
            habitDao.deleteForUser(userId, habitId)
        }
        return DeletedHabit(habit, checkIns)
    }

    suspend fun restoreDeletedHabit(userId: Long, deletedHabit: DeletedHabit): Boolean {
        require(deletedHabit.habit.userId == userId) { "Habit does not belong to this user" }
        require(deletedHabit.checkIns.all { checkIn ->
            checkIn.userId == userId && checkIn.habitId == deletedHabit.habit.id
        }) { "Check-ins do not belong to this user" }
        database.withTransaction {
            habitDao.insertWithId(
                HabitEntity(
                    id = deletedHabit.habit.id,
                    userId = userId,
                    title = deletedHabit.habit.title,
                    content = deletedHabit.habit.content,
                    imageUri = deletedHabit.habit.imageUri,
                    date = deletedHabit.habit.date,
                    time = deletedHabit.habit.time
                )
            )
            checkInDao.insertAll(deletedHabit.checkIns.map { it.toEntity() })
        }
        return findHabit(userId, deletedHabit.habit.id) != null
    }

    suspend fun resetToday(userId: Long): Int =
        checkInDao.deleteForDate(userId, today().toString())

    private fun today(): LocalDate = LocalDate.now(clock)

    companion object {
        internal fun calculateStreak(dates: Set<LocalDate>, today: LocalDate): Int {
            if (dates.isEmpty()) return 0
            var cursor = if (today in dates) today else today.minusDays(1)
            var streak = 0
            while (cursor in dates) {
                streak++
                cursor = cursor.minusDays(1)
            }
            return streak
        }

        internal fun calculateMaxStreak(dates: Set<LocalDate>): Int {
            if (dates.isEmpty()) return 0
            var best = 0
            dates.forEach { date ->
                if (date.minusDays(1) !in dates) {
                    var cursor = date
                    var length = 0
                    while (cursor in dates) {
                        length++
                        cursor = cursor.plusDays(1)
                    }
                    best = maxOf(best, length)
                }
            }
            return best
        }
    }
}

private fun CheckIn.toEntity(): CheckInEntity = CheckInEntity(
    id = id,
    userId = userId,
    habitId = habitId,
    checkinDate = date.toString()
)
