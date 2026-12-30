# DESIGN.md — 小日常（DailyHabitTrackingAPP）Miuix 设计系统契约

## 1. 模式与范围
- Work Type: Brownfield Redesign（Miuix 底座整体重建） | Surface Mode: `Operate`（首页打卡效率优先）+ `Read`（统计与设置说明）
- 底座: `top.yukonga.miuix.kmp:miuix-android:0.7.2` + Compose BOM `2025.11.00`；保留 `AppContainer`、Room、DataStore、`ReminderScheduler`、闹钟/通知事件、`LegacyDatabaseImporter` 与所有现有 ViewModel 公开方法契约
- 导航：登录/注册 `AuthNavGraph`；已登录底部 Miuix `NavigationBar` 2 项「首页」「我的」（保留原有语义文本与 `AppRoute` 路由）；`AddHabit`/`EditHabit` 用 `SmallTopAppBar` + 返回

## 2. 视觉母题、配色与深度策略
- Visual Motif: **Morning Ledger（晨光手账）** — 暖纸白画布 + 森系青绿主色 + 少量琥珀连续打卡点缀；传递「轻松、可持续的日常生长」，而非冷科技风
- Palette Strategy: Committed（青绿为唯一主锚，琥珀点缀 `<5%` 面积；打卡完成态必须「青绿/勾图标 + 文本或勾选语义」双编码，不单靠颜色）
- Depth Strategy: 明度分层（暖纸 `surface` → 白纸 `surfaceContainer` 卡片 → 浅青 `secondaryContainer` 内嵌输入/标签），零毛玻璃、少阴影

## 3. 构图原型与区块节奏
- 首页纵向节奏：大标题 `TopAppBar`（标题「小日常」，副信息为用户名问候）→ 今日概览 `Card`（左：`CircularProgressIndicator` 进度环叠 tabular 百分比，右：`todayProgress.completed/total` 已打卡数、剩余数；仅用真实 state 字段）→ `MonthCalendar` 月历卡（`Card` 容器，保留原有月份切换与日期回调；打卡日实色圆/勾，今日描边环，未来日弱化）→ 搜索 `TextField`（默认收起，由顶栏「搜索习惯」图标一键展开并自动聚焦，收起时清空 query 防隐形过滤）+ 状态 `TabRow`（`ALL` 全部 / `UNFINISHED` 未完成 / `FINISHED` 已完成，映射 `HabitStatus`）→ 习惯 `LazyColumn` 卡片列表（左侧 48dp 打卡勾选热区、标题+内容摘要+时间/连续天数徽标、缩略图若 `imageUri` 非空、编辑与删除按钮；删除 `SuperDialog` 确认，删除后保留撤销提示与 `undoLastDelete`）
- 习惯编辑 `HabitEditorScreen`：返回栏 → 基础 `Card`（标题 `TextField` 必填、内容多行 `TextField`）→ 时间与提醒 `Card`（日期、时间字段/选择弹窗，绑定 `onDateChanged`/`onTimeChanged`）→ 图片 `Card`（拍照/相册入口保留 `ImagePicker` 与现有 launcher、预览与移除）→ 底部主按钮 `Button`（`isSaving` 时禁用并显示进度，`errorMessage` 内联错误卡 + 自动聚焦标题）
- 个人页 `ProfileScreen`：账号头卡 → 统计 `Card`（`stats.totalHabits`/`totalCheckIns`/`completedToday`/`maxStreak` 真实数据 + `HabitStats` 文案，tabular 数字）→ 提醒设置 `Card`（`SuperSwitch` 绑定 `settings.reminderEnabled` 与 `setReminderEnabled`，提醒时间 `SuperArrow` 弹时间选择绑定 `updateReminderTime`）→ 外观 `Card`（主题 `SuperDropdown` 绑定 `ThemeMode.SYSTEM/LIGHT/DARK` → `setThemeMode`，全局即时生效）→ 通知权限状态内联卡（`GRANTED`/`DENIED`/`UNKNOWN` 与系统设置引导）→ 退出登录危险色按钮 + `SuperDialog` 二次确认
- 登录/注册 `AuthScreens`：品牌字标与一句定位语 + `Card` 表单（用户名、密码 `PasswordVisualTransformation` + 显隐 `trailingIcon`、注册确认密码、登录 `SuperCheckbox` 记住我 `remember`）→ 主按钮（提交中禁用 + 进度，未提交不禁用）→ 内联错误提示与 `FocusRequester` 首错聚焦 → 切换登录/注册 `TextButton` 文本按钮

## 4. 字体栈与光学层级
- 字体族：`FontFamily.Default`；中文仅 `FontWeight.Normal`(400) 与 `FontWeight.SemiBold`(600)/`FontWeight.Bold`(700)，禁 200/800 与斜体标题
- 覆写 `defaultTextStyles`：与 Miuix 层级对齐，`title1` 32sp/600、`title2` 24sp/600、`title3` 20sp/600、`subtitle` 14sp/600、`body1` 16sp/400、`body2` 14sp/400、`main` 16sp/400、`paragraph` 16sp/400、`footnote1` 13sp/400
- 统计、百分比、连续天数数字开启 `fontFeatureSettings = "tnum"`；所有可点目标 `>=48.dp`，图标按钮带 `contentDescription`，打卡控件提供 `Role.Checkbox`/`stateDescription` 语义

## 5. 语义 Token 映射（Light / Dark，经 WCAG 对比度实测）
| Semantic / Miuix Role | Light | Dark | 用途与实测对比 |
| :--- | :--- | :--- | :--- |
| `surface` / `background` | `#F7F5EF` | `#131A16` | 暖纸画布 / 深橄榄炭灰画布 |
| `surfaceContainer` / `surfaceVariant` | `#FFFFFF` | `#1C2620` | 卡片底色（Miuix `Card` 默认取 `surfaceContainer`） |
| `secondaryContainer` / `surfaceContainerHigh` | `#E6EFE8` | `#24342B` | TextField 底色与内嵌标签容器 |
| `onSecondaryContainer` | `#1E3B2B` | `#D4E5D9` | 输入标签/次容器文字（10.4:1 / 10.0:1） |
| `primary` / `onPrimary` | `#1F7A50` / `#FFFFFF` | `#5CC78E` / `#0B1F14` | 主按钮/选中态（5.3:1 / 8.2:1） |
| `primaryContainer` / `onPrimaryContainer` | `#D8F0E2` / `#0E4A2D` | `#1B3D2C` / `#8FE5B5` | 已打卡徽标/选中胶囊（8.6:1 / 8.0:1） |
| `tertiaryContainer` / `onTertiaryContainer` | 同 `primaryContainer` | 同 `primaryContainer` | 强调容器安全别名 |
| `onBackground` / `onSurface` / `onSurfaceContainer` | `#1D2620` | `#ECF2ED` | 主文字（>14:1） |
| `onBackgroundVariant` / `onSurfaceVariantSummary` / `onSurfaceVariantActions` / `onSurfaceContainerVariant` / `onSurfaceContainerHigh` | `#4E5B53` | `#A8B5AC` | 次级与摘要文字（>=6.5:1，覆盖默认低对比灰） |
| `outline` | `#76857A` | `#6B7F70` | 交互描边（>=3.6:1） |
| `dividerLine` | `#E2E7DF` | `#2A3830` | 分组分隔线 |
| `error` / `errorContainer` / `onErrorContainer` | `#C93024` / `#FDF0EE` / `#7A1B13` | `#FF8A80` / `#3A1514` / `#FFD2CC` | 错误与删除危险动作 |
| 扩展 `LocalHabitColors.streakAmber` / `streakAmberContainer` | `#8A5A00` / `#F5EBD7` | `#E8B45A` / `#332915` | 连续打卡琥珀点缀（>=5.4:1，配文本/图标） |

## 6. 组件解剖、五态与默认否决（Plan Self-Test）
- 主题接线：`ThemeMode` 映射 `isDark`（`SYSTEM` 用 `isSystemInDarkTheme()`），根部使用 `MiuixTheme(colors = lightColorScheme(...)/darkColorScheme(...), textStyles = ...)` 包覆全部 Compose 页面（含 `AppRoot` 启动态），使个人页主题开关实时全局生效
- 五态：`AppRoot` 启动迁移 Loading（`CircularProgressIndicator(progress = null)` + 文案）/ 迁移失败 Error 卡（重试 `onRetry`）；首页 Loading / 无习惯 Empty（「新建习惯」CTA）/ 筛选无结果 Empty（「清除筛选」）/ `errorMessage` 可恢复错误 / Ideal；个人页 Loading / Error / 权限未授予 Partial / Ideal
- `SuperDialog` 必须位于 Miuix `Scaffold` 弹窗宿主内（嵌套内层 `Scaffold` 设 `popupHost = {}`）；Snackbar 用 Miuix 官方兼容的 `snackbarHost`（M3 `SnackbarHost` 仅作宿主容器）或自定义提示卡
- Plan Self-Test：与 GuardPass 冷钢蓝安全卡匣完全不同（暖纸绿晨光手账 + 进度环/月历节奏）；否决伪造统计数字、仅颜色区分打卡状态、把表单保存按钮提交前永久禁用、Material3 `Scaffold`/`AlertDialog`/`Switch` 残留、旧 iOS 胶囊样式残留
