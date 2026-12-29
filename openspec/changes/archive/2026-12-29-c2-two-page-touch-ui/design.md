# Design

## Context

见 `proposal.md`（为什么做）与 `specs/device-console-ui/spec.md`、`specs/touch-controls/spec.md`（行为契约）。当前实现与本次设计直接相关的现状与约束：

- **外壳**：`ui/ConsoleApp.kt` 以 `viewModel.ready` 分流——非就绪显示 `LandingScreen`，就绪后显示 `ConsoleScreen`，`ConsoleRoute` 枚举（`Console` / `TouchEdit` / `Settings`）与 `rememberSaveable` 处理二级页；`BackHandler` 在任意二级页返回 `Console`；`ready` 变 `false` 时重置路由。根 `Box` 已有 `statusBarsPadding()` / `navigationBarsPadding()`、顶部 `LinearProgressIndicator`（`ready && busy`）与底部 `SnackbarHost`。
- **控制台**：`ui/ConsoleScreen.kt` 在可滚动 `Column` 中依次放 `ConsoleTopBar`、`BatteryCard`、`AncSection`、`SceneSection`、`EqSection`、`LdacSection`、`TouchSummarySection`，底部固定 `SyncFooter`。加入场景模式与触控降噪子项后总高超出 412×915，触控摘要被底部固定区截断；360dp 真机需滚动约 100dp。
- **触控编辑**：`ui/TouchEditScreen.kt` 为「左/右耳 `SegmentedControl` + 3 组 × 9 行 `ChoiceRow`」；当前动作为「降噪模式」时在该行下方展开 `AncSubPanel`（5 个 `AncSubChip`，3+2 两行）。所有回调（`onPick(side, gesture, action)`、`onToggleAncSub(side, gesture, option)`）已由 `AppViewModel.selectTouch` / `toggleTouchAncSub` 提供，且 ViewModel 只在设备回显后更新 `touchValues`，失败/超时保持原值并走 `statusEvent` Snackbar；`busy` 时 ViewModel 也会直接拦截。
- **数据模型**：`TouchAction.entries` 9 项、`TouchGesture.entries`（`DOUBLE_TAP` / `TRIPLE_TAP` / `LONG_PRESS`）、`EarSide.entries`（`LEFT` / `RIGHT`）、`TouchSetting(action, subMask: Int?)`、`TouchMap` 已提供 combineIndex 映射、`ancSelectedCount(mask)`、`ancSelected(mask, option)`、`ancSelectedCount(mask)==0` 等工具；`TouchMap.ANC_SUB_MIN=1 / ANC_SUB_MAX=5`，取消最后一项的提示文案「至少选择 1 项」已由 ViewModel 发出。`subMask == null` 表示尚未读到降噪子项位图。
- **设计 token 与组件**：`ui/theme/ConsoleTokens.kt` 的 C1 固定浅色主题（`Bg #F2F2EE`、`Surface #FFFFFF`、`Outline`、`Text`、`Accent #E8552B`、`AccentIndicator #FF6B3D`、`AccentSoft`、`AccentText`、`Field` 类浅底等）；`ui/components/ConsoleComponents.kt` 已有 `ConsoleCard`、`ConsoleIconButton`、`StatusPill`、`SegmentedControl`、`PillOption`、`SelectTile`、`ChoiceRow`、`SecondaryTopBar`、`PrimaryButton` 等。`ui/icons/ConsoleIcons.kt` 为手写 `ImageVector`（无 material-icons-extended）。
- **依赖**：Compose BOM `2026.06.01` + Material3 + activity-compose + lifecycle + coroutines；**不引入 navigation-compose、material-icons-extended、图片/动画库**。已有 `ExperimentalMaterial3Api` 用法可按需局部 opt-in，但本设计不依赖实验性 API。
- **测试**：`app/src/androidTest/.../ConsoleScreensTest.kt` 直接 `setContent` 测试无状态 Composable（含 `touch_summary`、`touch_edit_entry`、`TouchEditScreen` 的用例需重写）；`AppShellUiTest.kt` 从 `MainActivity` 验证落地页与禁区文案（落地页不变）。JVM 单测为协议/会话/归约，不涉及 UI 布局。
- **OpenSpec 基线**：`c1-console-ui` 已完成但未归档；`device-console-ui` 与 c1 增补的 `touch-controls` 要求目前只存在于 `openspec/changes/c1-console-ui/specs/`。本设计以其为基线，归档顺序为先 `c1-console-ui` 后 `c2-two-page-touch-ui`（`openspec validate` 会给出 2 条「archive would refuse」INFO 提示，属预期）。

## Goals / Non-Goals

**Goals:**

- 就绪态改为「控制 / 触控」双 Tab 单层壳层；不引入导航库，用少量 `rememberSaveable` 本地状态完成 Tab、设置页返回来源与抽屉开关。
- 第一页只保留 5 个控制区，在 412×915 视口内无需滚动完整可见；场景模式→音效联动、LDAC 点选即下发等既有行为不变。
- 第二页实现方案 A：左右耳双栏卡片 + 56dp 动作字段 + 3×3 底部动作抽屉 + 降噪循环上下文卡；复用现有 `selectTouch` / `toggleTouchAncSub` 回调与设备回读语义。
- 抽屉、上下文卡与根 Snackbar / 进度条层级正确：抽屉打开时错误 Snackbar 仍可见、进度条仍可见。
- 所有新 UI 拆成无状态 Composable（状态 + 回调上抛），无需真机耳机即可用 Compose UI 测试覆盖主要状态。

**Non-Goals:**

- 不改变协议、帧格式、`HeadphoneSession`、`transport/` 与 `AppViewModel` 任何公共方法签名；不改 240/241 语义。
- 不做横滑切页 / `HorizontalPager`、不做 Tab 切换动画特效（仅 Material 默认 ripple 与抽屉滑入淡入）。
- 不重设计 `LandingScreen` 与 `SettingsScreen`（仅接入返回来源逻辑）。
- 不做深色主题、平板/横屏专用布局、触控灵敏度、自定义 EQ、固件升级或把其他控制项挪到第二页。
- 不引入 navigation-compose、material-icons-extended 或任何第三方依赖；不新增权限与官方资源。
- 不做抽屉拖拽下滑关闭（仅完成键、关闭按钮、点空白与系统返回），不自动保存未确认的选择（沿用设备回读确认模型）。

## Decisions

### 1. 就绪态状态模型：`homeTab` + `showSettings` + `sheetKey`，不用 Navigation 库

`ConsoleApp` 保留 `LandingScreen` / `SettingsScreen` 分流，就绪态本地状态改为：

```kotlin
enum class ConsoleTab { Control, Touch }

var homeTab by rememberSaveable { mutableStateOf(ConsoleTab.Control) }
var showSettings by rememberSaveable { mutableStateOf(false) }
var settingsReturnTab by rememberSaveable { mutableStateOf(ConsoleTab.Control) }
var sheetKey by rememberSaveable { mutableStateOf<String?>(null) }      // "LEFT:DOUBLE_TAP"
var ancContextKey by rememberSaveable { mutableStateOf<String?>(null) } // 页内上下文卡当前手势
```

- 删除 `ConsoleRoute.TouchEdit` 与 `touchSide`；就绪态只有「双 Tab 首页」和覆盖其上的「设置页」。
- 打开设置：`settingsReturnTab = homeTab; showSettings = true`（落地页齿轮进入时 `homeTab` 保持 `Control`）；设置返回：`showSettings = false`，若 `ready` 则 `homeTab = settingsReturnTab`。
- `LaunchedEffect(ready)`：`!ready` 时清空 `homeTab = Control`、`showSettings = false`、`sheetKey = null`、`ancContextKey = null`；重新就绪默认回到「控制」。
- `BackHandler` 合并为一处，优先级：**抽屉打开 → 关闭抽屉**；**设置页打开 → 关闭设置并回来源 Tab**；**位于触控 Tab → 回到控制 Tab**；其余不拦截（交还系统）。
- **备选**：继续用 `ConsoleRoute` 把「触控」当二级页并只在视觉上做成 Tab。否决：返回键行为、来源 Tab 与状态重置语义会混乱，且底部 Tab 与二级页语义不一致。

### 2. 可测试的壳层拆分：`ConsoleHome`（无状态）+ `ConsoleApp`（有状态）

为了不依赖 `MainActivity` / 真机也能测试 Tab 切换与抽屉层级，就绪态 UI 拆为：

```kotlin
@Composable
fun ConsoleHome(
    activeTab: ConsoleTab,
    controlState: ConsoleUiState,
    touchState: TouchSettingsUiState,
    contextKey: String?,
    sheetKey: String?,
    onTab: (ConsoleTab) -> Unit,
    onOpenSettings: () -> Unit,
    onAnc: (AncMode) -> Unit, onScene: (SceneMode) -> Unit,
    onEq: (EqPreset) -> Unit, onLdac: (LdacOption) -> Unit,
    onOpenSheet: (EarSide, TouchGesture) -> Unit,
    onDismissSheet: () -> Unit,
    onSelectContext: (String) -> Unit,
    onPick: (EarSide, TouchGesture, TouchAction) -> Unit,
    onToggleAncSub: (EarSide, TouchGesture, AncTouchOption) -> Unit,
    modifier: Modifier = Modifier,
)
```

`ConsoleHome` 内部结构：

```text
Box(fillMaxSize)
├── Column(fillMaxSize)
│   ├── Box(weight 1f)                       // 页面区
│   │   ├── Control  -> ConsoleScreen(...)
│   │   └── Touch    -> TouchSettingsScreen(...)
│   └── ConsoleTabBar(activeTab, onTab)      // 固定底部，始终可见
└── TouchActionSheetOverlay(...)             // sheetKey != null 时绘制，覆盖 TabBar
```

`ConsoleApp` 的根 `Box` 依次绘制：`LandingScreen` / `SettingsScreen` / `ConsoleHome`（含抽屉 overlay）→ 顶部 `LinearProgressIndicator` → 底部 `SnackbarHost`。这样 **Snackbar 与进度条天然位于抽屉之上**。`SnackbarHost` 的底部 padding 随状态调整：落地页 8dp；就绪且无抽屉时约 76dp（浮在 TabBar 上方）；就绪且抽屉打开时约 84dp（浮在抽屉「完成」按钮上方区域，不挡关闭与主要操作）。`ConsoleHome` 无状态，测试可用 `remember { mutableStateOf(...) }` 驱动 `sheetKey` / `activeTab` 模拟完整交互。

### 3. 底部 Tab 栏：手绘图标 + 墨黑选中胶囊

- 新增自绘图标 `ConsoleIcons.Sliders`（控制）与 `ConsoleIcons.Touch`（触控），风格与现有 24dp `viewBox` / 1.7–1.8 描边 / round cap 一致；底栏项：图标 17–18dp + 文本 12.5sp 粗体，高 48dp、圆角 14dp、两项等宽、间距 8dp；外层白底栏高 64–68dp，顶部 1dp `Outline` 分隔线，左右留 18–20dp。
- 选中项：`Text` 墨黑底 + 白字 + 5dp 橙点（`AccentIndicator`）+ 轻阴影；未选中：`Muted` / `TextSecondary`。语义：`Modifier.selectableGroup()` + 每项 `selectable(selected, role = Role.Tab)`；`testTag = "console_tab_control" / "console_tab_touch"`，栏本身 `console_tabbar`。
- 底部栏固定不随页面滚动；Tab 点击只改 `homeTab`，不调用 ViewModel、不重新查询。

### 4. 第一页：`ConsoleScreen` 瘦身为 5 个控制区

- `ConsoleScreen` 保留公开名称与 `console_root`、`battery_card`、`anc_*`、`scene_*`、`eq_*`、`ldac_*`、`settings_entry`、`console_status_pill`、`sync_label` 等既有 `testTag`；**移除** `TouchSummarySection`、`TouchColumn`、`onEditTouch` 参数与 `touch_summary` / `touch_edit_entry`。
- `ConsoleUiState` 移除 `touchValues`（控制页不再需要）；`ConsoleApp` 不再向控制页传 `onEditTouch`，`touchValues` 仅传给触控页 / 抽屉。
- 内容顺序不变：TopBar → BatteryCard → AncSection → SceneSection → EqSection → LdacSection；`SyncFooter` 固定在滚动区外、TabBar 上方。布局按 `docs/mockups/touch-redesign.html` 第一页落地：页面左右 20dp、区块间距约 26dp、降噪 tile 高 94dp、分段控件高 50dp、音效胶囊高 48dp、电量卡约 104dp；总高约 560–600dp，在 412×915（可用内容高约 717dp）内留有余量。保留 `verticalScroll` 作为小屏/大字体兜底。
- 顶栏抽为 `ConsoleTopBar(title, onOpenSettings)`：控制页标题「Lolli Pro 3i」（kicker `EDIFIER LITE`），触控页标题「触控设置」。两页的已连接胶囊与齿轮使用同一组件；`testTag("settings_entry")` 保留在齿轮按钮上（两页每次只渲染一个）。
- 场景→音效锁定与异常文案、未读取占位逻辑原样保留，测试只更新首页断言。

### 5. 第二页：`TouchSettingsScreen` 布局与字段

新建 `ui/TouchSettingsScreen.kt`（替代并删除 `ui/TouchEditScreen.kt`；旧私有 `AncSubChip` 提炼为共享组件）。对外保持无状态：

```kotlin
data class TouchSettingsUiState(
    val values: Map<String, TouchSetting> = emptyMap(),
    val busy: Boolean = false,
    val ready: Boolean = true,
    val syncedAtLabel: String? = null,
)

@Composable
fun TouchSettingsScreen(
    state: TouchSettingsUiState,
    contextKey: String?,                       // 已解析的有效上下文手势 key（无降噪手势为 null）
    onSelectContext: (String) -> Unit,
    onOpenSheet: (EarSide, TouchGesture) -> Unit,
    onToggleAncSub: (EarSide, TouchGesture, AncTouchOption) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
)
```

- 根 `Column`：`ConsoleTopBar("触控设置")` → 提示行「左右耳独立设置 · 点按动作即可更换」→ 可滚动主体（双栏卡片、降噪循环上下文卡、触控小贴士）→ 固定 `SyncFooter`。主体 `verticalScroll`，固定底栏与 `SyncFooter` 不滚动。
- **双栏卡片**：`Row(horizontalArrangement = spacedBy(12.dp))`，左右各 `EarConfigCard(weight 1f)`。卡片白底、1px `Outline`、圆角 20dp、内边距 13–15dp；头部为 34dp 圆角耳豆图标容器（`Field` 底）+「左耳 / RIGHT」或「右耳 / LEFT」标题（右耳图标水平镜像）；下面 3 个 `GestureActionField`（轻触 2 下 / 轻触 3 下 / 长按），每个占满列宽、高 56dp、圆角 14dp、浅底 `FieldBg`、1px 描边；无降噪子项时为普通描边（`降噪模式` 且已读到 mask 时可用暖橙描边/浅橙底强调），右侧 14dp `ChevronDown`。
- 字段内容：
  - 有回读值：`current.action.label` 12.5sp 粗体；若 `action == ANC_MODE && subMask != null`，在 chevron 左侧显示 `ancSelectedCount(subMask) + "/5"` 计数徽标（高 20dp、`AccentSoft` 底、`AccentText` 字、10sp 粗体）；`subMask == null` 时不显示徽标。
  - 无回读值（key 不在 `values`）：灰字「未设置」+ 虚线描边（`Canvas` 或 `drawBehind` 画 1px 虚线圆角边框），无计数、无预览默认动作。
  - 长标签兜底：字段值 `maxLines = 2`、行高 15sp、`TextOverflow.Ellipsis`，保证 360dp 宽度下「唤醒手机语音助手」两行可读而不是被截断；字段固定高 56dp 可容纳两行。
  - 可交互语义：`clickable(enabled = ready && !busy, role = Role.Button, onClick = { onOpenSheet(side, gesture) })`；`semantics(mergeDescendants = true)` 让读屏读出「轻触 2 下，降噪模式，已选 3/5」。`testTag = "touch_field_LEFT_DOUBLE_TAP"` 等（`EarSide.name + "_" + TouchGesture.name`）。
- **降噪循环上下文卡**（`AncLoopContextCard`）：
  - 仅当 6 个手势中存在 `action == ANC_MODE` 时渲染；`ancKeys` 按固定顺序生成：左耳轻触2下 → 左耳轻触3下 → 左耳长按 → 右耳轻触2下 → 右耳轻触3下 → 右耳长按。
  - 有效 `contextKey = ancContextKey?.takeIf { it in ancKeys } ?: ancKeys.first()`；在 `ConsoleApp` 中计算并传给 `TouchSettingsScreen`，保证点击 chip 的回调始终带正确的 `side, gesture`。
  - 卡片白底/描边/圆角 20dp；头部：32dp 浅橙图标容器（`Loop` 自绘图标）+「降噪循环」标题 + 副标题「左耳 · 轻触 2 下 · 长按时循环」（动作名取手势 label，不加空格风格按现有 `TouchGesture.label` 即「轻触 2 下」）+ 右侧「已选 3/5」计数胶囊（`subMask == null` 时显示「未读取」）。
  - 多个 `ancKeys` 时，在头部下方显示 `AncContextSwitcher`：一行可横向滚动的紧凑筛选 pill（高 32dp 视觉 + 48dp 触控热区，`selectable`、`testTag = "touch_anc_context_switch_<KEY>"`，文案「左耳 · 轻触 2 下」等）；切换只调用 `onSelectContext(key)`，不调用 ViewModel、不下发命令，不改变任何 mask。
  - 5 个 `AncSubChip`：5 列等宽 grid（间距 5dp），外层高 48dp 作为触控热区，内部视觉高 38dp、圆角 11dp；选中 = `AccentSoft` 底 + 1.5dp `Accent` 描边 + `AccentText` 粗体 + 橙点；未选 = 浅底 + `Outline`；`toggleable(role = Role.Checkbox)`，`enabled = ready && !busy`；`testTag = "touch_anc_context_<OPTION>"`。
  - 面板位置：双栏卡片下方 16dp；无降噪手势时整卡不渲染，页面下方自然留白，不显示空占位。
- **触控小贴士**：浅底卡片，标题「触控小贴士」+ 3 条说明（点按动作字段打开选择面板、降噪循环 1~5 项且最后一项拦截、修改以耳机回读为准失败保留原值），放于滚动区底部；`SyncFooter` 固定于其下。
- 整页高在 412×915 内约 705dp 内容 + 24dp 同步栏 + 68dp TabBar，无需滚动即可完整展示（以 mockup 实测为基线；实现后截图复核）；360dp 宽或大字体下由 `verticalScroll` 兜底。

### 6. 3×3 底部动作抽屉：自绘覆盖层而非 `ModalBottomSheet`

**Decision**：抽屉由 `ConsoleHome` 的覆盖层（`TouchActionSheetOverlay`）实现，不使用 Material3 `ModalBottomSheet`。

```kotlin
data class TouchActionSheetTarget(val side: EarSide, val gesture: TouchGesture)

@Composable
fun TouchActionSheet(
    target: TouchActionSheetTarget,
    current: TouchSetting?,       // values[TouchMap.key(side, gesture)]
    enabled: Boolean,             // ready && !busy
    onPick: (TouchAction) -> Unit,
    onToggleAncSub: (AncTouchOption) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
)
```

- **理由**：
  1. `ModalBottomSheet` 在 Material3 中渲染于独立 Dialog 窗口，根 `Box` 的 `SnackbarHost` 与顶部进度条会被压在遮罩下方——用户在抽屉内选择动作失败时看不到失败 Snackbar，违反状态反馈要求。
  2. 自绘覆盖层位于根 `Box` 内、`SnackbarHost` 与进度条之下，天然保证「抽屉打开 → 失败 Snackbar / 进度条仍在最上层」，且 `testTag`、语义树与现有 `createComposeRule` 测试完全一致，无需处理 Dialog 多根节点。
  3. 方案 A 不需要拖拽手势与输入法适配（无文本输入），`ModalBottomSheet` 的主要收益用不上；自绘层只需遮罩、抬升动画、返回键与点击空白收起。
- **结构与层级**：`TouchActionSheetOverlay` 在 `ConsoleHome` 根 `Box` 中后绘制，覆盖页面与 TabBar：
  - 遮罩：`fillMaxSize`，`Color(0x7817191C)`（约 47% 墨黑），点击关闭；`testTag("touch_sheet_scrim")`；可加淡入淡出 `AnimatedVisibility`。
  - 面板：`align(BottomCenter)` + `fillMaxWidth` + 顶部圆角 28dp + 白底 + 阴影；`AnimatedVisibility` 的 `slideInVertically { it }` + `fadeIn` 约 200–250ms，退出反向；为了退场动画保留最后一次 target（`remember` 保存 last target，关闭后再清空）。`testTag("touch_sheet")`。
  - 顺序：确认 `sheetKey != null → 解析为 target`；`current = state.touchValues[key]`；`enabled = ready && !busy`；关闭始终可用（不受 busy 限制）。
  - 系统返回：根 `BackHandler` 优先关闭抽屉（见 Decision 1）。抽屉内不需要额外 `BackHandler`。
- **抽屉内容**（内边距：上 9dp、左右 20dp、下 24dp；底部已由根 `navigationBarsPadding` 避开手势条）：
  - 4dp×38dp 灰色拖动指示条（视觉保留，不实现拖拽）。
  - 头部：左侧 kicker「左耳 · 轻触 2 下」（`AccentText` 10.5sp 粗体 + 6dp 橙点）、标题「选择动作」20sp 粗体、副标题「选中后立即下发，等待耳机回读确认」11sp `Muted`；右侧 32dp 圆形关闭按钮（`Close` 图标，`testTag = "touch_sheet_close"`，始终可点）。`testTag("touch_sheet_title")` 可放在标题上。
  - **3×3 九宫格**：`TouchAction.entries` 固定顺序，3 列等宽、间距 8dp、瓦片高 52dp、圆角 14dp；普通瓦片浅底 + 1px 描边 + 12sp 半粗；选中 = 墨黑底 + 白字 + 粗体 + 右上角 6dp 橙点；禁用（`!enabled`）= 整体透明度约 0.45，不触发点击；`testTag = "touch_sheet_action_<TouchAction.name>"`。长动作名「唤醒手机语音助手」在 412dp 宽度、3 列约 118dp 内可单行显示，允许 `maxLines = 2` 兜底。
  - **降噪循环区**：仅当 `current?.action == TouchAction.ANC_MODE` 时显示在九宫格下方（`testTag("touch_sheet_anc_panel")`）；复用 `AncLoopPanel` 的视觉（`Field` 灰底卡片、圆角 16dp）：标题「降噪循环」+ 副标题「长按耳机时，在所选档位间循环」+ 右侧「已选 3/5」/「未读取」胶囊 + 5 个 `AncSubChip`（`testTag = "touch_sheet_anc_<OPTION>"`）。它与页内上下文卡读取同一 `current` 与同一回调，因此只在设备回读后同步更新。
  - **完成按钮**：高 50dp、墨黑底白字、圆角 16dp，带 `Check` 图标；点击仅收起抽屉，不发送命令，`testTag("touch_sheet_done")`。
- **交互语义（严格设备回读）**：
  - 点击动作瓦片：若 `action == current?.action`（已选中）则**不下发**（避免重复写设备）；否则调用 `onPick(target.side, target.gesture, action)` → `viewModel.selectTouch(...)`。抽屉保持打开；`busy` 变 `true` 时九宫格禁用、根进度条显示；设备确认后 `state.touchValues` 更新 → `current` 改变 → 选中态/降噪区随之更新；失败或超时 → `touchValues` 不变、选中态保持旧值、Snackbar 显示原因、busy 结束恢复可点。
  - 选择「降噪模式」成功：`current.action` 变为 `ANC_MODE`（带回包 mask 或 `null`），抽屉下方出现降噪循环区（mask 为 null 时计数显示「未读取」、chips 全未选）；抽屉外页内上下文卡同步出现。
  - 选择「场景模式」：`current.action == SCENE_MODE`，不显示降噪循环区（`TouchAction.SCENE_MODE` 无子项）。
  - 未设置字段（`current == null`）：九宫格无任何选中项，9 个动作全部可点（只要 `enabled`）。
  - 点击 chip：调用 `onToggleAncSub(target.side, target.gesture, option)`；取消最后一项由 ViewModel 本地拦截并 Snackbar 提示「至少选择 1 项」，UI 不预先改变 mask。
  - 关闭方式：完成 / 关闭 / 点遮罩；不发送命令；`sheetKey = null`。
- **备选**：Material3 `ModalBottomSheet` + 抽屉内局部 Snackbar / 双路反馈。否决：需要维护页面 Snackbar 与抽屉内提示两套反馈协调，且与「统一底部 Snackbar」及现有 `statusEvent` 管线冲突。

### 7. 共享状态派生规则（无 ViewModel 改动）

- 触控页与抽屉共享 `touchValues: Map<String, TouchSetting>`、`busy`、`ready`、`statusEvent`、`syncedAt`，全部来自现有 `ConsoleApp` 收集的 `StateFlow`。
- `ConsoleApp` 在 `sheetKey != null` 时解析出 `TouchActionSheetTarget`（由 `TouchMap.combineIndex` / `TouchMap.key` 反查或 UI 层 6 项映射表，无需修改 `TouchMap` 公共 API）；打开抽屉时同时 `ancContextKey = clickedKey`，这样选择/编辑降噪手势后页内上下文卡自动聚焦到该手势。
- `ancKeys` 与有效 `contextKey` 在 Compose 内派生（`remember(values, ancContextKey)`），不写入 ViewModel；断连清空 `values` 后自然消失，`LaunchedEffect(ready)` 重置本地状态。
- `ConsoleUiState`：移除 `touchValues` 字段；`TouchSettingsUiState` 新增（`values / busy / ready / syncedAtLabel`）。`ConsoleApp` 的 `ConsoleUiState(...)` 构造不再传 `touchValues`，`TouchSettingsUiState` 由同一组 `collectAsState` 值组装。
- 触控页 `testTag` 规划（避免页内卡与抽屉同屏时重复）：
  - 字段：`touch_field_<SIDE>_<GESTURE>`（如 `touch_field_LEFT_DOUBLE_TAP`）
  - 上下文卡：`touch_anc_context`、`touch_anc_context_count`、`touch_anc_context_switch_<KEY>`、`touch_anc_context_<OPTION>`
  - 抽屉：`touch_sheet`、`touch_sheet_scrim`、`touch_sheet_close`、`touch_sheet_done`、`touch_sheet_action_<ACTION>`、`touch_sheet_anc_panel`、`touch_sheet_anc_count`、`touch_sheet_anc_<OPTION>`
  - Tab：`console_tabbar`、`console_tab_control`、`console_tab_touch`
  - 既有：`console_root`、`battery_card`、`anc_*`、`scene_*`、`eq_*`、`ldac_*`、`settings_entry`、`console_status_pill`、`sync_label`；`back_button` 仍用于设置页；`touch_summary` / `touch_edit_entry` / `touch_side_*` / `touch_option_*` / `touch_anc_sub_*` 全废弃。

### 8. 设计 token、组件与图标补充

- 在 `ConsoleTokens` 新增少量 token（优先复用既有值）：`FieldBg = #FAFAF7`、`AccentBorderSoft = #F0D3C5`、`SheetDim = #7817191C`；尺寸 `TabBarHeight = 68.dp`、`TabItemHeight = 48.dp`、`TouchFieldHeight = 56.dp`、`SheetRadius = 28.dp`、`SheetTileHeight = 52.dp`、`AncChipHeight = 38.dp`、`AncChipTouchTarget = 48.dp`。
- `ConsoleComponents.kt` 新增或提炼：`ConsoleTabBar`、`ConsoleTopBar`、`SyncFooter`、`ActionField`/`GestureActionField`、`AncLoopContextCard`、`AncSubChip`（外层 48dp 热区 + 内层视觉）、`TouchActionSheet`、`PrimaryActionButton`（复用 `PrimaryButton` 可配置高度/图标）；`ChoiceRow` 若无其他调用方可删除（`TouchEditScreen` 是唯一调用方）。
- `ConsoleIcons.kt` 新增自绘 `Sliders`、`Touch`、`ChevronDown`、`Close`、`Loop`、`Info`、`Earbud`（右耳用 `Modifier.scale(scaleX = -1f, scaleY = 1f)` 镜像）；路径基于 `docs/mockups/touch-redesign.html` 的 SVG 手写 24dp `ImageVector`，不引入官方资源与图标库。
- 所有中文文案沿用项目习惯直接写在 Composable 中（不新增 `strings.xml` 搬迁）。

### 9. 测试策略

- **重写 `ConsoleScreensTest_fixture` 中控制台部分**：`ConsoleUiState` 去掉 `touchValues`；就绪态断言 `battery_card`、`anc_*`、`scene_*`、`eq_*`、`ldac_*`、`sync_label` 等存在，断言 `touch_summary`、`touch_edit_entry` **不存在**；保留选择态/回调/未知占位/禁用/场景锁定测试。
- **新增 `ConsoleHome` / TabBar 测试**（纯 Compose，不依赖真机）：
  - 默认选中「控制」显示控制页；点 `console_tab_touch` → 显示 `touch_root` 与触控页字段、不触发控制回调；再点 `console_tab_control` 回控制页。
  - 在触控页点 `touch_field_LEFT_DOUBLE_TAP` → `onOpenSheet` 被调用（由测试 harness 更新 `sheetKey`）→ `touch_sheet` 出现且覆盖在 TabBar 之前；点关闭 / 完成 / 遮罩分别调用 `onDismissSheet` 且无动作回调；抽屉打开时切 Tab 不可达（遮罩覆盖）。
  - `ConsoleTabBar` 两项文案、选中态、禁用/回调。
- **重写触控页测试**（`TouchSettingsScreen` 无状态直测）：
  - 双栏 6 字段展示回读值（`touch_field_*` 文本包含动作名；ANC 字段含 `3/5`；`subMask == null` 不含 `/5`）。
  - 未设置字段显示「未设置」且无动作预选；只有单个字段未设置不影响其他字段；6 个都没有时不显示上下文卡。
  - 降噪循环上下文卡：0x13 显示已选 3/5 与 3 个选中 chips；点未选 chip 触发 `onToggleAncSub` 正确三元组；取消到 0 项由 ViewModel 拦截（可在无状态层只断言回调，拦截用例在 ViewModel 既有测试/集成测试）；双耳都 ANC 时 `ancKeys.size == 2` 出现切换器，点击切换只触发 `onSelectContext`、不触发 `onToggleAncSub`；切换后展示对应手势的 mask。
  - busy / ready=false：字段与 chips 禁用、点击不触发回调；`TouchSettingsScreen` 仍渲染 sync footer 与设置齿轮。
  - 长动作名「唤醒手机语音助手」在 412dp 与 360dp（可用 `DeviceConfigurationOverride` 或测试约束宽度）不截断/不溢出（断言节点存在且文字完整；布局目检截图）。
- **新增抽屉测试**（`TouchActionSheet` 无状态直测）：
  - 9 个 `touch_sheet_action_*` 全部存在；当前 ANC 字段选中「降噪模式」并显示 `touch_sheet_anc_panel` 与 3/5；当前为场景模式/非 ANC 不显示 ANC 区。
  - 点未选中动作触发 `onPick(action)`；点已选中动作**不**触发 `onPick`；点 chip 触发 `onToggleAncSub`。
  - `enabled=false` 时动作瓦片与 chips 不可用且不触发回调，但关闭按钮与「完成」可用。
  - 当前为「未设置」（`current=null`）无任何选中动作，全部 9 项可点；关闭/完成触发 `onDismiss`。
- **回归与验证**：
  - `gradlew.bat :app:testDebugUnitTest`（协议/会话/权限单测保持通过，不应有改动）。
  - `gradlew.bat :app:assembleDebug` 构建通过。
  - 有设备时 `gradlew.bat :app:connectedDebugAndroidTest`，并真机目检 412dp/360dp、抽屉打开时失败 Snackbar 可见、进度条在抽屉上方、返回键顺序、场景锁定回归。
  - 更新 `README.md` 界面/测试计数与验证文档、归档截图到 `docs/captures/c2-two-page-touch-ui/`（实现阶段执行）。

## Risks / Trade-offs

- [自绘抽屉没有 Material3 的下滑拖拽 / 嵌套滚动 / 自动无障碍 pane 语义] → 方案 A 只需要点按关闭；补齐遮罩点击、返回键、关闭/完成三路径；给 `touch_sheet` 设置 `semantics { paneTitle = "选择动作" }`；先不做拖拽，若后续需要可替换为 `ModalBottomSheet` 并把反馈迁入抽屉内。
- [根 `SnackbarHost` 与抽屉 / TabBar 遮挡] → 根 `Box` 绘制顺序固定为 `ConsoleHome` → 进度条 → `SnackbarHost`；根据 `sheetKey != null` / `ready` 动态调整 Snackbar 底部 padding；测试与截图验证失败 Snackbar 在抽屉之上。
- [360dp 窄列长动作名溢出或换行挤压] → 字段值允许 2 行 + 行高 15sp + `Ellipsis` 兜底；卡片内边距可收至 12dp；360dp 与 1.3 字体缩放回归；页面可纵向滚动。
- [`ancContextKey` 指向的手势不再为降噪或回读被清空] → 有效 key 每次由 `ancKeys` 重新派生并回退到第一个降噪手势；`ancKeys` 为空时整卡不渲染；测试覆盖「切走降噪后卡片收起」。
- [双耳 ANC 时页内卡与抽屉同时展示两组子项，`testTag` 冲突] → 上下文卡与抽屉使用不同前缀 tag；测试只对当前可见/指定范围的节点断言；共享同一 `values` 状态保证数据一致。
- [Tab 切换/重连时重复查询或状态残留] → 切 Tab 纯 UI 状态不调用 ViewModel；`LaunchedEffect(ready)` 统一清空 `homeTab / showSettings / sheetKey / ancContextKey`；重新就绪默认「控制」。
- [修改 `ConsoleUiState` 去掉 `touchValues` 影响既有测试或调用方] → 全仓库仅 `ConsoleApp` 与 `ConsoleScreensTest` 构造/使用 `ConsoleUiState`；同变更内更新测试，不保留冗余字段。
- [抽屉保持打开 + busy 状态：用户快速连点] → 所有可写控件用 `enabled = ready && !busy` 且 ViewModel 内部已有 `if (_busy.value) return` 双保险；关闭类操作（完成/关闭/遮罩/返回）始终可用。
- [c1 未归档导致本变更归档被拒] → 在 proposal/design/tasks 记录归档前置：先执行 `openspec archive c1-console-ui`，再归档本变更；实现与验证不受影响。
- [手写图标 / 抽屉圆角与 mockup 有细微差异] → 路径与尺寸直接以 `docs/mockups/touch-redesign.html` 为参照，实现后截 412×915 真机/模拟器图对照。

## Migration Plan

- 纯界面替换，无数据/协议/持久化迁移；仅 `ConsoleTab`、`sheetKey`、`ancContextKey` 等进程内 `rememberSaveable` UI 状态随 Activity 重建恢复，断连即清空。
- 建议实现顺序：tokens/图标 → 通用组件（`ConsoleTabBar`、`GestureActionField`、`AncSubChip` 等）→ `ConsoleHome` 壳层与 `ConsoleScreen` 瘦身 → 新 `TouchSettingsScreen` 与 `TouchActionSheet` → 删除 `TouchEditScreen` → 重写/新增 UI 测试 → 构建 + 单测 + 仪器测试 + 真机截图 → 文档更新。
- 回滚：`git revert` 本变更提交即可回到「单页控制台 + 触控编辑二级页」，不影响 ViewModel/协议/数据。
- OpenSpec 归档顺序：先归档 `c1-console-ui`（补齐 `device-console-ui` 主 spec 与 `touch-controls` 增补要求），再归档本变更 `c2-two-page-touch-ui`。

## Open Questions

（无。方案 A、抽屉实现方式、双耳 ANC 上下文卡切换、返回键与 Snackbar 层级均已在上文决策，可直接进入任务拆分与实现。）
