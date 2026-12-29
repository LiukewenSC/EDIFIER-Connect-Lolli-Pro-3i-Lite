# Design

## Context

- 现状实现：`ui/components/ConsoleComponents.kt` 的 `ConsoleTabBar` / `ConsoleTabItem` 为 68dp 白条（1dp hairline + 67dp Row）、左右 18dp 边距、8dp 间距、48dp 高的等宽 Tab、14dp 圆角、17dp 图标、13sp Bold 标签；选中项为半屏宽墨黑实心块 + 5dp 橙点，未选中项透明，无阴影。`ui/theme/ConsoleTokens.kt` 中对应 `TabBarHeight = 68.dp`、`TabItemHeight = 48.dp`。
- 就绪态壳层 `ConsoleHome`（`ui/ConsoleApp.kt`）的结构是 `Box { Column { Box(weight 1f) { 当前页 }; ConsoleTabBar }; TouchActionSheetOverlay }`，底部抽屉与 Snackbar 绘制在页面与底栏之上。
- 系统栏处理：`ConsoleApp` 根 `Box` 统一加 `.statusBarsPadding().navigationBarsPadding()`，因此「控制 / 触控」底栏、落地页、设置页、抽屉与根级 Snackbar 都停在系统导航区上方；`MainActivity` 已调用 `enableEdgeToEdge` 且导航栏透明，导航区实际显示根 `Box` 的页面底色 `#F2F2EE`。
- 根级 Snackbar 的底部间距由 `snackbarBottomPadding(ready, showSettings, sheetOpen)` 给出（8dp / 76dp / 84dp），均以去掉导航栏 inset 后的根容器底边为基准。
- 设计依据：用户三选一确定方案 A，并要求选中背景放大为接近方案 C 的整格胶囊；视觉稿见 `docs/mockups/tabbar-options/option-A.png`（选中版）与 `board.png`。需求约束见本变更 delta spec「底部双 Tab 视觉与选中态」。

## Goals / Non-Goals

**Goals:**

- 让底栏在视觉上明确是「底部 Tab 导航」：等宽双 Tab、图标在上文字在下、选中态为覆盖整个 Tab 单元的墨黑大胶囊，尺度与页面 20dp 网格、22–23dp 图标体系一致。
- 白色底栏在 edge-to-edge 真机上延伸至屏幕底部，手势条画在白底之上；页面内容、抽屉、Snackbar 与落地页 / 设置页均不被系统导航区遮挡。
- 保持所有既有语义、测试 tag、返回键策略与行为不变，不新增依赖或资源。

**Non-Goals:**

- 不改协议、会话状态机、`AppViewModel`、控制页 / 触控页内容与信息层次。
- 不使用 Material3 默认 `NavigationBar` / `NavigationBarItem`（其高度、指示器与配色不由现有 token 控制），不引入 `material-icons-extended`。
- 不做横屏 / 平板专用底栏、深色主题或可滑动分页。

## Decisions

### 1. 底栏结构与视觉 token（方案 A + 整格大胶囊）

- `ConsoleTabBar` 结构改为：`Column(白底) { ConsoleHairline(); Row(height = 66dp, top padding = 6dp, horizontal padding = 16dp, spacedBy = 8dp) { 两个 ConsoleTabItem(weight 1f) }; Spacer(windowInsetsBottomHeight(navigationBars)) }`。即导航区之上固定占用 `1 + 66 = 67dp`（412dp 宽下每项约 186×60dp），比旧 68dp 少 1dp，不影响控制页 412×915 一屏完整显示。
- `ConsoleTabItem`：高 `60dp`、形状 `RoundedCornerShape(30.dp)`（全圆角胶囊，覆盖整个 Tab 单元）；内容为 `Column(居中, spacedBy 2dp) { Icon(22dp); Text(标签, 12.5sp, Bold) }`。
  - 选中：`Modifier.shadow(elevation = 6.dp, shape, clip = false)` + 墨黑底 `ConsoleTokens.Text`，图标 `ConsoleTokens.AccentIndicator`（橙），标签 `ConsoleTokens.OnInk`（白）。
  - 未选中：透明底、无阴影，图标与标签均 `ConsoleTokens.TextMuted`（`#6B7078`，白底对比度约 5:1）。
  - 选中项不再显示 5dp 橙点（旧版的小胶囊 + 橙点的信息由整格墨黑胶囊与橙色图标承担）。
- 备选方案：
  - 小胶囊仅包住图标（原方案 A 视觉稿）：更轻，但用户明确要求放大到接近 C 的体量，故不采用。
  - 整格但更圆 / 更方（如 16dp 圆角）：圆角 30dp 的全胶囊与 60dp 高度形成椭圆形轮廓，符合「背景椭圆」的预期，也区别于页面上 15–16dp 圆角的卡片与控件。
- token：`ConsoleDimens` 用 `TabBarTopPadding = 6.dp`、`TabItemHeight = 60.dp`、`TabBarHorizontalPadding = 16.dp`、`TabItemSpacing = 8.dp`、`TabItemRadius = 30.dp`、`TabIconSize = 22.dp`、`TabIconLabelGap = 2.dp`、`TabElevation = 6.dp`；`TabBarHeight = 67.dp` 仅作「底栏在安全区之上的总高」语义（Snackbar 间距基准），`TabItemHeight` 更新为 60dp。`ConsoleTextStyles` 新增 `TabLabel`（12.5sp / Bold），颜色在组件内按选中态覆写。

### 2. 系统导航栏 inset 的归属

- 方案：把 `navigationBarsPadding()` 从 `ConsoleApp` 根 `Box` 移除（保留 `statusBarsPadding()`），由各消费方按需处理：
  - `ConsoleTabBar`：在白色 `Column` 末尾加 `Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))`，白色背景自然铺到屏幕底部，手势条叠在白底上。
  - `TouchActionSheet`：在既有 `.background(Surface, shape)` 之后、内容 padding 之前加 `Modifier.navigationBarsPadding()`，面板白底继续延伸至底部，把手、九宫格与「完成」按钮整体抬到安全区之上。
  - `LandingScreen`、`SettingsScreen`：在根容器 `.background(Bg)` 之后加 `.navigationBarsPadding()`，页面底色仍铺满导航区，滚动内容不被遮挡。
  - `ConsoleApp` 根级 `SnackbarHost`：`snackbarBottomPadding` 返回值加上 `WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()`；就绪无抽屉基准由 76dp 调为 75dp（底栏安全区之上 67dp + 8dp 间距），抽屉打开保持 84dp + inset，落地页 / 设置页保持 8dp + inset。
- 备选：保留根 `navigationBarsPadding()`，另在根 `Box` 底部 inset 区域绘制一条白色占位。该做法需要在 `ConsoleApp` 里按 `ready && !showSettings` 拼白色块，且白条与底栏被人为拆成两个节点；抽屉展开时底部仍需要额外处理，不如按页面归属 inset 清晰。

### 3. 语义与测试

- 不改 `ConsoleTab.kt` 枚举、`ConsoleHome` 参数、`Role.Tab`、`selectableGroup`、`testTag("console_tabbar")` / `console_tab_control` / `console_tab_touch`、文案「控制」「触控」与任何回调。现有 `ConsoleHomeTest` / `ConsoleScreensTest` 的选择、切换与回调断言应原样通过。
- 布局验证以真机 / 模拟器截图和现有 360dp + 1.3 倍字体测试环境为准；如环境可用，补充一张底栏截图归档到验证文档。

## Risks / Trade-offs

- [移除根 `navigationBarsPadding()` 后落地页 / 设置页 / 抽屉 / Snackbar 贴到导航区被遮挡] → 逐处补 inset，并在验证时用真机或模拟器（手势导航）检查落地页底部按钮、「完成」按钮与 Snackbar 的可见性与可点性；同时跑 `connectedDebugAndroidTest`（如可用）。
- [60dp 胶囊 + 6dp 阴影在底栏内被裁切或与手势条过近] → 底栏 Column 不设 clip；Row 顶部留 6dp、项间 8dp、导航区独立占位；412dp 宽下胶囊约 186×60dp，`2 × 186 + 8 + 2 × 16 = 412` 正好铺满，无横向溢出。
- [大字体 / 窄屏下标签溢出胶囊] → 360dp + 1.3 倍字体时胶囊宽约 160dp，图标 22dp + 间距 2dp + 两字标签（约 33dp 宽、20dp 高）仍在 60dp 高度内；保留 `maxLines = 1`，标签使用 `sp` 随系统字体缩放。
- [整格墨黑胶囊在白色底栏上视觉重量偏大] → 通过 60dp 高度、全圆角、6dp 轻阴影与橙色图标保持与上方降噪选中 tile 的一致语言；若真机目检仍偏重，只需调 `TabElevation` / 高度 token，不影响结构。
- [阅读顺序变化：`statusBarsPadding` 在根、`navigationBarsPadding` 下沉] → 根 `Box` 仍保留 `.background(Bg).statusBarsPadding()`，状态栏区域仍为页面底色；仅调整底部行为。

## Migration Plan

- 纯 UI 与 inset 行为调整，无数据或协议迁移；实现后按 tasks 完成构建、单测、可用的设备测试与截图验证，再按流程归档本变更。回滚只需还原上述 UI 文件与 token。
