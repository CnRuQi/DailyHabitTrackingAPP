# 小日常

小日常是一款 Android 每日习惯追踪应用。它帮助用户创建习惯、记录每日打卡、查看连续天数和完成趋势，并通过每日提醒维持持续行动。

当前项目正在从旧版 Java/XML 实现过渡到 Kotlin + Jetpack Compose。新的 Compose 流程已经承载登录、首页、习惯编辑、个人页和提醒设置；旧 Java/XML Activity、适配器和 SQLite helper 仍暂时保留，用于升级兼容和后续清理。

## 功能

- 用户注册、登录、记住登录状态和退出登录
- 习惯新增、编辑、删除、撤销删除和图片添加
- 相册选择、相机拍摄、持久化图片 URI 和大图采样
- 今日打卡、撤销打卡、完成率和连续打卡天数
- 月历查看、习惯搜索以及全部/未完成/已完成筛选
- 个人统计、连续打卡成就和浅色/深色/跟随系统主题
- 每日提醒、通知权限反馈、精确闹钟权限降级和设备重启恢复
- 通知点击后回到当前登录用户的首页
- 空列表、加载中、错误、无搜索结果和权限拒绝状态
- 首次启动读取旧版 `habit.db`，保留用户、习惯和打卡数据

## 技术栈

- Kotlin 2.2.10
- Jetpack Compose、Miuix 0.7.2（界面组件与主题底座，设计契约见 `DESIGN.md`）、Navigation Compose
- AndroidX ViewModel、Lifecycle、StateFlow
- Room 2.7.2：新数据库 `habit_room.db`
- DataStore Preferences：会话和用户设置
- AlarmManager：每日提醒和重启恢复
- KSP、Kotlin Coroutines
- JUnit、AndroidX Test、Compose UI Test

### 版本要求

| 项目 | 版本 |
| --- | --- |
| Gradle Wrapper | 9.7.1 |
| Android Gradle Plugin | 9.3.1（内置 Kotlin） |
| Compile SDK | 36 |
| Target SDK | 36 |
| Min SDK | 28 |
| Gradle 运行时 JDK | 21 |
| Java 源码兼容级别 | 11 |

## 项目结构

~~~text
app/src/main/java/com/example/dailyhabittrackingapp/
├── data/
│   ├── legacy/       旧 habit.db 只读导入
│   ├── local/        Room 实体、DAO 和数据库
│   ├── repository/   认证、习惯和设置仓库
│   └── security/     PBKDF2 密码哈希
├── domain/model/     用户、习惯、会话和设置模型
├── reminder/         提醒调度、通知和开机恢复
└── ui/
    ├── auth/         登录和注册
    ├── habit/        新增和编辑习惯
    ├── home/         首页、日历、搜索、筛选和打卡
    ├── navigation/   Compose 导航
    ├── profile/      统计、成就、主题、提醒和退出
    └── theme/        Miuix 主题（Morning Ledger 晨光手账 Token）
~~~

应用采用单 Activity 结构，数据流向如下：

~~~text
Compose Screen
    -> ViewModel + StateFlow
        -> Repository
            -> Room / DataStore / AlarmManager
~~~

所有习惯、打卡和用户设置查询都带有当前 `userId`，避免不同账户之间互相读取或修改数据。

## 开发环境

### 1. 安装 Android SDK 和 JDK

需要安装 Android SDK Platform 36、Build Tools 36.0.0 以及 JDK 21。

项目的 `local.properties` 不提交到版本库。若 Android Studio 找不到 SDK，请在项目根目录创建或修改该文件：

~~~properties
sdk.dir=<你的 Android SDK 路径，例如 C\:\\Android\\Sdk>
~~~

### 2. 构建源与 CI

项目使用官方构建源（Gradle Wrapper 使用 `https://services.gradle.org/distributions/gradle-9.7.1-bin.zip`，插件与依赖仓库使用 `google()`、`mavenCentral()` 与 `gradlePluginPortal()`），避免镜像站拦截或缺失依赖导致构建失败。

项目已接入 GitHub Actions CI（`.github/workflows/android-ci.yml`），在每次推送 `main` 或发起 PR 时自动执行 Debug 构建、JVM/Robolectric 单测、AndroidTest 编译与 Lint 检查。

## 构建和测试

在项目根目录打开 PowerShell：

~~~powershell
$env:JAVA_HOME = '<你的 JDK 21 根目录>'
$env:ANDROID_HOME = '<你的 Android SDK 根目录>'
.\gradlew.bat :app:assembleDebug
~~~

常用命令：

~~~powershell
# 编译 Kotlin
.\gradlew.bat :app:compileDebugKotlin

# 构建 Debug APK
.\gradlew.bat :app:assembleDebug

# 构建 Release APK（当前未配置签名）
.\gradlew.bat :app:assembleRelease

# 运行 JVM 单元测试
.\gradlew.bat :app:testDebugUnitTest

# 编译 AndroidTest
.\gradlew.bat :app:compileDebugAndroidTestKotlin

# 连接设备或模拟器后运行 AndroidTest
.\gradlew.bat :app:connectedDebugAndroidTest

# 运行 Lint
.\gradlew.bat :app:lintDebug :app:lintRelease
~~~

构建产物默认位于：

~~~text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release-unsigned.apk
~~~

`assembleRelease` 默认产出未签名 APK（`app/build.gradle.kts` 不内置签名密钥与口令）。仓库中已跟踪的 `app/release/app-release.apk` 为先前的 Kotlin + Compose 签名构建（`5bb238e`，2026-12-05，Miuix 0.7.2 重建前版本）；如需包含最新 Miuix 界面的正式包，请在本地使用仓库外独立管理的签名密钥重新签名构建。若设备曾安装过不同签名密钥构建的旧版本，需先卸载后再安装。

## 旧版数据迁移

应用首次启动时会检查应用内部数据库目录中的旧版 `habit.db`：

1. 以只读方式读取 `tb_user`、`tb_habit` 和 `tb_checkin`。
2. 校验用户、习惯、打卡的主键和关联关系。
3. 将旧版明文密码迁移为 PBKDF2-HMAC-SHA256 的 salt/hash。
4. 标准化旧版 `yyyy/MM/dd` 打卡日期。
5. 将数据写入新的 `habit_room.db`，成功后记录一次性导入标记。

导入过程不会覆盖旧数据库，也不会把旧版 `is_finished` 字段当作新的打卡状态。若导入失败，不会写入完成标记，应用下次启动可以再次尝试。

## 当前状态和限制

- 云同步、多设备账号、社交、分享和排行榜尚未实现。
- 当前模型仍是每日习惯，不包含复杂周期规则。
- 旧 Java/XML 文件仍在源码树中，待完成升级验证和真机冒烟后删除。
- Android 设备上的通知权限、精确闹钟、相机和相册行为需要在真机或可用模拟器上验收。
- `app/build.gradle.kts` 未内置正式签名配置，Release 签名密钥需在本地仓库外独立管理（`app/release/app-release.apk` 仍为 Miuix 0.7.2 重建前的 `5bb238e` 签名包，待本地使用外部密钥重新打包）。

设计说明和实施计划位于：

- `docs/superpowers/specs/2026-09-15-daily-habit-redesign-design.md`
- `docs/superpowers/plans/2026-09-15-daily-habit-redesign.md`
