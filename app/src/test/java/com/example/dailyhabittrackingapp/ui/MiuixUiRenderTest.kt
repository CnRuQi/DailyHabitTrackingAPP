package com.example.dailyhabittrackingapp.ui

import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.dailyhabittrackingapp.data.local.AppDatabase
import com.example.dailyhabittrackingapp.data.local.CheckInEntity
import com.example.dailyhabittrackingapp.data.local.HabitEntity
import com.example.dailyhabittrackingapp.data.local.UserEntity
import com.example.dailyhabittrackingapp.data.repository.AuthRepository
import com.example.dailyhabittrackingapp.data.repository.AuthResult
import com.example.dailyhabittrackingapp.data.repository.HabitRepository
import com.example.dailyhabittrackingapp.data.repository.SettingsRepository
import com.example.dailyhabittrackingapp.data.repository.SessionStore
import com.example.dailyhabittrackingapp.domain.model.HabitStatus
import com.example.dailyhabittrackingapp.domain.model.Session
import com.example.dailyhabittrackingapp.domain.model.SessionState
import com.example.dailyhabittrackingapp.domain.model.ThemeMode
import com.example.dailyhabittrackingapp.reminder.ReminderScheduleResult
import com.example.dailyhabittrackingapp.reminder.ReminderController
import com.example.dailyhabittrackingapp.ui.auth.AuthUiState
import com.example.dailyhabittrackingapp.ui.auth.LoginScreen
import com.example.dailyhabittrackingapp.ui.auth.RegisterScreen
import com.example.dailyhabittrackingapp.ui.habit.HabitEditorScreen
import com.example.dailyhabittrackingapp.ui.habit.HabitEditorViewModel
import com.example.dailyhabittrackingapp.ui.home.HomeScreen
import com.example.dailyhabittrackingapp.ui.home.HomeViewModel
import com.example.dailyhabittrackingapp.ui.profile.NotificationPermissionState
import com.example.dailyhabittrackingapp.ui.profile.ProfileScreen
import com.example.dailyhabittrackingapp.ui.profile.ProfileViewModel
import com.example.dailyhabittrackingapp.ui.theme.DailyHabitTheme
import com.example.dailyhabittrackingapp.ui.theme.LedgerPaperDark
import com.example.dailyhabittrackingapp.ui.theme.LedgerPaperLight
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiuixUiRenderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var habitRepository: HabitRepository
    private lateinit var settingsRepository: SettingsRepository
    private val userId = 1L
    private val today: LocalDate = LocalDate.now()

    private val fakeReminderController = object : ReminderController {
        val scheduled = mutableListOf<Pair<Long, LocalTime>>()
        override fun schedule(userId: Long, time: LocalTime): ReminderScheduleResult {
            scheduled += userId to time
            return ReminderScheduleResult.Scheduled
        }

        override fun cancel(userId: Long) = Unit
    }

    @Before
    fun setUpDatabase() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        habitRepository = HabitRepository(db)
        settingsRepository = SettingsRepository(db.userSettingsDao())
        runBlocking {
            db.userDao().insert(
                UserEntity(
                    id = userId,
                    username = "晨光用户",
                    passwordHash = "test-hash",
                    passwordSalt = "test-salt"
                )
            )
        }
    }

    @After
    fun tearDownDatabase() {
        if (::db.isInitialized && db.isOpen) db.close()
    }

    private class MemorySessionStore : SessionStore {
        var session: Session? = null
        override suspend fun read(): Session? = session
        override suspend fun write(session: Session) {
            this.session = session
        }

        override suspend fun clear() {
            session = null
        }
    }

    private suspend fun seedHabits(): Triple<Long, Long, Long> {
        val currentMonth = YearMonth.now()
        val idA = habitRepository.addHabit(
            userId,
            com.example.dailyhabittrackingapp.domain.model.HabitInput(
                title = "晨间阅读",
                content = "每天读二十页书，保持输入",
                date = today.toString(),
                time = "07:30"
            )
        )
        val idB = habitRepository.addHabit(
            userId,
            com.example.dailyhabittrackingapp.domain.model.HabitInput(
                title = "晚间拉伸",
                content = "睡前放松肩颈十分钟",
                date = today.toString(),
                time = "21:00"
            )
        )
        val idC = habitRepository.addHabit(
            userId,
            com.example.dailyhabittrackingapp.domain.model.HabitInput(
                title = "喝水八杯",
                content = "",
                date = today.toString(),
                time = "09:00"
            )
        )
        // A 今天+前两天连续打卡 => streak=3；本月2号补一条历史打卡供月历渲染
        db.checkInDao().insert(CheckInEntity(userId = userId, habitId = idA, checkinDate = today.toString()))
        db.checkInDao().insert(CheckInEntity(userId = userId, habitId = idA, checkinDate = today.minusDays(1).toString()))
        db.checkInDao().insert(CheckInEntity(userId = userId, habitId = idA, checkinDate = today.minusDays(2).toString()))
        val historicalDay = if (today.dayOfMonth == 2) currentMonth.atDay(1) else currentMonth.atDay(2)
        db.checkInDao().insert(
            CheckInEntity(
                userId = userId,
                habitId = idB,
                checkinDate = historicalDay.toString()
            )
        )
        return Triple(idA, idB, idC)
    }

    /** 同时推进 Robolectric 主 Looper、协程与 Compose 时钟，直到条件满足或超时。 */
    private fun settleUntil(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        var satisfied = condition()
        while (!satisfied && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idle()
            satisfied = condition()
        }
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertTrue("settleUntil 超时未满足条件", satisfied || condition())
    }

    private fun settle() = settleUntil(timeoutMs = 1_200) { true }

    private fun findComposeView(view: android.view.View): android.view.View? {
        if (view.javaClass.name == "androidx.compose.ui.platform.AndroidComposeView") return view
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                findComposeView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun auditRootDir(): File {
        val configured = System.getProperty("miuix.audit.dir")?.trim().orEmpty()
        val root = if (configured.isNotEmpty()) {
            File(configured)
        } else {
            File(System.getProperty("java.io.tmpdir"), "dailyhabit-miuix-audit")
        }
        if (!root.exists()) root.mkdirs()
        return root
    }

    private fun capturePng(name: String, tag: String = "canvas"): Bitmap {
        composeRule.mainClock.advanceTimeBy(800)
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
        val bitmap = composeRule.runOnIdle {
            val semNode = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
            val r = semNode.boundsInRoot
            val w = r.width.toInt().coerceAtLeast(1)
            val h = r.height.toInt().coerceAtLeast(1)
            val ownerObj = semNode.layoutInfo.javaClass.methods
                .first { it.name.startsWith("getOwner") }
                .invoke(semNode.layoutInfo)
            val composeView = ownerObj as android.view.View
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.translate(-r.left, -r.top)
            composeView.draw(canvas)
            bmp
        }
        assertTrue("截图位图宽度异常: ${bitmap.width}", bitmap.width >= 300)
        assertTrue("截图位图高度异常: ${bitmap.height}", bitmap.height >= 500)
        val distinct = HashSet<Int>()
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                distinct.add(bitmap.getPixel(x, y))
                x += 24
            }
            y += 24
        }
        assertTrue("截图颜色单一疑似空白: ${distinct.size} ($name)", distinct.size > 30)
        val dir = File(auditRootDir(), "screenshots")
        dir.mkdirs()
        val file = File(dir, "dailyhabit-$name.png")
        file.outputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            output.flush()
        }
        assertTrue("PNG 文件应大于 15KB: $file (${file.length()})", file.length() > 15 * 1024)
        return bitmap
    }

    private fun lumOf(p: Int): Double {
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }


    // ------------------------------------------------------------------
    // a) 登录 / 注册：渲染、输入、密码显隐、记住我、错误态与按钮五态
    // ------------------------------------------------------------------
    @Test
    fun loginRenderInputVisibilityRememberErrorAndThemeSwitch() {
        var uiState by mutableStateOf(AuthUiState(remember = true))
        var loginClicks = 0
        var registerClicks = 0
        var themeMode by mutableStateOf(ThemeMode.LIGHT)

        composeRule.setContent {
            DailyHabitTheme(themeMode = themeMode) {
                Box(
                    modifier = Modifier
                        .testTag("canvas")
                        .requiredSize(393.dp, 852.dp)
                ) {
                    LoginScreen(
                        state = uiState,
                        onUsernameChanged = { uiState = uiState.copy(username = it, errorMessage = null) },
                        onPasswordChanged = { uiState = uiState.copy(password = it, errorMessage = null) },
                        onRememberChanged = { uiState = uiState.copy(remember = it) },
                        onLogin = { loginClicks++ },
                        onRegister = { registerClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithText("小日常").assertIsDisplayed()
        composeRule.onNodeWithText("欢迎回来").assertIsDisplayed()
        composeRule.onNodeWithText("登录").assertIsEnabled()

        // 输入用户名与密码（Miuix TextField 使用 hasSetTextAction 精确定位输入节点）
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("晨间行者")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("habit2026")
        composeRule.runOnIdle { assertEquals("晨间行者", uiState.username); assertEquals("habit2026", uiState.password) }

        // 密码显隐切换
        composeRule.onNodeWithContentDescription("显示密码").assertIsDisplayed().performClick()
        settle()
        composeRule.onNodeWithContentDescription("隐藏密码").assertIsDisplayed().performClick()
        settle()
        composeRule.onNodeWithContentDescription("显示密码").assertIsDisplayed()

        // 记住我 SuperCheckbox 切换
        composeRule.onNodeWithText("保持登录").performClick()
        composeRule.runOnIdle { assertFalse(uiState.remember) }

        // 未提交时按钮可点并触发回调
        composeRule.onNodeWithText("登录").performClick()
        composeRule.runOnIdle { assertEquals(1, loginClicks) }

        // 浅色理想态截图（先滚动回顶部）
        settle()
        capturePng("login-light")

        // 错误态：errorContainer 高对比卡片文案 + 自动聚焦不崩溃
        composeRule.runOnIdle { uiState = uiState.copy(errorMessage = "用户名或密码错误") }
        settle()
        composeRule.onNodeWithText("用户名或密码错误").assertIsDisplayed()

        // 提交中禁用防重
        composeRule.runOnIdle { uiState = uiState.copy(isSubmitting = true) }
        settle()
        composeRule.onNodeWithText("登录中…").assertIsNotEnabled()

        // 切深色主题并恢复可提交状态，验证深色渲染与截图
        composeRule.runOnIdle {
            uiState = uiState.copy(isSubmitting = false)
            themeMode = ThemeMode.DARK
        }
        settle()
        composeRule.onNodeWithText("小日常").assertIsDisplayed()
        capturePng("login-dark")
    }

    @Test
    fun registerScreenFieldsAndCallbacks() {
        var uiState by mutableStateOf(AuthUiState())
        var registerClicks = 0
        var backClicks = 0

        composeRule.setContent {
            DailyHabitTheme(themeMode = ThemeMode.LIGHT) {
                Box(modifier = Modifier.testTag("canvas").requiredSize(393.dp, 852.dp)) {
                    RegisterScreen(
                        state = uiState,
                        onUsernameChanged = { uiState = uiState.copy(username = it) },
                        onPasswordChanged = { uiState = uiState.copy(password = it) },
                        onConfirmationChanged = { uiState = uiState.copy(confirmation = it) },
                        onRegister = { registerClicks++ },
                        onBack = { backClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithText("创建账户").assertIsDisplayed()
        assertEquals(3, composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        composeRule.onAllNodes(hasSetTextAction())[2].performTextInput("abc12345")
        composeRule.runOnIdle { assertEquals("abc12345", uiState.confirmation) }
        composeRule.onNodeWithText("注册新账户").performClick()
        composeRule.runOnIdle { assertEquals(1, registerClicks) }
        composeRule.onNodeWithText("已有账号？去登录").performClick()
        composeRule.runOnIdle { assertEquals(1, backClicks) }
    }

    // ------------------------------------------------------------------
    // b) + d) 首页：进度、月历、打卡闭环、Tab 筛选、搜索、删除 SuperDialog 与撤销
    // ------------------------------------------------------------------
    @Test
    fun homeProgressTabsCheckInDeleteDialogUndoAndDarkTheme() = runBlocking<Unit> {
        val (idA, idB, idC) = seedHabits()
        val viewModel = HomeViewModel(userId = userId, repository = habitRepository)
        var themeMode by mutableStateOf(ThemeMode.LIGHT)
        var addClicks = 0

        composeRule.setContent {
            DailyHabitTheme(themeMode = themeMode) {
                Box(modifier = Modifier.testTag("canvas").requiredSize(393.dp, 852.dp)) {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        HomeScreen(
                            viewModel = viewModel,
                            username = "晨光用户",
                            onAddHabit = { addClicks++ },
                            onEditHabit = { },
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }

        settleUntil {
            val s = viewModel.uiState.value
            !s.isLoading && s.habits.size == 3
        }

        composeRule.onNodeWithText("今日进度").assertIsDisplayed()
        composeRule.onNodeWithText("已打卡 1 / 3 个习惯").assertIsDisplayed()
        // 首屏初始未滚动位置即可看到第一条习惯标题（Operate 纵向预算验收）
        val firstHabitTitle = viewModel.uiState.value.habits.first().title
        val firstHabitBounds = composeRule.onNodeWithText(firstHabitTitle, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val rootHeight = composeRule.onNodeWithTag("canvas").fetchSemanticsNode().boundsInRoot.height
        println("FIRST_HABIT_FOLD title=$firstHabitTitle topPx=${firstHabitBounds.top} bottomPx=${firstHabitBounds.bottom} rootPx=$rootHeight")
        assertTrue(
            "第一条习惯标题应出现在首屏 85% 高度以内，实际 top=${firstHabitBounds.top} rootH=$rootHeight",
            firstHabitBounds.top < rootHeight * 0.85f
        )
        assertTrue(
            "第一条习惯标题应完整处于视口内，bottom=${firstHabitBounds.bottom} rootH=$rootHeight",
            firstHabitBounds.bottom <= rootHeight
        )
        capturePng("home-light")
        composeRule.onNodeWithTag("home-list").performScrollToNode(hasText("连续 3 天"))
        settle()
        composeRule.onNodeWithText("连续 3 天").assertIsDisplayed()

        // 打卡控件：触发真实 ViewModel + Room 状态更新
        composeRule.onNodeWithTag("home-list").performScrollToNode(hasText("晚间拉伸"))
        settle()
        composeRule.onNodeWithContentDescription("打卡：晚间拉伸").assertIsDisplayed().performClick()
        settleUntil {
            viewModel.uiState.value.habits.firstOrNull { it.id == idB }?.isFinishedToday == true &&
                runBlocking { habitRepository.findHabit(userId, idB) }?.isFinishedToday == true
        }
        assertEquals(2, viewModel.uiState.value.todayProgress.completed)

        // 再次点击取消打卡，验证双向切换
        composeRule.onNodeWithContentDescription("打卡：晚间拉伸").performClick()
        settleUntil {
            runBlocking { habitRepository.findHabit(userId, idB) }?.isFinishedToday == false
        }

        // Tab 切换：已完成 / 未完成 / 全部
        composeRule.onNodeWithTag("home-list").performScrollToNode(hasText("已完成"))
        settle()
        composeRule.onNodeWithText("已完成").performClick()
        settleUntil {
            viewModel.uiState.value.status == HabitStatus.FINISHED &&
                viewModel.uiState.value.habits.map { it.id }.toSet() == setOf(idA)
        }
        composeRule.onNodeWithText("未完成").performClick()
        settleUntil {
            viewModel.uiState.value.status == HabitStatus.UNFINISHED &&
                viewModel.uiState.value.habits.map { it.id }.toSet() == setOf(idB, idC)
        }
        composeRule.onNodeWithText("全部").performClick()
        settleUntil {
            viewModel.uiState.value.status == HabitStatus.ALL && viewModel.uiState.value.habits.size == 3
        }

        // 顶栏展开搜索 -> 搜索过滤与清除
        composeRule.onNodeWithContentDescription("搜索习惯").performClick()
        settle()
        composeRule.onNodeWithTag("home-search-input").performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput("晨间")
        settleUntil {
            viewModel.uiState.value.habits.map { it.id }.toSet() == setOf(idA)
        }
        composeRule.onNodeWithContentDescription("清除搜索").performClick()
        settleUntil { viewModel.uiState.value.query.isEmpty() && viewModel.uiState.value.habits.size == 3 }

        // 删除确认 SuperDialog：证明 MiuixPopupHost 接线真实可用
        composeRule.onNodeWithTag("home-list").performScrollToNode(hasText("晨间阅读"))
        settle()
        composeRule.onNodeWithContentDescription("删除晨间阅读").performScrollTo().performClick()
        settleUntil { composeRule.onAllNodesWithText("确认删除").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText("删除习惯").assertIsDisplayed()
        composeRule.onNodeWithText("确认删除").assertIsDisplayed()
        capturePng("home-dialog-light")

        // 确认删除 -> 数据库减少一条 + 撤销提示出现
        composeRule.onNodeWithText("确认删除").performClick()
        settleUntil {
            runBlocking { habitRepository.findHabit(userId, idA) == null } &&
                viewModel.uiState.value.snackbarMessage != null
        }
        composeRule.onNodeWithText("撤销").assertIsDisplayed()

        // 撤销删除 -> 数据库恢复
        composeRule.onNodeWithText("撤销").performClick()
        settleUntil { runBlocking { habitRepository.findHabit(userId, idA) != null } }
        assertNotNull(habitRepository.findHabit(userId, idA))

        // 回到列表顶部并切深色主题截图
        composeRule.onNodeWithTag("home-list").performScrollToNode(hasText("今日进度"))
        composeRule.runOnIdle { themeMode = ThemeMode.DARK }
        settle()
        composeRule.onNodeWithText("今日进度").assertIsDisplayed()
        capturePng("home-dark")
    }

    // ------------------------------------------------------------------
    // c) + d) 个人页：真实统计、SuperDropdown 主题全局即时生效、时间/退出 SuperDialog
    // ------------------------------------------------------------------
    @Test
    fun profileStatsThemeDropdownDialogsAndGlobalThemeClosure() = runBlocking<Unit> {
        seedHabits()
        val viewModel = ProfileViewModel(
            userId = userId,
            username = "晨光用户",
            habitRepository = habitRepository,
            settingsRepository = settingsRepository,
            reminderScheduler = fakeReminderController,
            initialPermissionState = NotificationPermissionState.GRANTED
        )
        var observedSurface: Color = Color.Transparent
        var logoutClicks = 0

        composeRule.setContent {
            val settingsFlow = remember { settingsRepository.observeSettings(userId).map { it.themeMode } }
            val themeMode by settingsFlow.collectAsState(initial = ThemeMode.SYSTEM)
            DailyHabitTheme(themeMode = themeMode) {
                val currentSurface = MiuixTheme.colorScheme.surface
                SideEffect { observedSurface = currentSurface }
                Box(modifier = Modifier.testTag("canvas").requiredSize(393.dp, 852.dp)) {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        ProfileScreen(
                            viewModel = viewModel,
                            onLogout = { logoutClicks++ },
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }

        settleUntil { !viewModel.uiState.value.isLoading }
        composeRule.runOnIdle { assertEquals(LedgerPaperLight, observedSurface) }
        composeRule.onNodeWithText("我的").assertIsDisplayed()
        composeRule.onNodeWithText("晨光用户").assertIsDisplayed()
        composeRule.onNodeWithText("数据统计").assertIsDisplayed()
        capturePng("profile-light")

        // 滚到外观 SuperDropdown 并打开弹出菜单（验证 MiuixPopupHost 对 ListPopup 的支持）
        composeRule.onNodeWithTag("profile-list").performScrollToNode(hasText("主题模式"))
        settle()
        composeRule.onNodeWithText("主题模式").performClick()
        val darkOption = hasText("深色").and(hasClickAction())
        settleUntil { composeRule.onAllNodes(darkOption).fetchSemanticsNodes().isNotEmpty() }

        // 选择「深色」：Room 持久化 + ViewModel 状态 + 根部 MiuixTheme 色板立即变更
        composeRule.onAllNodes(darkOption)[0].performClick()
        settleUntil {
            settingsRepository.observeSettings(userId).let { flow ->
                // 用 ViewModel 状态与主题色板判断即时生效，数据库持久化在循环后一次性校验
                viewModel.uiState.value.settings.themeMode == ThemeMode.DARK
            } && observedSurface == LedgerPaperDark
        }
        assertEquals(ThemeMode.DARK, settingsRepository.observeSettings(userId).first().themeMode)
        composeRule.onNodeWithTag("profile-list").performScrollToNode(hasText("数据统计"))
        settle()
        assertEquals(LedgerPaperDark, observedSurface)
        capturePng("profile-dark")

        // 提醒时间 SuperDialog 编辑并落库
        composeRule.onNodeWithTag("profile-list").performScrollToNode(hasText("提醒时间"))
        settle()
        composeRule.onNodeWithText("提醒时间").performClick()
        settleUntil { composeRule.onAllNodesWithText("保存时间").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText("设置提醒时间").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("21:45")
        composeRule.onNodeWithText("保存时间").performClick()
        settleUntil {
            viewModel.uiState.value.settings.reminderTime == "21:45" &&
                settingsRepository.observeSettings(userId).let { true }
        }
        assertEquals("21:45", settingsRepository.observeSettings(userId).first().reminderTime)

        // 退出登录 SuperDialog 确认回调
        composeRule.onNodeWithTag("profile-list").performScrollToNode(hasText("退出登录"))
        settle()
        val beforeLogoutDialog = capturePng("profile-before-logout-dark")
        composeRule.onNodeWithContentDescription("退出登录按钮").performClick()
        settleUntil { composeRule.onAllNodesWithText("确认退出登录").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText("确认退出登录").assertIsDisplayed()
        composeRule.onNodeWithText("确认退出").assertIsDisplayed()
        val logoutDialogBmp = capturePng("profile-logout-dialog-dark")
        val cornerBefore = lumOf(beforeLogoutDialog.getPixel(8, 8))
        val cornerAfter = lumOf(logoutDialogBmp.getPixel(8, 8))
        File(auditRootDir(), "screenshots/dailyhabit-profile-before-logout-dark.png").delete()
        println("LOGOUT_DIALOG_DIM_PROBE before=$cornerBefore after=$cornerAfter")
        assertTrue("退出确认弹窗全屏遮罩压暗应生效: $cornerBefore -> $cornerAfter", cornerAfter < cornerBefore - 2.0)
        composeRule.onNodeWithText("确认退出").performClick()
        composeRule.runOnIdle { assertEquals(1, logoutClicks) }
    }

    // ------------------------------------------------------------------
    // 编辑页：表单渲染、必填校验红字、输入与保存落库回调闭环
    // ------------------------------------------------------------------
    @Test
    fun habitEditorValidationInputAndRealSave() = runBlocking<Unit> {
        val viewModel = HabitEditorViewModel(
            userId = userId,
            habitId = null,
            repository = habitRepository
        )
        var savedCalls = 0
        var backCalls = 0
        var themeMode by mutableStateOf(ThemeMode.LIGHT)

        composeRule.setContent {
            DailyHabitTheme(themeMode = themeMode) {
                Box(modifier = Modifier.testTag("canvas").requiredSize(393.dp, 852.dp)) {
                    Scaffold(modifier = Modifier.fillMaxSize()) { outerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(outerPadding)) {
                            HabitEditorScreen(
                                viewModel = viewModel,
                                isEditing = false,
                                onBack = { backCalls++ },
                                onSaved = { savedCalls++ }
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("新建习惯").assertIsDisplayed()
        composeRule.onNodeWithText("保存习惯").assertIsEnabled().performClick()
        settleUntil { viewModel.uiState.value.errorMessage == "请输入习惯名称" }
        composeRule.onNodeWithText("请输入习惯名称").assertIsDisplayed()
        assertEquals(0, savedCalls)

        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("晨跑三公里")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("沿着公园慢跑，保持呼吸")
        composeRule.runOnIdle {
            viewModel.onDateChanged("2026-12-30")
            viewModel.onTimeChanged("06:30")
        }
        settle()
        composeRule.onNodeWithText("拍照").assertIsDisplayed()
        composeRule.onNodeWithText("从相册选择").assertIsDisplayed()
        composeRule.onNodeWithText("保存习惯").assertIsEnabled()
        capturePng("editor-light")

        composeRule.onNodeWithText("保存习惯").performClick()
        settleUntil { savedCalls == 1 && !viewModel.uiState.value.isSaving }
        val habits = habitRepository.observeHabits(userId).first()
        assertEquals(1, habits.size)
        assertEquals("晨跑三公里", habits.first().title)
        assertEquals("06:30", habits.first().time)
        assertEquals(1, savedCalls)

        // 深色编辑态也做一次渲染冒烟（不额外要求截图，验证主题切换无残留）
        composeRule.runOnIdle { themeMode = ThemeMode.DARK }
        settle()
        composeRule.onNodeWithText("拍照").assertIsDisplayed()
    }

    // ------------------------------------------------------------------
    // 320.dp 窄屏冒烟：登录 / 注册 / 首页 / 个人页 / 编辑器均无崩溃且宽度精确
    // ------------------------------------------------------------------
    @Test
    fun narrow320dpAllScreensSmoke() = runBlocking<Unit> {
        seedHabits()
        val homeViewModel = HomeViewModel(userId = userId, repository = habitRepository)
        val profileViewModel = ProfileViewModel(
            userId = userId,
            username = "晨光用户",
            habitRepository = habitRepository,
            settingsRepository = settingsRepository,
            reminderScheduler = fakeReminderController,
            initialPermissionState = NotificationPermissionState.DENIED
        )
        val editorViewModel = HabitEditorViewModel(
            userId = userId,
            habitId = null,
            repository = habitRepository
        )
        var page by mutableStateOf(0)

        composeRule.setContent {
            DailyHabitTheme(themeMode = ThemeMode.LIGHT) {
                Box(
                    modifier = Modifier
                        .testTag("narrow-canvas")
                        .requiredSize(320.dp, 640.dp)
                ) {
                    when (page) {
                        0 -> LoginScreen(
                            state = AuthUiState(),
                            onUsernameChanged = {},
                            onPasswordChanged = {},
                            onRememberChanged = {},
                            onLogin = {},
                            onRegister = {}
                        )
                        1 -> RegisterScreen(
                            state = AuthUiState(),
                            onUsernameChanged = {},
                            onPasswordChanged = {},
                            onConfirmationChanged = {},
                            onRegister = {},
                            onBack = {}
                        )
                        2 -> Scaffold(modifier = Modifier.fillMaxSize()) { p ->
                            HomeScreen(
                                viewModel = homeViewModel,
                                username = "晨光用户",
                                onAddHabit = {},
                                onEditHabit = {},
                                contentPadding = p
                            )
                        }
                        3 -> Scaffold(modifier = Modifier.fillMaxSize()) { p ->
                            ProfileScreen(
                                viewModel = profileViewModel,
                                onLogout = {},
                                contentPadding = p
                            )
                        }
                        else -> HabitEditorScreen(
                            viewModel = editorViewModel,
                            isEditing = false,
                            onBack = {},
                            onSaved = {}
                        )
                    }
                }
            }
        }

        for (target in 0..4) {
            composeRule.runOnIdle { page = target }
            settle()
            composeRule.onNodeWithTag("narrow-canvas")
                .assertWidthIsEqualTo(320.dp)
                .assertHeightIsEqualTo(640.dp)
            when (target) {
                0 -> composeRule.onNodeWithText("欢迎回来").assertIsDisplayed()
                1 -> composeRule.onNodeWithText("创建账户").assertIsDisplayed()
                2 -> {
                    settleUntil { !homeViewModel.uiState.value.isLoading }
                    composeRule.onNodeWithText("今日进度").assertIsDisplayed()
                }
                3 -> {
                    settleUntil { !profileViewModel.uiState.value.isLoading }
                    composeRule.onNodeWithText("晨光用户").assertIsDisplayed()
                }
                4 -> composeRule.onNodeWithText("新建习惯").assertIsDisplayed()
            }
        }
    }

    // ------------------------------------------------------------------
    // 客观几何审计：所有可点击节点横向越界为 0、触控尺寸汇总落盘
    // ------------------------------------------------------------------
    @Test
    fun layoutClickableBoundsAndTouchSizeAudit() = runBlocking<Unit> {
        seedHabits()
        val homeViewModel = HomeViewModel(userId = userId, repository = habitRepository)
        val profileViewModel = ProfileViewModel(
            userId = userId,
            username = "晨光用户",
            habitRepository = habitRepository,
            settingsRepository = settingsRepository,
            reminderScheduler = fakeReminderController,
            initialPermissionState = NotificationPermissionState.DENIED
        )
        val editorViewModel = HabitEditorViewModel(
            userId = userId,
            habitId = null,
            repository = habitRepository
        )
        var page by mutableStateOf(0)
        var densityVal = 3f

        composeRule.setContent {
            DailyHabitTheme(themeMode = ThemeMode.LIGHT) {
                densityVal = androidx.compose.ui.platform.LocalDensity.current.density
                Box(modifier = Modifier.testTag("audit-root").requiredSize(393.dp, 852.dp)) {
                    when (page) {
                        0 -> LoginScreen(
                            state = AuthUiState(), onUsernameChanged = {}, onPasswordChanged = {},
                            onRememberChanged = {}, onLogin = {}, onRegister = {}
                        )
                        1 -> Scaffold(modifier = Modifier.fillMaxSize()) { p ->
                            HomeScreen(
                                viewModel = homeViewModel, username = "晨光用户",
                                onAddHabit = {}, onEditHabit = {}, contentPadding = p
                            )
                        }
                        2 -> Scaffold(modifier = Modifier.fillMaxSize()) { p ->
                            ProfileScreen(
                                viewModel = profileViewModel, onLogout = {}, contentPadding = p
                            )
                        }
                        else -> HabitEditorScreen(
                            viewModel = editorViewModel, isEditing = false,
                            onBack = {}, onSaved = {}
                        )
                    }
                }
            }
        }

        val report = StringBuilder("DailyHabit clickable layout audit (393x852dp)\n")
        val names = listOf("login", "home", "profile", "editor")
        for (target in 0..3) {
            composeRule.runOnIdle { page = target }
            settle()
            val root = composeRule.onNodeWithTag("audit-root").fetchSemanticsNode()
            val rw = root.boundsInRoot.width
            val rh = root.boundsInRoot.height
            val clickableNodes = composeRule.onAllNodes(hasClickAction(), useUnmergedTree = false).fetchSemanticsNodes()
            val overflow = mutableListOf<String>()
            val small = mutableListOf<String>()
            report.append("== ${names[target]}: root=${rw}x${rh}, clickable=${clickableNodes.size} ==\n")
            for (n in clickableNodes) {
                val coords = n.layoutInfo.coordinates
                val tl = coords.localToRoot(androidx.compose.ui.geometry.Offset.Zero)
                val w0 = n.size.width.toFloat()
                val h0 = n.size.height.toFloat()
                val b = androidx.compose.ui.geometry.Rect(tl, androidx.compose.ui.geometry.Size(w0, h0))
                if (b.width <= 0f || b.height <= 0f) continue
                val wdp = b.width / densityVal
                val hdp = b.height / densityVal
                val descList: List<String>? = n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { null }
                val textList: List<androidx.compose.ui.text.AnnotatedString>? = n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }
                val desc = descList?.joinToString("") ?: textList?.joinToString(" ") { it.text } ?: "(no-label)"
                if (b.left < -2f || b.right > rw + 2f) {
                    overflow.add("$desc [$wdp x $hdp] left=${b.left} right=${b.right}")
                }
                if (wdp < 44f || hdp < 44f) {
                    small.add("$desc [${"%.1f".format(wdp)}x${"%.1f".format(hdp)}dp]")
                }
                report.append("  $desc: ${"%.1f".format(wdp)}x${"%.1f".format(hdp)}dp at (${"%.1f".format(b.left / densityVal)},${"%.1f".format(b.top / densityVal)})\n")
            }
            report.append("  horizontalOverflow=${overflow.size}: $overflow\n")
            report.append("  under44dp=${small.size}: $small\n")
            assertTrue("${names[target]} 可点击节点横向越界: $overflow", overflow.isEmpty())
        }
        File(auditRootDir(), "dailyhabit-layout-audit.txt").writeText(report.toString(), Charsets.UTF_8)
    }


}
