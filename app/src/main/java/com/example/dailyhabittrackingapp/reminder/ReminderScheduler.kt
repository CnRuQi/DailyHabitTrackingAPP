package com.example.dailyhabittrackingapp.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.dailyhabittrackingapp.HabitApplication
import java.time.LocalTime
import java.time.ZonedDateTime

sealed interface ReminderScheduleResult {
    data object Scheduled : ReminderScheduleResult
    data object ScheduledInexactly : ReminderScheduleResult
    data class Failed(val error: Throwable) : ReminderScheduleResult
}

internal fun nextReminderAt(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
    val target = now.toLocalDate().atTime(time).atZone(now.zone)
    return if (target.isAfter(now)) target else target.plusDays(1)
}

interface ReminderController {
    fun schedule(userId: Long, time: LocalTime): ReminderScheduleResult
    fun cancel(userId: Long)
}

class ReminderScheduler(private val context: Context) : ReminderController {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun schedule(userId: Long, time: LocalTime): ReminderScheduleResult {
        return runCatching {
            val triggerAt = nextReminderAt(ZonedDateTime.now(), time).toInstant().toEpochMilli()
            val pendingIntent = pendingIntent(userId, time)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                ReminderScheduleResult.ScheduledInexactly
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
                ReminderScheduleResult.Scheduled
            }
        }.getOrElse(ReminderScheduleResult::Failed)
    }

    override fun cancel(userId: Long) {
        alarmManager.cancel(pendingIntent(userId, LocalTime.MIDNIGHT))
    }

    private fun pendingIntent(userId: Long, time: LocalTime): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_USER_ID, userId)
            putExtra(ReminderReceiver.EXTRA_TIME, time.toString())
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(userId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCode(userId: Long): Int = (userId xor (userId ushr 32)).toInt()

    companion object {
        suspend fun rescheduleAll(context: Context) {
            val application = context.applicationContext as? HabitApplication ?: return
            val scheduler = ReminderScheduler(application)
            application.appContainer.database.userSettingsDao().findReminderEnabled().forEach { settings ->
                val time = runCatching { LocalTime.parse(settings.reminderTime) }.getOrDefault(LocalTime.of(20, 0))
                scheduler.schedule(settings.userId, time)
            }
        }
    }
}
