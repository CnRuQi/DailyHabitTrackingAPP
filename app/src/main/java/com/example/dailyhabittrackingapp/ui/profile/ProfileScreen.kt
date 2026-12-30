package com.example.dailyhabittrackingapp.ui.profile

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyhabittrackingapp.domain.model.ThemeMode
import com.example.dailyhabittrackingapp.ui.theme.HabitTheme
import com.example.dailyhabittrackingapp.ui.theme.dangerTextButtonColors
import com.example.dailyhabittrackingapp.ui.theme.tabular
import java.time.LocalTime
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.SuperDialog
import top.yukonga.miuix.kmp.extra.SuperDropdown
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Personal
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ThemeOptions = listOf("跟随系统", "浅色", "深色")

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val showTimeDialog = remember { mutableStateOf(false) }
    val showLogoutDialog = remember { mutableStateOf(false) }
    var timeInput by remember { mutableStateOf(state.settings.reminderTime) }
    var timeInputError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> viewModel.onPermissionStateChanged(granted) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionState(
                    NotificationManagerCompat.from(context).areNotificationsEnabled()
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openSystemNotificationSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    }

    val onReminderChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            viewModel.setReminderEnabled(false)
        } else {
            val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
            if (!notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else if (!notificationsEnabled) {
                viewModel.onPermissionStateChanged(false)
            } else {
                viewModel.setReminderEnabled(true)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .background(MiuixTheme.colorScheme.surface)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("profile-list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "page-title") {
                Text(
                    text = "我的",
                    style = MiuixTheme.textStyles.title1,
                    color = MiuixTheme.colorScheme.onBackground
                )
            }

            // 用户头部卡
            item(key = "user-card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(52.dp),
                            shape = CircleShape,
                            color = MiuixTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = MiuixIcons.Useful.Personal,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = state.username,
                                style = MiuixTheme.textStyles.title3,
                                color = MiuixTheme.colorScheme.onSurfaceContainer
                            )
                            Text(
                                text = "晨光手账 · 把坚持变成日常",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            if (state.isLoading) {
                item(key = "profile-loading") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp)
                    ) {
                        LinearProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "正在统计习惯数据…",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }

            // 数据统计 2x2 网格（真实 stats 字段 + tabular 数字）
            item(key = "stats-title") { SmallTitle(text = "数据统计") }
            item(key = "stats-card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(16.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatCell(
                            value = state.stats.totalHabits,
                            label = "习惯总数",
                            modifier = Modifier.weight(1f)
                        )
                        StatCell(
                            value = state.stats.completedToday,
                            label = "今日完成",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatCell(
                            value = state.stats.totalCheckIns,
                            label = "累计打卡",
                            modifier = Modifier.weight(1f)
                        )
                        StatCell(
                            value = state.stats.maxStreak,
                            label = "最长连续",
                            modifier = Modifier.weight(1f),
                            suffix = "天"
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        AchievementBadge("一周", unlocked = state.stats.maxStreak >= 7)
                        AchievementBadge("一月", unlocked = state.stats.maxStreak >= 30)
                        AchievementBadge("百日", unlocked = state.stats.maxStreak >= 100)
                    }
                }
            }

            // 提醒设置
            item(key = "reminder-title") { SmallTitle(text = "提醒设置") }
            item(key = "reminder-card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    SuperSwitch(
                        title = "每日提醒",
                        summary = if (state.settings.reminderEnabled) "每天 ${state.settings.reminderTime} 提醒打卡" else "开启后按时提醒你记录习惯",
                        checked = state.settings.reminderEnabled,
                        onCheckedChange = onReminderChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "每日提醒开关" }
                    )
                    HorizontalDivider()
                    SuperArrow(
                        title = "提醒时间",
                        summary = state.settings.reminderTime,
                        onClick = {
                            timeInput = state.settings.reminderTime
                            timeInputError = null
                            showTimeDialog.value = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    )
                }
            }

            // 通知权限状态卡
            if (state.permissionState != NotificationPermissionState.GRANTED) {
                item(key = "permission-card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = PaddingValues(16.dp),
                        colors = CardDefaults.defaultColors(
                            color = MiuixTheme.colorScheme.secondaryContainer,
                            contentColor = MiuixTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.padding(start = 10.dp)) {
                                Text(
                                    text = "通知权限未开启",
                                    style = MiuixTheme.textStyles.subtitle,
                                    color = MiuixTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (state.permissionState == NotificationPermissionState.DENIED) {
                                        "开启通知后，每日提醒才能准时送达"
                                    } else {
                                        "正在确认通知权限状态，建议前往系统设置检查"
                                    },
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                text = "系统设置",
                                onClick = openSystemNotificationSettings,
                                modifier = Modifier.height(48.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        openSystemNotificationSettings()
                                    }
                                },
                                colors = ButtonDefaults.buttonColorsPrimary(),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(
                                    "去开启",
                                    style = MiuixTheme.textStyles.button,
                                    color = MiuixTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 外观设置
            item(key = "appearance-title") { SmallTitle(text = "外观") }
            item(key = "appearance-card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(0.dp)
                ) {
                    SuperDropdown(
                        title = "主题模式",
                        summary = "切换后全应用立即生效，重启保持",
                        items = ThemeOptions,
                        selectedIndex = when (state.settings.themeMode) {
                            ThemeMode.SYSTEM -> 0
                            ThemeMode.LIGHT -> 1
                            ThemeMode.DARK -> 2
                        },
                        onSelectedIndexChange = { index ->
                            viewModel.setThemeMode(
                                when (index) {
                                    1 -> ThemeMode.LIGHT
                                    2 -> ThemeMode.DARK
                                    else -> ThemeMode.SYSTEM
                                }
                            )
                        }
                    )
                }
            }

            // 可恢复错误提示
            state.errorMessage?.let { message ->
                item(key = "profile-error") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        insideMargin = PaddingValues(14.dp),
                        colors = CardDefaults.defaultColors(
                            color = MiuixTheme.colorScheme.errorContainer,
                            contentColor = MiuixTheme.colorScheme.onErrorContainer
                        )
                    ) {
                        Text(
                            text = message,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (state.permissionState == NotificationPermissionState.DENIED) {
                                TextButton(
                                    text = "去设置",
                                    onClick = openSystemNotificationSettings,
                                    modifier = Modifier.height(48.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            TextButton(
                                text = "关闭提示",
                                onClick = viewModel::clearError,
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            // 退出登录危险按钮
            item(key = "logout-button") {
                Button(
                    onClick = { showLogoutDialog.value = true },
                    colors = ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(52.dp)
                        .semantics { contentDescription = "退出登录按钮" }
                ) {
                    Text(
                        text = "退出登录",
                        style = MiuixTheme.textStyles.button,
                        color = MiuixTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 提醒时间编辑 SuperDialog
        SuperDialog(
            show = showTimeDialog,
            title = "设置提醒时间",
            summary = "请输入 24 小时制时间（HH:mm）",
            onDismissRequest = { showTimeDialog.value = false }
        ) {
            TextField(
                value = timeInput,
                onValueChange = {
                    timeInput = it
                    timeInputError = null
                },
                label = "提醒时间 HH:mm",
                singleLine = true,
                borderColor = if (timeInputError != null) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
            timeInputError?.let { err ->
                Text(
                    text = err,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    text = "取消",
                    onClick = { showTimeDialog.value = false },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                TextButton(
                    text = "保存时间",
                    onClick = {
                        val parts = timeInput.trim().split(":")
                        val hour = parts.getOrNull(0)?.toIntOrNull()
                        val minute = parts.getOrNull(1)?.takeIf { it.length == 2 }?.toIntOrNull()
                        val valid = parts.size == 2 && hour != null && hour in 0..23 && minute != null && minute in 0..59
                        if (valid) {
                            viewModel.updateReminderTime(String.format(Locale.ROOT, "%02d:%02d", hour, minute))
                            showTimeDialog.value = false
                        } else {
                            timeInputError = "请输入有效时间，例如 20:00"
                        }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
            }
        }

        // 退出登录确认 SuperDialog
        SuperDialog(
            show = showLogoutDialog,
            title = "确认退出登录",
            summary = "退出后需要重新登录才能查看习惯",
            onDismissRequest = { showLogoutDialog.value = false }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    text = "取消",
                    onClick = { showLogoutDialog.value = false },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                TextButton(
                    text = "确认退出",
                    onClick = {
                        showLogoutDialog.value = false
                        onLogout()
                    },
                    colors = dangerTextButtonColors(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
            }
        }
    }
}

@Composable
private fun StatCell(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String = ""
) {
    Column(modifier = modifier) {
        Text(
            text = if (suffix.isEmpty()) value.toString() else "$value$suffix",
            style = MiuixTheme.textStyles.title2.tabular(),
            color = MiuixTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun AchievementBadge(label: String, unlocked: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = Icons.Outlined.EmojiEvents,
            contentDescription = if (unlocked) "${label}成就已达成" else "${label}成就未达成",
            tint = if (unlocked) HabitTheme.streakAmber else MiuixTheme.colorScheme.outline,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = if (unlocked) "已达成" else "未达成",
            style = MiuixTheme.textStyles.footnote2,
            color = if (unlocked) HabitTheme.streakAmber else MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
    }
}
