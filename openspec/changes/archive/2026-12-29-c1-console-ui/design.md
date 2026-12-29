# Design

## Context

见 `proposal.md`（为什么做）与 `specs/device-console-ui/spec.md`（行为契约）。当前实现中与本次设计直接相关的现状与约束：

- 入口：`MainActivity`（单 Activity，`enableEdgeToEdge` 未启用）调用 `PureHeadphoneApp(viewModel)`；`AppShell.kt` 内包含 `HeadphoneSection` 枚举（6 个底部 tab）、`Scaffold`、`NavigationBar` 与 6 个私有 Panel，所有文案为硬编码 zh-CN 字符串，测试依赖 `nav_*`、`section_title`、`anc_*`、`eq_*`、`ldac_*`、`touch_*`、`multipoint_*` 等 `testTag`。
- 状态：`AppViewModel` 暴露 `connection`、`ready`、`battery`、`status`（`MutableStateFlow<String?>`）、`anc`、`eq`、`ldac`、`multipointSupported`、`multipointOn`、`touchValues`、`busy`、`permissionDenied`；协议、命令与会话层（`protocol/`、`session/`、`transport/`）与本次界面无关。
- `_touchValues` 只在 `selectTouch` 成功后写入，`refreshAll` 未查询 240 触控当前值（现有面板即显示「未设置」）。
- 场景模式（2026-12-28 经 REA 复核官方 APK）：`SceneViewModel.commandBean` 读命令 8 回包 `[rr, supportIndex]` 并调用 `CommandParserHelper.getSceneModeBean(supportIndex, rr)`；`case 6`（Lolli Pro 3i 实测 `supportIndex=06`）返回 3 个 `SceneBean`：rr `0`=音乐（`setting_cs_music`，`SceneType.MUSIC`）、`1`=游戏（`setting_cs_game`，`SceneType.GAME`）、`2`=空间音效（`setting_cs_spatial_audio_2`，`SceneType.SPACE`）。点击场景项调用 `SceneViewModel.setSceneModeState(item.funValue, …)` → `CommandManager.setSceneModeState(currentRR, targetRR)` → 命令 9、payload `[currentRR, targetRR]`；命令 9 回包 `payload[0]` 为新 rr。`device_exception_7` 资源文本为「当前场景模式已是最佳EQ设置，不建议再自行调整。」，即设备在非音乐场景拒绝 EQ 写入时返回的异常码 `07`。
- 依赖仅 Compose BOM / Material3 / activity-compose / lifecycle / coroutines（见 `docs/dependencies.md`），**不引入 navigation-compose、material-icons-extended、图片加载库**。
- `app-scope` 限制：仅 `BLUETOOTH_CONNECT`（及低版本限定 `BLUETOOTH`），无网络/通知权限；不得出现社区/商城/音乐/我的/登录/AI 等入口；不得引用官方 APK 资源。
- 选定视觉稿：`docs/mockups/c1-console.html` / `c1-console.png`（412x915 的 C1 一屏控制台）。

## Goals / Non-Goals

**Goals:**

- 用纯 Compose 组件 + 自绘 `ImageVector` 还原 C1 视觉（暖白底、白卡、墨黑选中、信号橙点缀），在 412x915 视口内一屏放下全部功能区，小屏/大字体可纵向滚动。
- 屏与屏之间只靠轻量状态切换，保持单 Activity、零新增依赖。
- 所有屏幕拆成无状态 Composable（state + callbacks），无需真机耳机即可用 Compose UI 测试覆盖 C1 各状态与二级页。
- 不改变 `AppViewModel` 现有公共方法签名与任何协议/连接行为，仅补充界面所需事件与时间戳。

**Non-Goals:**

- 不做深色主题、动态取色（Material You）、横屏/平板专用布局、自定义字体。
- 不复刻官方轮播、场景模式页、AI 胶囊、底部五栏；不做动画转场特效（仅保留 Snackbar、进度指示与 Material 默认 ripple/状态变化）。
- 不在本次接入 240 触控当前值查询、LDAC「保存」暂存语义或任何新命令。
- 不重构 `protocol/`、`session/`、`transport/` 或 JVM 单测。

## Decisions

### 1. 单 Activity + 本地屏幕状态，不引入 Navigation 库

`ConsoleApp` 以 `viewModel.ready` 分流：非就绪 -> `LandingScreen`；就绪 -> 控制台壳层。控制台壳层内用 `rememberSaveable` 保存 `ConsoleRoute`（`Console` / `TouchEdit` / `Settings`，密封接口或枚举 + 返回栈简化为单层），二级页用 `BackHandler` 返回 `Console`。断连时 `ready` 变 `false`，整页回到 `LandingScreen`，`ConsoleRoute` 无需跨连接保留。

- 备选：引入 `navigation-compose` 或 `ViewPager`。否决原因：只有两个二级页且无深链需求，新增依赖不划算，也更容易通过「依赖无新增」审计。
- 状态在 `viewModel.ready` 变 `false` 时自然丢弃；重新就绪默认回到 `Console` 首页。

### 2. ViewModel 只加三样界面状态：`StatusEvent`、`syncedAt`、`reconnecting`

1. **`StatusEvent(seq: Long, text: String)`**：`_status` 为 `StateFlow<String?>`，连续两次相同文案（如重复点同一档位）不会重新发射，Snackbar 会漏提示。保留 `_status` 供落地页内联文案，同时新增 `statusEvent: StateFlow<StatusEvent?>`；将 ViewModel 内所有 `_status.value = ...` 收敛到私有 `setStatus(text)`，同时递增 `seq` 发射事件。UI 用 `LaunchedEffect(statusEvent)` 调 `snackbarHostState.showSnackbar(text)`，新事件到来时 `currentSnackbarData?.dismiss()` 后显示最新一条。
2. **`syncedAt: StateFlow<Long?>`**：在 `refreshAll(s)` 完成（`connect()` 成功路径、`refresh()`、自动重连成功路径）后设为当前毫秒；`connect()` 开始与 `disconnect()` 时清空。UI 用 `HH:mm`（`java.time`，minSdk 26 可用）格式化，Ready 且非空时显示「已同步 HH:mm」，否则隐藏该行或显示「尚未同步」。
3. **`reconnecting: StateFlow<Boolean>`**：在 `scheduleAutoReconnect()` 的循环期间置 `true`，成功/耗尽/用户断开时置 `false`，落地页据此显示「正在自动重连…（第 N 次可省略）」与禁用态；具体重试次数不需要暴露。

这些改动不影响现有公共方法签名，JVM 单测无需改动。

### 3. 状态与视觉解耦：无状态屏幕 + `ConsoleUiState`

在 `ConsoleApp` 顶层 `collectAsState` 后组装两个不可变 UI 模型，供纯 Composable 渲染与测试直接构造：

```kotlin
data class ConsoleUiState(
    val battery: DeviceState? = null,
    val anc: AncMode? = null,
    val eq: EqPreset? = null,
    val ldac: LdacOption? = null,
    val touchValues: Map<String, TouchAction> = emptyMap(),
    val busy: Boolean = false,
    val syncedAtLabel: String? = null, // "12:30" 或 null
)
data class LandingUiState(
    val connection: ConnectionState = ConnectionState.Disconnected,
    val permissionDenied: Boolean = false,
    val needsPermission: Boolean = false, // SDK < S 时为 false
    val reconnecting: Boolean = false,
    val busy: Boolean = false,
    val status: String? = null,
)
```

签名约定：`LandingScreen(state, onPrimary, onRequestPermission)`、`ConsoleScreen(state, onAnc, onEq, onLdac, onEditTouch, onOpenSettings)`、`TouchEditScreen(side, values, busy, ready, onSide, onPick, onBack)`、`SettingsScreen(...)`。`enabled` 统一由 `ready && !busy`（落地页按钮由 `!busy`）计算，避免每块区域各自判断。`SettingsScreen` 的双设备卡片仅在 `multipointSupported == true` 时渲染。

### 4. C1 设计 token（`ui/theme/ConsoleTokens.kt`）

浅色单主题，`MaterialTheme(colorScheme = lightColorScheme(...))` 包裹；不跟系统深色切换。核心 token 与示意稿对应关系：

| Token | 值 | 用途 |
|---|---|---|
| `ConsoleBg` | `#F2F2EE` | 页面暖白底 |
| `ConsoleSurface` | `#FFFFFF` | 卡片/tile 底 |
| `ConsoleOutline` | `#E3E4DE` / `#ECEDE7` | 卡片描边 / 内部分隔 |
| `ConsoleText` | `#17191C` | 主文字、选中 tile 底 |
| `ConsoleTextSecondary` | `#4B4F56` | 未选中图标与次文字 |
| `ConsoleTextMuted` | `#6B7078` | 小号说明文字（较示意稿 `#8B8F96` 加深，白底对比度 >= 4.5:1） |
| `ConsoleOffline` | `#9A9EA6` | 仅用于较大字号的「离线」/占位 |
| `ConsoleAccent` | `#E8552B` | 选中胶囊描边、强调链接 |
| `ConsoleAccentSoft` | `#FFF1EA` / `#C33E17` | 选中音效胶囊底 / 文字 |
| `ConsoleAccentIndicator` | `#FF6B3D` | 选中降噪 tile 指示条与图标 |
| `ConsoleSuccess` | `#2FAE5B` | 已连接胶囊圆点 |
| `ConsoleSegmentTrack` | `#E7E8E2` | LDAC 分段轨道 |
| `ConsoleSnackbar` | `#17191C`（白字） | 底部瞬时提示 |

尺寸（dp）：屏幕左右 20、section 间距 21、卡片圆角 18、降噪 tile 圆角 15/高 86、分段控件圆角 14/高 48、胶囊高 44~48（保证 >= 48dp 触控热区，可在不改变视觉高度前提下用 `minimumInteractiveComponentSize` 或 48dp 高度）、顶栏设备名 24sp bold、section 标题 14sp bold、电量数值 28sp bold、正文 12~13sp。边到边：`MainActivity` 开启 `enableEdgeToEdge()`，根布局使用 `statusBarsPadding()` 与 `navigationBarsPadding()`/`imePadding()`，状态栏图标用深色。

### 5. 自绘图标集（`ui/icons/ConsoleIcons.kt`）

以 24dp viewBox 的 `ImageVector.Builder` 手写描边路径（`strokeWidth 1.7f`、round cap/join、`tintColor` 着色），路径与示意稿 SVG 一一对应：

- 降噪：`AncDeep`（同心圆+圆心）、`AncComfort`（5 竖条波形）、`AncWind`（三道风线）、`AncAmbient`（喇叭+声波）、`AncOff`（圆+斜杠）。
- 通用：`Gear`、`ArrowBack`、`ChevronRight`、`Refresh`、`Power`（断开）、`BluetoothSearch`/`Earbuds`（落地页状态图）、`Warning`。

不引入 `material-icons-extended`，不放置任何来自官方 APK 的 drawable。图标 `contentDescription` 按语义提供（如选中 tile 的图标可置空由文字标签承担）。

### 6. 控制台首页布局与交互语义

- 结构：`Column(verticalScroll)`：`ConsoleTopBar`（kicker「EDIFIER LITE」、设备名、`StatusPill("已连接")`、齿轮 `IconButton`）-> `BatteryCard`（三列：左耳/右耳/充电盒，离线用虚线轨道+灰字）-> `AncSection`（标题 + 右侧「当前 <档位>」/「未读取」，5 个 `SelectTile`）-> `EqSection`（「预设均衡器」，4 个 `PillOption`）-> `LdacSection`（标题 + 右侧「当前 <选项>」/「未读取」，3 段 `SegmentedControl`，顺序：关闭 / 44.1/48kHz / 96kHz）-> `TouchSummaryCard`（标题 + 「编辑 >」，左右两列各 3 行：手势 -> 动作，未知显示「未设置」）-> 底部「已同步 HH:mm」纯文本（`marginTop = auto` 或 weight spacer，小屏时自然滚动）。
- 可访问性/测试语义：三个选择组分别用 `Modifier.selectableGroup()` + 每项 `selectable(selected = ..., enabled = ..., role = Role.RadioButton, onClick = ...)`；电量离线项 `contentDescription` 含「离线」；「已同步」行无 `clickable`。统一稳定 `testTag`：`landing_root`、`landing_primary`、`landing_status`、`console_root`、`console_status_pill`、`battery_card`、`anc_<AncMode.name>`、`eq_<EqPreset.name>`、`ldac_<LdacOption.name>`、`touch_summary`、`touch_edit_entry`、`settings_entry`、`settings_refresh`、`settings_disconnect`、`multipoint_toggle`、`touch_side_<EarSide.name>`、`touch_option_<side>_<gesture>_<action>`、`sync_label`。旧 `nav_*` / `section_title` / `anc_*` 等标签随旧壳层废弃。
- 占位规则：`battery == null` 时三列显示「—」；`anc/eq/ldac == null` 时对应组无选中项且标题右侧显示「未读取」。

### 7. 连接落地页状态机

`LandingScreen` 完全由 `LandingUiState` 驱动，主按钮与说明映射如下：

| 条件 | 主按钮 | 说明文案（要点） |
|---|---|---|
| `needsPermission && permissionDenied`（或点击时发现无权限） | 「授予附近设备权限」 -> `RequestPermission(BLUETOOTH_CONNECT)` | 说明仅用于连接自己的 Lolli Pro 3i，拒绝后可重试 |
| `reconnecting == true` | 禁用（显示进度） | 「连接已断开，正在自动重连…」 |
| `connection is Connecting` | 禁用（显示进度） | 「正在连接 Lolli Pro 3i…」 |
| `connection is Handshaking` | 禁用（显示进度） | 「校验中（D8）…」 |
| `connection is Failed` | 「重试」-> `viewModel.connect()` | 展示 `reason` 与配对/官方 App 占用提示 |
| 其他 `Disconnected` | 「连接耳机」-> 有权限则 `viewModel.connect()`，否则请求权限 | 展示 `status`（如未找到已配对设备提示）与配对引导 |

- 权限判定沿用 `viewModel.hasBluetoothPermission()`；「点击时发现无权限则改为拉起权限」保留现有 `ConnectionPanel` 行为，避免首次进入未触发系统弹窗的突兀感。
- 落地页视觉沿用 C1 token：同款 kicker/设备名、白卡包裹状态图标 + 标题 + 说明 + 主按钮（墨黑底白字，高 52dp，圆角 16dp），不使用大插图。

### 8. 触控编辑页

- 顶栏：返回 + 标题「触控」；左耳/右耳用 `SegmentedControl`（两段，选中段墨黑底白字，与 C1 分段控件同源样式）；默认 `EarSide.LEFT`。
- 每个 `TouchGesture`（轻触2下 / 轻触3下 / 长按）一组：灰色小标题 + 白卡内 9 行单选（`TouchAction.entries`：无功能、播放/暂停、上一曲、下一曲、音量加、音量减、降噪模式、场景模式、唤醒手机语音助手），右侧单选圈，选中项加粗；点击调用 `viewModel.selectTouch(side, gesture, action)`。
- 当前值读取 `touchValues["$side:$gesture"]`，缺失时不选中任何行并在组标题右侧显示「未设置」。页面底部说明：「降噪模式 / 场景模式仅切换顶层动作，子项设置首版不提供」。
- 失败/超时由 ViewModel 的 `setStatus` 走 Snackbar；`_touchValues` 仅成功时更新，天然保持原值。`busy` 时整页选项禁用，返回按钮始终可用。

### 9. 设置页

- 顶栏：返回 + 标题「设置」。
- 设备信息卡：设备名「Lolli Pro 3i」、连接状态胶囊（复用 `stateLabel` 映射「已连接并就绪」等）、「已同步 HH:mm」（无则「尚未同步」）。
- 操作卡：「刷新状态」（`viewModel.refresh()`，`ready && !busy` 可用）、「断开」（`viewModel.disconnect()`，断开后 `ready=false` 自动回落落地页）；未就绪时（若从落地页进入设置需保留入口则入口在落地页右上角也可打开设置，显示「连接耳机」主按钮）。为确保「未连接时提供连接耳机入口」可测，`LandingScreen` 顶栏右侧同样放齿轮打开设置页。
- 双设备卡片：仅 `multipointSupported == true` 渲染 `Switch`（状态 `multipointOn`，`onCheckedChange = { viewModel.setMultipoint(it) }`，`enabled = ready && !busy`）；`false`/`null` 时整卡不组合，不显示「不支持」文案（与现规范「隐藏入口」一致）。
- 页脚小字：「EDIFIER Lite · 离线可用」（不引入版本/更新入口）。

### 10. 测试策略

- JVM 单测（52 个）不改动，继续覆盖协议/会话/归约/权限。
- 仪器测试：
  - 保留 `AppShellUiTest`（`createAndroidComposeRule<MainActivity>`）但重写断言：落地页可见（`landing_root`、`landing_primary` 存在，文案含「Lolli Pro 3i」），并继续断言禁区文案（社区、商城、登录、注册、漫翻译、漫问漫答、AI、购物、直播、帖子、论坛）出现 0 次；因测试环境可能已授权或未授权，主按钮文案两种都接受（按 tag 断言存在）。
  - 新增 `ConsoleScreensTest`（`createComposeRule` 直接 `setContent` 无状态屏幕，不依赖真机连接）：就绪态首页一屏可见全部区块、`anc/eq/ldac` 选中态与回调参数正确、LDAC 无「保存」文字、未读取占位「未读取」、busy 时不可点、`sync_label` 无点击行为；`TouchEditScreen` 每组 9 项、切换右耳、选中回调参数正确、失败保持由状态决定；`SettingsScreen` 刷新/断开回调、`multipointSupported=false` 无开关、`true` 时出现开关；`LandingScreen` 各 `ConnectionState` 按钮与禁用态。
  - 新增测试文件不改动 `androidTest` 依赖（`ui-test-junit4` 与 `ui-test-manifest` 已在）。

### 11. 文件组织（`com.kewen.pureheadphone`）

```text
AppShell.kt                    -> 保留 PureHeadphoneApp(viewModel) 入口，委托给 ui.ConsoleApp
ui/ConsoleApp.kt               -> 根分流、SnackbarHost、ConsoleRoute 本地导航
ui/LandingScreen.kt
ui/ConsoleScreen.kt            -> ConsoleScreen + BatteryCard/AncSection/EqSection/LdacSection/TouchSummaryCard
ui/TouchEditScreen.kt
ui/SettingsScreen.kt
ui/components/ConsoleComponents.kt  -> StatusPill, StatusTile, PillOption, SegmentedControl, SectionHeader 等
ui/theme/ConsoleTokens.kt
ui/icons/ConsoleIcons.kt
```

`HeadphoneSection` 枚举与旧 Panel 一并删除；`HeadphoneSection` 仅 `AppShellUiTest` 引用，同变更内重写。所有文案沿用项目习惯直接内置在 Composable 的 zh-CN 字符串中，不新增 `strings.xml` 搬迁。

### 12. 场景模式协议与音效联动（2026-12-28 追加）

- **命令（2026-12-28 官方 App 真机抓帧复核）**：`ProtocolConstants` 新增 `CMD_GAME_STATE_QUERY = 0x08`、`CMD_GAME_STATE_SET = 0x09`。查询 `AA EC 08 00 00 9E` → 回包 payload `[rr, supportIndex]`（实测 `00 06` → 音乐、`supportIndex=6`）。设置 payload `[目标场景 rr]`（**1 字节**，0=音乐、1=游戏、2=空间音效）：音乐→游戏 `AA EC 09 00 01 01 A1` → `BB EC 09 00 01 01 B2`；音乐→空间音效 `AA EC 09 00 01 02 A2` → `BB EC 09 00 01 02 B3`；空间音效→音乐 `AA EC 09 00 01 00 A0` → `BB EC 09 00 01 00 B1`；随后官方均发命令 8 回查。切换后音效查询 213 在非音乐场景回 `BB EC D5 00 01 FF 7C`（`0xFF` 表示无可用预设），切回音乐后恢复为 `00`。
- **解析**：`LolliCommands` 新增 `enum class SceneMode(value, label)`（`MUSIC("音乐")`、`GAME("游戏")`、`SPACE("空间音效")`）、`gameStateQuery()`、`setScene(target)`、`parseGameState(payload)`（长度 ≥2 且 rr ∈ 0..2，忽略 supportIndex 仅作 Lolli Pro 3i 适配）、`parseSceneRr(payload)`（长度 ≥1）、`isEqUnavailable(payload)`（单字节 `0xFF`）；`deviceExceptionMessage` 增加 `0x07 -> "当前场景模式已是最佳EQ设置，不建议再自行调整。"`。`DeviceSnapshot` 增加 `scene: SceneMode?`，归约处理命令 8/9 帧；`CMD_EQ_QUERY` 收到 0xFF 时将 `eq` 置为 null（不保留旧场景预 设）。
- **ViewModel**：新增 `scene: StateFlow<SceneMode?>`，纳入 `snapshot()/applySnapshot` 与 `refreshAll` 的 `queryScene(s)`；`onEvent` 收到 8/9 帧更新场景并在非 busy 时回查 213 刷新音效；新增 `selectScene(target)`：
  1. 目标与当前相同 → 不下发命令 9，仅 `setStatus("场景模式：<label>")`；
  2. 下发命令 9 `[target.value]`；成功后查询命令 8 回读，rr 等于目标才更新选中态并追加查询 213 刷新音效，随后 `setStatus("场景模式：<label>")`；回读不一致 → `setStatus("场景切换未生效，当前为 <label>")`；超时 → 「设置场景模式超时，已保持原模式」；设备异常/错误走 `setStatus`。
- **UI 布局**：控制台在「降噪」与「音效」之间新增 `SceneSection`：`SectionHeader("场景模式") + CurrentValueHint("当前", scene?.label)` 与 `SegmentedControl`（Surface 风格，3 段：音乐/游戏/空间音效，`testTag = "scene_<SceneMode.name>"`，顺序即 `SceneMode.entries`）。新增 `ConsoleUiState.scene`，`ConsoleApp` 收集 `viewModel.scene` 并传入 `onScene = viewModel::selectScene`。
- **音效联动**：`EqSection` 计算 `eqLocked = scene != null && scene != SceneMode.MUSIC`；锁定时 4 个音效胶囊 `enabled = false`（沿用颜色乘 alpha 的禁用样式，呈灰色不可点）、不显示任何选中项，标题提示显示「当前 不可用」（不再展示旧预设），并在胶囊下方显示 `eq_lock_notice` 文案「当前场景模式已是最佳EQ设置，不建议再自行调整。」；`scene == MUSIC` 或 `scene == null` 时保持可点、按 `eq` 显示选中项且不显示说明。设备在非音乐场景回 213=`0xFF` 时快照 `eq=null`；切回音乐后 `selectScene` 回查 213 恢复真实预设。
- **布局高度**：新增场景区约 99dp；412x915 视口内总高约 845dp，仍在可用高度内；在 360x804dp（OnePlus NE2210）上页面需纵向滚动约 100dp，符合规格「更小屏幕允许纵向滚动」。
- **测试**：JVM 增加场景黄金帧/解析/异常 07 文案/快照归约用例；`ConsoleScreensTest` 更新就绪样例（`scene = MUSIC`）、未读取计数（4 处「当前 未读取」）并新增场景选中/回调、游戏与空间音效置灰+提示、切回音乐恢复、未读取仍可点、busy 禁用等用例。

### 13. 应用启动图标（自适应图标，方案 E「墨黑降噪靶心」）

- 用户从 5 个候选（`docs/icon-candidates/compare-icons.html`，A 墨黑单耳声波 / B 暖白单耳声波 / C 信号橙单耳声波 / D 墨黑双耳豆 / E 墨黑降噪靶心）中选定 **E**。
- 资源结构（全部自绘，无官方 APK 资源）：
  - `res/values/colors.xml`：`ic_launcher_background = #121417`（墨黑底）。
  - `res/drawable/ic_launcher_foreground.xml`：108dp 自适应前景矢量，`viewportWidth/Height = 512` 直接复用 `docs/icon-candidates/icon-e.svg` 几何：外环 r=146 描边 24 橙色 `#FF6B3D`（alpha 0.95）、内环 r=102 描边 16 橙色（alpha 0.45）、耳豆椭圆 (256,226) rx45/ry42 + 圆角耳柄（16 圆角，240..272 × 248..332）暖白 `#F4F4F0`、中心动圈点 r=14.5 橙色。
  - `res/drawable/ic_launcher_monochrome.xml`：Android 13+ 主题图标单色层（外环 + 耳豆轮廓，中心点以 `fillType="evenOdd"` 挖空）。
  - `res/mipmap-anydpi-v26/ic_launcher.xml` 与 `ic_launcher_round.xml`：`<adaptive-icon>` 引用背景色、前景与 monochrome（minSdk 26，无需旧版 PNG）。
  - `AndroidManifest.xml <application>` 增加 `android:icon="@mipmap/ic_launcher"`、`android:roundIcon="@mipmap/ic_launcher_round"`；不新增权限/依赖。
- 验证：`assembleDebug` + `testDebugUnitTest`（59 项，含 `ManifestPermissionsTest`）通过；真机安装后 ColorOS 桌面应用抽屉中图标按圆角方形遮罩正确渲染（`docs/captures/c1-console-ui/21-launcher-icon-e.png`）。

### 14. 应用名称改为「EDIFIER Lite」（2026-12-28 追加）

- 用户指定应用显示名为 **EDIFIER Lite**：`AndroidManifest.xml <application android:label="EDIFIER Lite">`（桌面图标下方名称、最近任务、系统应用信息均显示该名称）。
- 应用内品牌文案同步：控制台与落地页顶栏 kicker `PURE HEADPHONE` → `EDIFIER LITE`；落地页与设置页页脚「纯耳机 · 离线可用」→「EDIFIER Lite · 离线可用」。
- 保持不变：`applicationId` / 包名 `com.kewen.pureheadphone`（保证覆盖安装与数据延续）、Kotlin 入口名 `PureHeadphoneApp`、`docs/icon-candidates` 及历史归档文档中的旧称；目标设备名 `EDIFIER Lolli Pro 3i` 不变。
- 验证：`assembleDebug` + `testDebugUnitTest`（59 项）+ `connectedDebugAndroidTest`（22 项，`AppShellUiTest`/`ConsoleScreensTest` 页脚断言更新）通过；真机桌面图标名称显示「EDIFIER Lite」，应用内顶栏/页脚显示新文案。

## Risks / Trade-offs

- [小屏/大字体下 5 个降噪 tile 文案换行或挤压] -> tile 使用 `weight(1f)` + 文本单行 11sp，必要时 `maxLines=2` 居中；根布局可纵向滚动兜底，并在 360dp 宽模拟器/真机截图回归。
- [新增场景模式区后 360x804dp 真机无法一屏显示全部内容] -> 规格只要求 412x915 视口内完整可见，更小屏幕允许纵向滚动；真机截图确认滚动自然、底部同步时间固定。
- [场景切换后设备自动调整音效] -> 命令 8 回读确认后立刻回查 213（EQ）刷新显示；设备主动上报 8/9 帧时同样回查。
- [非音乐场景锁定规则与官方行为可能存在细节差异] -> 按用户要求「仅音乐场景可调音效」实现；设备异常 07 仍映射官方文案作为兜底提示。
- [示意稿弱化文字色 `#8B8F96` 在白底对比度不足] -> 实现 token 将小号说明文字加深为 `#6B7078`，仅大字号占位/离线保留 `#9A9EA6`；视觉差异接受。
- [Snackbar 与连续相同状态文案不触发] -> 使用带递增 `seq` 的 `StatusEvent`，每次 `setStatus` 必发新事件。
- [Snackbar 被快速连续事件淹没] -> 新事件先 `dismiss()` 当前 Snackbar 再显示最新一条，保持「最新状态优先」。
- [`_touchValues` 无初始查询，首次进入触控编辑页全部显示「未设置」] -> 已有行为，首版沿用；在页内以「未设置」明确表达未知，不猜测。240 读取列入 Open Questions 后续单项变更。
- [移除 `HeadphoneSection` 导致旧 UI 测试编译失败] -> 同一变更内重写 `AppShellUiTest` 并新增 `ConsoleScreensTest`，先改测试后跑 `connectedDebugAndroidTest`。
- [Compose `ImageVector` 手写路径与示意稿图标有细微差异] -> 路径直接取自 `docs/mockups/c1-console.html` 的 SVG，预览渲染后目视核对。
- [边到边（Android 15+ 强制）下内容被系统栏遮挡] -> `enableEdgeToEdge()` + 根布局 insets padding，落地页与二级页同样处理；真机检查状态栏/手势条区域。
- [后台强制深色（force dark）可能反色浅色界面] -> 在主题中固定浅色并避免依赖系统 `darkColorScheme`；Compose 默认不做 auto force-dark，无需额外开关。

## Migration Plan

- 纯界面替换，无数据/协议迁移；一次性切换后旧 6 tab 界面不再存在。
- 回滚：`git revert` 本次提交即可（未触及协议层与存储）；`docs/mockups/` 为未跟踪草稿，是否保留由实现者决定。
- 验证路径：`gradlew testDebugUnitTest`（52 项通过）-> `gradlew assembleDebug` -> `gradlew connectedDebugAndroidTest`（连接中的 OnePlus NE2210）-> 真机对照 `docs/mockups/c1-console.png` 检查一屏布局、降噪/音效/LDAC 切换、触控编辑、设置页刷新/断开、断连/重连落地页、权限拒绝路径，并归档截图与结果到 `docs/`。

## Open Questions

- 深色主题是否作为后续独立变更（本次固定浅色）。

## Decisions（2026-12-28 追加：触控当前值回读与降噪子项）

见 `specs/touch-controls/spec.md` 与 `docs/lolli-pro-3i-commands.md` §11 追加抓帧。解决原 Open Question「240 接入 refreshAll」并补齐降噪子项。

1. **240/241 回包统一解析**：真机抓帧确认 payload = `[group, class1, class2?]`（官方 `ControlSettingViewModel.updateGroupSelected`）；`group`=combineIndex，`class1`=顶层动作，`class2`=降噪模式 5 位子项位图（bit0 深度降噪、bit1 舒适降噪、bit2 防风噪、bit3 环境声、bit4 降噪关）。241 顶层普通动作回包 2 字节，降噪模式回包 3 字节并伴随设备 240 上报。`LolliCommands.parseTapState` 解析，无效长度/未知动作值返回 `Err`。
2. **数据模型**：`TouchSetting(action: TouchAction, subMask: Int?)` 取代裸 `TouchAction`；`AncTouchOption` 枚举绑定 bit0..4 ↔ `AncMode`；`TouchMap` 增加 `sideGestureOf` 反查、`key`、`setAncSubFrame`、位图选中/计数/标签、`toggleAncMask`、`isValidAncMask`（最初按官方客户端规则实现 2~3 项校验；**同日按用户要求解除为 1~5 项**，仅拦截取消最后一项，见第 13 组任务与 §Decisions 追加说明）。
3. **ViewModel 读取与更新**：`refreshAll` 末尾调用 `queryTouch(s)`，顺序查询 6 个 combineIndex 的 240（单条 1.2s 超时，失败/非法静默跳过，不弹 Snackbar），聚合后一次性替换 `_touchValues`；`connect()` 开始、`disconnect()`、进入 Disconnected 时清空旧值；`onEvent` 收到 240/241 帧同步更新；`selectTouch` 成功后按回包解析（降噪模式带回 mask）；新增 `toggleTouchAncSub(side, gesture, option)`：本地校验（越界仅 `setStatus("只能选择 2~3 项")` 不下发）→ 241 `[ci, 07, newMask]` → 以回包解析更新，失败/超时保持原值并提示。
4. **UI**：`TouchEditScreen` 在动作列表的「降噪模式」行下方展开子项面板（仅当前动作=降噪模式时）：米白底圆角块、标题「降噪子项」+「已选 n/5」、5 个 `AncSubChip`（3+2 两行，48dp 高、`toggleable` Checkbox 语义、`testTag` `touch_anc_sub_<OPTION>`，选中=浅橙底+橙描边+勾）；busy/未就绪禁用；面板 `testTag` `touch_anc_sub_panel`、计数 `touch_anc_sub_count`。说明文案更新为「降噪模式可自由选择 1~5 个档位参与触控循环；场景模式及其他动作直接切换。」（原按官方 2~3 项实现，同日按用户要求解除，见文末追加说明）；首页摘要仍只显示动作名（用户确认）。
5. **测试**：JVM 增加 `TouchModelsTest`（反查、位序、mask 解码 0x13/0x19、2~3 校验、子项写帧黄金帧）与 `LolliCommandsTest`（240 回包、241 回显、异常解析）；Compose UI 测试增加子项面板显示、切右耳隐藏、点击回调、busy 禁用与点击不触发，更新旧文案断言。
6. **场景模式边界**：官方实测 Lolli Pro 3i 场景模式在触控中无子项（2 字节回包、界面无子菜单），保持仅顶层下发。

### 追加（2026-12-28）：解除 2~3 项限制

用户要求让 5 个降噪档位全部可写入耳机触控循环。协议 `mask` 本身是 5 位、固件仅存储位图，2~3 项只是官方客户端规则；本 App 将 `ANC_SUB_MIN=1 / ANC_SUB_MAX=5`，`TouchMap.isValidAncMask(newMask)` 仅拦截计数为 0 的取消操作（提示「至少选择 1 项」），其余 1~5 项（含全选 `0x1F`）均允许下发 `[combineIndex, 0x07, mask]`；UI 计数改「已选 n/5」。全选写帧 `AA EC F1 00 03 01 07 1F B1`。固件是否接受 `0x1F` 并持久化已由真机验证通过（2026-12-29：全选后杀进程重启，240 回读仍为 `0x1F`，见 tasks.md 第 13 组与验证文档 §10.4）。
