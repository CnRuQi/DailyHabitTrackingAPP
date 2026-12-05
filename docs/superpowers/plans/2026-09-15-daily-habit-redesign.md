# 小日常现代化重做实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** 在不丢失现有本地数据的前提下，将小日常重做为 Kotlin + Jetpack Compose + Material 3 应用，并补齐现代 UI、状态管理、权限、提醒、安全和测试。

**Architecture:** 单 Activity 承载 Compose Navigation；页面只消费 ViewModel 暴露的 StateFlow，数据由 Repository 统一访问 Room、DataStore 和提醒调度器。旧 habit.db 只在首次启动时由导入器读取，验证成功后业务路径不再直接操作旧 SQLite helper。

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room, DataStore Preferences, ViewModel, StateFlow, WorkManager/AlarmManager, Coil, JUnit, AndroidX Test, Compose UI Test。

**Spec:** docs/superpowers/specs/2026-09-15-daily-habit-redesign-design.md

## Global Constraints

- 保留 applicationId com.example.dailyhabittrackingapp 和现有包名。
- 保留 minSdk 28、targetSdk 36；不新增网络后端。
- 保留旧 habit.db，通过一次性导入迁移数据，不直接删除或覆盖旧库。
- 所有习惯、打卡、提醒查询和修改都必须按 userId 隔离。
- 不依赖远程图片、远程字体或网络服务才能渲染主界面。
- 触控目标至少 48dp；加载、空、错误、权限拒绝和无结果状态必须有可见反馈。
- 执行期间保留工作区已有 README、Gradle、APK、baselineProfiles 和 release 输出。
- 每个任务完成后先运行该任务的验证命令，再进入下一个任务。

## File Structure

- Modify: gradle/libs.versions.toml, app/build.gradle.kts, build.gradle.kts：Kotlin、Compose、Room、DataStore、WorkManager、Coil 和测试依赖。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/App.kt：应用容器和全局依赖组装。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/MainActivity.kt：唯一 Launcher Activity。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/data/local：Room 实体、DAO、数据库。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/data/legacy/LegacyDatabaseImporter.kt：旧库读取、校验和幂等导入。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/data/repository：认证、习惯、设置 Repository。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/domain/model：稳定的用户、习惯、打卡和设置模型。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/ui/theme：Material 3 颜色、排版、形状、主题。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/ui/navigation：路由和底部导航。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/ui/auth：登录、注册和认证 ViewModel。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/ui/home：首页、日历、搜索、筛选、进度和习惯列表。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/ui/habit：新增、编辑、图片选择和表单状态。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/ui/profile：统计、徽章、主题、提醒和退出登录。
- Create: app/src/main/java/com/example/dailyhabittrackingapp/reminder：通知、调度、权限和重启恢复。
- Test: app/src/test 和 app/src/androidTest：密码、导入、Repository、ViewModel、迁移和 Compose 流程测试。
- Modify: app/src/main/AndroidManifest.xml：新的 Launcher Activity、通知/重启权限和 receiver。
- Delete only after acceptance: 旧 Java Activity、旧 HabitAdapter、旧 SQLite helper 的业务调用和不再使用的 XML 资源。

---

### Task 1: 固定基线与构建入口

**Files:**
- Inspect: settings.gradle.kts, build.gradle.kts, gradle/libs.versions.toml, app/build.gradle.kts
- Inspect: app/src/main/AndroidManifest.xml、现有 Java Activity 和测试
- Test: existing local unit test task and clean compile task

**Interfaces:**
- Produces: 当前 applicationId、数据库名称/版本、Launcher Activity、SDK、依赖和工作区变更的基线记录。

- [ ] **Step 1: 检查工作区与项目文件**

~~~powershell
git status --short --branch
rg --files app/src/main app/src/test app/src/androidTest
~~~

Expected: README、Gradle、APK 和 release 输出变更仍存在，不执行 reset、checkout 或清理。

- [ ] **Step 2: 检查构建环境**

~~~powershell
java -version
.\gradlew.bat --version
~~~

Expected: 记录实际 JDK/Gradle 版本；如果 Wrapper 仍尝试写入 C:\.gradle，先改用仓库范围内的 Gradle user home 或获批的构建环境。

- [ ] **Step 3: 运行现有测试**

~~~powershell
.\gradlew.bat test
~~~

Expected: 记录退出码和失败数量；环境阻塞时明确标记为未验证，不把它当作代码失败。

---

### Task 2: 添加 Kotlin、Compose 和应用壳

**Files:**
- Modify: gradle/libs.versions.toml
- Modify: app/build.gradle.kts
- Modify: build.gradle.kts
- Create: app/src/main/java/com/example/dailyhabittrackingapp/App.kt
- Create: app/src/main/java/com/example/dailyhabittrackingapp/MainActivity.kt
- Modify: app/src/main/AndroidManifest.xml
- Test: compileDebugKotlin and assembleDebug

**Interfaces:**
- Produces: AppContainer、MainActivity 和 DailyHabitApp 根 Composable。
- Consumes: 现有 applicationId、包名、minSdk 28 和 targetSdk 36。

- [ ] **Step 1: 添加版本目录依赖**

加入 Kotlin、Compose BOM、Material 3、Lifecycle ViewModel Compose、Navigation Compose、Room KTX/compiler、DataStore、WorkManager KTX、Coil Compose 和测试依赖，版本选择必须与当前 AGP 和 compile SDK 兼容。

- [ ] **Step 2: 启用 Kotlin 和 Compose**

保持现有 Java 11 编译兼容；启用 Compose 编译配置；旧 Java 代码暂时保留，直到对应 Compose 流程通过。

- [ ] **Step 3: 创建空 Compose 壳**

MainActivity 调用 setContent，App 提供 AppContainer 和 DailyHabitApp。根界面先渲染稳定的 Material 3 Surface，不在此阶段删除旧页面。

- [ ] **Step 4: 验证编译**

~~~powershell
.\gradlew.bat :app:compileDebugKotlin :app:assembleDebug
~~~

Expected: exit code 0，debug APK 能安装并显示 Compose 根界面。

---

### Task 3: 建立数据层并导入旧数据库

**Files:**
- Create: domain/model/User.kt, Habit.kt, CheckIn.kt
- Create: data/local/UserEntity.kt, HabitEntity.kt, CheckInEntity.kt
- Create: data/local/UserDao.kt, HabitDao.kt, CheckInDao.kt, AppDatabase.kt
- Create: data/legacy/LegacyDatabaseImporter.kt
- Create: data/repository/AuthRepository.kt, HabitRepository.kt, SettingsRepository.kt
- Create: data/security/PasswordHasher.kt
- Test: LegacyDatabaseImporterTest.kt, HabitRepositoryTest.kt

**Interfaces:**
- HabitRepository.observeHabits(userId: Long, query: String, status: HabitStatus): Flow<List<Habit>>
- HabitRepository.observeTodayProgress(userId: Long): Flow<TodayProgress>
- HabitRepository.setTodayCheckIn(userId: Long, habitId: Long, checked: Boolean)
- HabitRepository.deleteHabit(userId: Long, habitId: Long)
- LegacyDatabaseImporter.importIfNeeded(context: Context, database: AppDatabase): ImportResult
- PasswordHasher.hash(password: CharArray): PasswordDigest
- PasswordHasher.verify(password: CharArray, digest: PasswordDigest): Boolean

- [ ] **Step 1: 先写导入和隔离测试**

覆盖空旧库、单用户数据、两个用户互相隔离、重复导入不重复插入、缺失关联和损坏日期。

- [ ] **Step 2: 定义 Room schema**

使用新的 habit_room.db；实体保留旧 id、user_id 和 habit_id；为 user_id、habit_id、checkin_date 建索引；用唯一约束保证同一用户的同一习惯同一天只能有一条打卡。

- [ ] **Step 3: 实现密码哈希和 Repository**

新注册只保存 salt/hash；Repository 的习惯和打卡修改方法必须显式接收 userId，不暴露 Room Entity 给 UI。

- [ ] **Step 4: 实现幂等导入**

使用临时只读 SQLiteOpenHelper 读取 habit.db，保留原始主键和关联，忽略历史 is_finished 字段；只有数量和关联校验成功后才写入导入标记。

- [ ] **Step 5: 运行数据测试**

~~~powershell
.\gradlew.bat testDebugUnitTest --tests '*LegacyDatabaseImporterTest' --tests '*HabitRepositoryTest'
~~~

Expected: 导入幂等、用户隔离和密码验证全部通过。

---

### Task 4: 主题、导航、会话、登录和注册

**Files:**
- Create: ui/theme/Color.kt, Type.kt, Shape.kt, Theme.kt
- Create: ui/navigation/AppNavGraph.kt, AppRoute.kt
- Create: ui/auth/AuthViewModel.kt, LoginScreen.kt, RegisterScreen.kt
- Modify: App.kt
- Test: AuthViewModelTest.kt, AuthFlowTest.kt

**Interfaces:**
- SessionState: Loading、SignedOut、SignedIn(userId: Long, username: String)
- AuthViewModel.login(username: String, password: String)
- AuthViewModel.register(username: String, password: String, confirmation: String)
- AppRoute: Login、Register、Home、Profile、AddHabit、EditHabit(habitId: Long)

- [ ] **Step 1: 建立 Material 3 主题**

定义低饱和青绿色主色、墨色文字、雾灰表面和暖色成就色；实现浅色、深色、跟随系统三种模式；保证动态颜色不可用时仍有固定 fallback。

- [ ] **Step 2: 实现会话导航**

Signed-out 只能访问登录/注册；Signed-in 进入 Home/Profile 主图；退出时清除认证回退栈，不能通过返回键进入已登录页面。

- [ ] **Step 3: 实现认证状态**

加入就地校验、密码显隐、提交中禁用、重复用户名反馈、键盘安全布局；不得把密码保存到 DataStore 或 SharedPreferences。

- [ ] **Step 4: 测试认证流程**

验证空字段、密码不一致、重复用户名、错误登录、有效登录、退出登录和重新打开应用。

---

### Task 5: 重做首页和习惯流程

**Files:**
- Create: ui/home/HomeViewModel.kt, HomeScreen.kt, TodayProgress.kt
- Create: ui/home/MonthCalendar.kt, HabitList.kt, HabitItem.kt
- Create: ui/habit/HabitEditorViewModel.kt, HabitEditorScreen.kt, ImagePicker.kt
- Test: HomeViewModelTest.kt, HomeFlowTest.kt

**Interfaces:**
- HomeUiState contains habits、query、status、todayProgress、calendarCheckIns、isLoading、errorMessage。
- HomeViewModel.onQueryChanged(query: String)
- HomeViewModel.onStatusChanged(status: HabitStatus)
- HomeViewModel.onCheckInChanged(habitId: Long, checked: Boolean)
- HomeViewModel.undoLastDelete()
- HabitEditorViewModel.save(): SaveResult

- [ ] **Step 1: 测试进度、筛选和连续打卡**

覆盖无习惯、全部/未完成/已完成、标题/描述搜索、今日进度、连续日期、缺少今日打卡和他人打卡数据。

- [ ] **Step 2: 构建首页层级**

顺序为日期与问候、今日进度、紧凑日历、搜索/筛选和习惯列表；使用一个可滚动容器；实现加载、空列表、无搜索结果和错误状态。

- [ ] **Step 3: 实现乐观打卡和撤销删除**

开关先更新 UI，再写入 Repository；失败时回滚；删除使用 Snackbar 撤销，不使用不可逆确认弹窗。

- [ ] **Step 4: 构建新增/编辑页面**

同一套表单支持新增和编辑；标题必填；支持图片预览、相机/相册结果、保留原图片 URI、保存中状态和失败反馈。

- [ ] **Step 5: 运行首页和编辑器测试**

验证添加、显示、搜索、筛选、打卡、撤销打卡、编辑、删除和撤销删除。

---

### Task 6: 重做个人页、主题设置和提醒

**Files:**
- Create: ui/profile/ProfileViewModel.kt, ProfileScreen.kt
- Create: ui/profile/StatsSection.kt, ReminderSection.kt, AchievementSection.kt
- Create: reminder/ReminderScheduler.kt, ReminderReceiver.kt, BootReceiver.kt
- Modify: app/src/main/AndroidManifest.xml
- Test: ReminderSchedulerTest.kt, ProfileFlowTest.kt

**Interfaces:**
- SettingsRepository.observeSettings(userId: Long): Flow<UserSettings>
- SettingsRepository.updateSettings(userId: Long, update: SettingsUpdate)
- ReminderScheduler.schedule(userId: Long, time: LocalTime)
- ReminderScheduler.cancel(userId: Long)
- ReminderScheduler.rescheduleAll(context: Context)
- ProfileUiState contains account、stats、badges、themeMode、reminderState、permissionState。

- [ ] **Step 1: 按用户隔离设置**

将主题模式、提醒开关和提醒时间存储在用户专属 DataStore key 中；退出只清除会话，不清除其他用户设置。

- [ ] **Step 2: 构建个人页分区**

分成概览统计、成就、外观、每日提醒、账户操作；让现有未实现的深色模式变成真实可用的设置。

- [ ] **Step 3: 实现权限感知提醒**

用户主动开启时请求通知权限；展示拒绝/永久拒绝状态；调度和取消操作幂等；设备重启后恢复提醒；通知点击进入当前用户首页。

- [ ] **Step 4: 测试设置和提醒**

验证用户隔离、重复开关、时间持久化、通知权限拒绝和重启恢复逻辑。

---

### Task 7: 无障碍、响应式适配和旧代码清理

**Files:**
- Modify: all ui/** Compose screens and ui/theme/**
- Modify: app/src/main/res/values/strings.xml
- Delete after acceptance: old Java Activity、CalendarAdapter、HabitAdapter
- Delete after acceptance: obsolete XML layouts、animations and drawables
- Test: AccessibilityTest.kt

**Interfaces:**
- Produces: Compose-only production flow with no production caller of HabitDbHelper.

- [ ] **Step 1: 验证无障碍语义**

检查图标按钮描述、开关状态描述、错误信息语义、最小触控区域和动态内容的可读性。

- [ ] **Step 2: 验证不同屏幕**

在窄屏和大屏设备检查键盘 Insets、底部导航、FAB、日历格、长标题、长描述、空状态和错误状态。

- [ ] **Step 3: 证明后再删除旧路径**

使用 rg 确认没有生产代码引用旧 Activity、旧适配器或旧 helper；删除旧文件前保留 legacy importer，直到升级测试完成。

- [ ] **Step 4: 运行静态和 UI 验证**

~~~powershell
.\gradlew.bat :app:lintDebug testDebugUnitTest connectedDebugAndroidTest
~~~

Expected: 无新增 lint 错误，单元测试通过，主 Compose 流程在可用设备上通过。

---

### Task 8: 升级、发布和交接验证

**Files:**
- Modify: README.md only after reviewing the existing staged change
- Inspect: app/release/ without deleting unrelated user artifacts
- Create: docs/release-checklist.md if the final verification needs a durable checklist

**Interfaces:**
- Produces: debug/release APK、升级行为记录和可复现的验证报告。

- [ ] **Step 1: 验证旧库升级**

用旧版本数据库创建两个用户、习惯和打卡，升级后确认数据、原始关联、密码登录和用户隔离。

- [ ] **Step 2: 构建 release**

~~~powershell
.\gradlew.bat :app:assembleDebug :app:assembleRelease :app:lintRelease
~~~

Expected: debug/release APK 都生成，release lint 无新增错误。

- [ ] **Step 3: 手工冒烟**

检查冷启动、登录、注册、新增/编辑/删除、图片、打卡、撤销、搜索/筛选、主题、提醒、通知点击、退出和再次启动。

- [ ] **Step 4: 记录残余风险**

记录设备限制、精确闹钟行为、通知权限行为和无法导入的旧数据行；没有实际退出码和冒烟结果时，不宣称发布就绪。

## 里程碑

- M1：Compose 壳和 Room/导入测试可运行。
- M2：登录、首页、习惯编辑全流程可用。
- M3：个人页、主题、提醒和权限可用。
- M4：旧路径移除、升级测试和 release 验证完成。

## 执行顺序

按 Task 1 到 Task 8 顺序执行。Task 3、Task 4 和 Task 5 是核心闭环；任何数据导入或用户隔离测试失败时，不进入旧代码删除阶段。
