package com.example.dailyhabittrackingapp.ui.home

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyhabittrackingapp.domain.model.Habit
import com.example.dailyhabittrackingapp.domain.model.HabitStatus
import com.example.dailyhabittrackingapp.domain.model.TodayProgress
import com.example.dailyhabittrackingapp.ui.theme.tabular
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.extra.SuperDialog
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.basic.SearchCleanup
import top.yukonga.miuix.kmp.icon.icons.useful.Cancel
import top.yukonga.miuix.kmp.icon.icons.useful.Info
import top.yukonga.miuix.kmp.icon.icons.useful.New
import top.yukonga.miuix.kmp.icon.icons.useful.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    username: String,
    onAddHabit: () -> Unit,
    onEditHabit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val searchFocusRequester = remember { FocusRequester() }
    var searchExpanded by remember { mutableStateOf(false) }
    val isSearchVisible = searchExpanded || state.query.isNotEmpty()
    var displayMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    val showDeleteDialog = remember { mutableStateOf(false) }
    var habitToDelete by remember { mutableStateOf<Habit?>(null) }

    LaunchedEffect(state.snackbarMessage) {
        if (state.snackbarMessage != null) {
            delay(5_000)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(isSearchVisible) {
        if (isSearchVisible) {
            delay(60)
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .background(MiuixTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                title = "小日常",
                largeTitle = "小日常",
                defaultWindowInsetsPadding = false,
                horizontalPadding = 20.dp,
                actions = {
                    IconButton(
                        onClick = {
                            if (isSearchVisible) {
                                viewModel.onQueryChanged("")
                                searchExpanded = false
                            } else {
                                searchExpanded = true
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics {
                                contentDescription = if (isSearchVisible) "收起搜索" else "搜索习惯"
                            }
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Useful.Search,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onAddHabit,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "新增习惯" }
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Useful.New,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("home-list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "overview") {
                    ProgressCard(progress = state.todayProgress, username = username)
                }
                item(key = "calendar") {
                    MonthCalendar(
                        month = displayMonth,
                        checkedDates = state.calendarCheckIns,
                        today = LocalDate.now(),
                        onMonthChange = { displayMonth = it },
                        selectedDate = selectedDate,
                        onDateClick = { selectedDate = it }
                    )
                }
                if (isSearchVisible) {
                    item(key = "search") {
                        TextField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChanged,
                            label = "搜索习惯",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                            insideMargin = DpSize(14.dp, 8.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = MiuixIcons.Useful.Search,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier
                                        .padding(start = 12.dp, end = 8.dp)
                                        .size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (state.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.onQueryChanged("") },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Basic.SearchCleanup,
                                            contentDescription = "清除搜索",
                                            tint = MiuixTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            viewModel.onQueryChanged("")
                                            searchExpanded = false
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Useful.Cancel,
                                            contentDescription = "收起搜索",
                                            tint = MiuixTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home-search-input")
                                .focusRequester(searchFocusRequester)
                        )
                    }
                }
                item(key = "status-tabs") {
                    TabRow(
                        tabs = listOf("全部", "未完成", "已完成"),
                        selectedTabIndex = when (state.status) {
                            HabitStatus.ALL -> 0
                            HabitStatus.UNFINISHED -> 1
                            HabitStatus.FINISHED -> 2
                        },
                        onTabSelected = { index ->
                            viewModel.onStatusChanged(
                                when (index) {
                                    1 -> HabitStatus.UNFINISHED
                                    2 -> HabitStatus.FINISHED
                                    else -> HabitStatus.ALL
                                }
                            )
                        },
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                state.errorMessage?.let { message ->
                    item(key = "home-error") {
                        ErrorBanner(
                            message = message,
                            onRetry = viewModel::clearError
                        )
                    }
                }

                if (state.isLoading) {
                    item(key = "home-loading") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(20.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = null,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(progress = null, size = 22.dp, strokeWidth = 3.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "正在加载今日习惯…",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                )
                            }
                        }
                    }
                } else if (state.habits.isEmpty()) {
                    item(key = "home-empty") {
                        EmptyHabits(
                            hasFilter = state.query.isNotBlank() || state.status != HabitStatus.ALL,
                            onAddHabit = onAddHabit,
                            onReset = {
                                viewModel.onQueryChanged("")
                                viewModel.onStatusChanged(HabitStatus.ALL)
                            }
                        )
                    }
                } else {
                    item(key = "habit-list-title") {
                        SmallTitle(
                            text = "今天的习惯（${state.habits.size}）",
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    items(state.habits, key = { it.id }) { habit ->
                        HabitItem(
                            habit = habit,
                            onCheckedChange = { checked -> viewModel.onCheckInChanged(habit.id, checked) },
                            onEdit = { onEditHabit(habit.id) },
                            onDelete = {
                                habitToDelete = habit
                                showDeleteDialog.value = true
                            }
                        )
                    }
                }
            }
        }

        // 删除确认 SuperDialog（位于顶层 MiuixPopupHost 作用域内）
        SuperDialog(
            show = showDeleteDialog,
            title = "删除习惯",
            summary = habitToDelete?.let { "确定删除「${it.title}」吗？删除后可通过底部提示撤销。" },
            onDismissRequest = { showDeleteDialog.value = false }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    text = "取消",
                    onClick = { showDeleteDialog.value = false },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                TextButton(
                    text = "确认删除",
                    onClick = {
                        val target = habitToDelete
                        showDeleteDialog.value = false
                        if (target != null) viewModel.deleteHabit(target.id)
                    },
                    colors = com.example.dailyhabittrackingapp.ui.theme.dangerTextButtonColors(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
            }
        }

        // 底部浮动撤销提示（Miuix Surface/Card 实现，不依赖 M3 Scaffold）
        state.snackbarMessage?.let { message ->
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MiuixTheme.colorScheme.surfaceContainerHigh,
                contentColor = MiuixTheme.colorScheme.onSurfaceContainer,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.pendingDeletedHabit != null) {
                        TextButton(
                            text = "撤销",
                            onClick = { viewModel.undoLastDelete() },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    TextButton(
                        text = "关闭",
                        onClick = viewModel::clearSnackbar,
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(progress: TodayProgress, username: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
            contentColor = MiuixTheme.colorScheme.onSurfaceContainer
        )
    ) {
        Text(
            text = "${greeting()}，$username",
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onBackgroundVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = progress.percentage / 100f,
                    size = 64.dp,
                    strokeWidth = 6.dp,
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = MiuixTheme.colorScheme.primary,
                        backgroundColor = MiuixTheme.colorScheme.secondaryContainer
                    )
                )
                Text(
                    text = "${progress.percentage}%",
                    style = MiuixTheme.textStyles.title4.tabular(),
                    color = MiuixTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "今日进度",
                    style = MiuixTheme.textStyles.title3,
                    color = MiuixTheme.colorScheme.onSurfaceContainer
                )
                Text(
                    text = "已打卡 ${progress.completed} / ${progress.total} 个习惯",
                    style = MiuixTheme.textStyles.body2.tabular(),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = when {
                        progress.total == 0 -> "添加第一个小目标，从今天开始"
                        progress.completed >= progress.total -> "太棒了，今天已全部完成"
                        else -> "还剩 ${progress.total - progress.completed} 个未完成"
                    },
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyHabits(hasFilter: Boolean, onAddHabit: () -> Unit, onReset: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(24.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = MiuixIcons.Useful.Info,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Text(
            text = if (hasFilter) "没有找到匹配的习惯" else "还没有习惯",
            style = MiuixTheme.textStyles.title3,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )
        Text(
            text = if (hasFilter) "换个关键词，或恢复全部状态查看" else "从一个今天愿意完成的小目标开始",
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )
        if (hasFilter) {
            Button(
                onClick = onReset,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .height(48.dp)
            ) {
                Text("清除筛选", style = MiuixTheme.textStyles.button)
            }
        } else {
            Button(
                onClick = onAddHabit,
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .height(48.dp)
            ) {
                Text(
                    "新建第一个习惯",
                    style = MiuixTheme.textStyles.button,
                    color = MiuixTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(14.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.errorContainer,
            contentColor = MiuixTheme.colorScheme.onErrorContainer
        )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = message,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            TextButton(
                text = "重试",
                onClick = onRetry,
                colors = com.example.dailyhabittrackingapp.ui.theme.dangerTextButtonColors(),
                modifier = Modifier.height(48.dp)
            )
        }
    }
}

private fun greeting(): String = when (java.time.LocalTime.now().hour) {
    in 5..11 -> "早上好"
    in 12..17 -> "下午好"
    else -> "晚上好"
}
