package com.example.dailyhabittrackingapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.dailyhabittrackingapp.reminder.ReminderReceiver
import com.example.dailyhabittrackingapp.ui.DailyHabitApp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class MainActivity : ComponentActivity() {
    private val notificationUserIds = Channel<Long>(Channel.BUFFERED)
    private val notificationEvents = notificationUserIds.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        publishNotificationIntent(intent)
        setContent {
            DailyHabitApp(
                container = (application as HabitApplication).appContainer,
                notificationEvents = notificationEvents
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        publishNotificationIntent(intent)
    }

    private fun publishNotificationIntent(intent: Intent?) {
        val userId = intent
            ?.getLongExtra(ReminderReceiver.EXTRA_USER_ID, -1L)
            ?.takeIf { it > 0L }
            ?: return
        notificationUserIds.trySend(userId)
    }
}
