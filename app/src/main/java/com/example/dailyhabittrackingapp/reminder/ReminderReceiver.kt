package com.example.dailyhabittrackingapp.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.dailyhabittrackingapp.MainActivity
import com.example.dailyhabittrackingapp.R
import java.time.LocalTime

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val userId = intent.getLongExtra(EXTRA_USER_ID, -1L)
        if (userId <= 0L) return
        val manager = context.getSystemService(NotificationManager::class.java)
        createChannel(manager)
        val openApp = PendingIntent.getActivity(
            context,
            userId.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_USER_ID, userId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tab_home)
            .setContentTitle("小日常提醒")
            .setContentText("别忘了记录今天的习惯")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { manager.notify(userId.hashCode(), notification) }

        val time = runCatching {
            LocalTime.parse(intent.getStringExtra(EXTRA_TIME).orEmpty())
        }.getOrDefault(LocalTime.of(20, 0))
        ReminderScheduler(context).schedule(userId, time)
    }

    private fun createChannel(manager: NotificationManager) {
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "每日习惯提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    companion object {
        const val EXTRA_USER_ID = "reminder_user_id"
        const val EXTRA_TIME = "reminder_time"
        private const val CHANNEL_ID = "daily_habit_reminders"
    }
}
