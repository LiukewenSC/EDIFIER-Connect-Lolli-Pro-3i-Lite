# 底部双 Tab 导航视觉重做验证记录

- 变更：`tabbar-nav-redesign`（OpenSpec 规划与任务见 `openspec/changes/tabbar-nav-redesign/`）
- 日期：2026-12-29
- 设计参考：`docs/mockups/tabbar-options/option-A.png`（选定方案 A + 整格大胶囊）、`docs/mockups/tabbar-options/board.png` / `board.html`

## 1. 执行环境

| 环境 | 说明 |
|---|---|
| 真机 | OnePlus NE2210（Android 16 / API 36），物理 1080×2412 @ 480dpi（360×804dp），手势导航（`navigation_mode=2`），ColorOS |
| 构建 | `gradlew.bat`（Gradle 8.14.3），Android SDK 36 |
| 截图 harness | 临时 Compose 截图测试 `TabBarScreenshotCaptureTest`（生成后已删除，不在 42 项测试计数内）：`createAndroidComposeRule<ComponentActivity>()` + `enableEdgeToEdge`；`01`–`03`、`05`–`07` 以 `LocalDensity Density(2.625f)` 在 1080px 宽真机上复现约 411×919dp 的 412×915 基准（1080×2412 像素）；`04` 用原生 `Density(3.0f, fontScale = 1.3f)` 复现 360dp + 1.3 倍字体；截图用 `UiAutomation.takeScreenshot()` 抓取真实全屏（含状态栏与手势条） |

## 2. 自动化结果

| 命令 | 结果 |
|---|---|
| `gradlew.bat :app:testDebugUnitTest` | **通过**：74 项 JVM 单测，0 失败（协议 / 会话 / 权限 / 返回策略等均未改动） |
| `gradlew.bat :app:assembleDebug` | **通过**：生成 `app/build/outputs/apk/debug/app-debug.apk`（11,884,931 bytes） |
| `gradlew.bat :app:compileDebugKotlin` / `:app:compileDebugAndroidTestKotlin` | **通过**（仅既有 `createComposeRule` 弃用警告） |
| `gradlew.bat :app:connectedDebugAndroidTest` | **通过**：**42 项**仪器测试，0 失败（NE2210 Android 16 真机，约 45.5s；`AppShellUiTest` 2 项 + `ConsoleHomeTest` 4 项 + `ConsoleScreensTest` 36 项） |
| `openspec validate "tabbar-nav-redesign" --strict --json` | **通过**：`valid: true`，无 issues |

### 测试覆盖摘要

- `ConsoleHomeTest`（4 项）：默认选中「控制」、切到「触控」不触发控制回调、`tabBar` 独立渲染与回调；`console_tab_control` / `console_tab_touch` 节点补充尺寸断言（高 ≥ 60dp、宽 ≥ 48dp）；抽屉打开 / 关闭 / 遮罩 / busy 用例继续通过。
- `ConsoleScreensTest`（36 项）：控制页、触控页双栏、降噪循环上下文卡、3×3 动作抽屉（含关闭 / 禁用 / busy）全部通过（未改页面内容；抽屉 `navigationBarsPadding` 变更后用例通过）。
- `AppShellUiTest`（2 项）：落地页各状态、自动连接流程与退出确认、禁区文案等通过。
- 新增视觉与 inset 行为由截图 harness（§3）与代码审阅（§4）验证；截图 harness 未计入 42 项。

## 3. 截图与目检

截图位于 `docs/captures/tabbar-nav-redesign/`。

| 截图 | 核对要点 | 结果 |
|---|---|---|
| `01-control.png` | 412×915 基准下控制页 5 区 +「已同步 17:00」+ 双 Tab 完整显示；底栏满宽白底 + 1dp 顶线；选中「控制」为覆盖整个 Tab 单元的墨黑全圆角胶囊（60dp 高 / 30dp 圆角 / 轻阴影），内含橙色图标与白色「控制」标签；未选中「触控」无背景填充、灰阶图标与标签；白色底栏铺到屏幕底部，手势导航条绘制在白底之上 | 通过 |
| `02-touch.png` | 触控页左右耳双栏 / 降噪循环卡 / 触控小贴士完整；选中胶囊移到右侧「触控」（橙色图标 + 白色标签），左侧「控制」恢复灰阶无背景；白底铺到屏幕底部 | 通过 |
| `03-touch-sheet.png` | 动作抽屉打开时白底延伸至导航区底部，「完成」按钮与关闭按钮完整位于安全区之上，手势条在白底上；遮罩覆盖页面与底栏 | 通过 |
| `04-control-360-font130.png` | 原生 360dp 宽 + 1.3 倍字体：底部「控制」「触控」标签单行完整显示在各自单元 / 胶囊内，不换行、不省略、不重叠；胶囊高 60dp、宽约 160dp，点击热区充足 | 通过 |
| `05-landing.png` | 落地页在 edge-to-edge 下底部「EDIFIER Lite · 离线可用」等文案不被手势导航区遮挡，页面底色铺到导航区底部；落地页不展示双 Tab | 通过 |
| `06-settings.png` | 设置页在 edge-to-edge 下底部内容不被手势导航区遮挡，页面底色铺到导航区底部 | 通过 |
| `07-snackbar.png` | 控制页叠加 Snackbar（按 `ConsoleApp` 实际公式 `75dp + navigationBars inset` 定位）：位于底栏上方 8dp 处，不遮胶囊与标签、不进入系统导航区 | 通过 |

> 说明：`04` 中降噪 tile 与 LDAC 的既有文案截断（如「深度降…」）属于 360dp + 1.3 倍字体下 C1 既有行为，本次未改动控制页内容；本次只核对底部 Tab 标签完整显示。`07` 的 Snackbar 为临时截图 harness 按 `ConsoleApp` 同一底部间距公式绘制的同色提示块，不是 `SnackbarHostState` 真实弹出流程（真实弹出流程由既有 Snackbar 测试与 `ConsoleApp` 代码审阅覆盖）。

### 与设计稿的对照

- 底栏 token 与 `design.md` 一致：`TabItemHeight = 60.dp`、`TabItemRadius = 30.dp`、`TabBarHorizontalPadding = 16.dp`、`TabItemSpacing = 8.dp`、图标 22dp、图标 / 标签间距 2dp、标签 12.5sp Bold、阴影 6dp、底栏安全区之上 67dp（1dp 分隔线 + 66dp 行）；412dp 宽下每项约 186×60dp，与 `option-A.png` 一致。
- 实现与设计稿的细微差别：Compose `Modifier.shadow(6.dp)` 为四周对称柔和阴影（设计稿 CSS 为向下偏移阴影），在实机截图中表现为胶囊下方轻阴影，不改变布局尺寸；选中项不再绘制旧版 5dp 橙点，由橙色图标承担点缀。

## 4. inset 行为核对（代码 + 截图）

- `ConsoleApp` 根 `Box` 仅保留 `.background(Bg).statusBarsPadding()`；`ConsoleTabBar` 在白色 `Column` 末尾加 `Spacer(windowInsetsBottomHeight(WindowInsets.navigationBars))` → `01` / `02` 白底延伸至底部、手势条在白底上。
- `TouchActionSheet` 在 `.background(Surface, shape)` 之后加 `.navigationBarsPadding()` → `03` 抽屉白底延伸至底部、「完成」按钮位于安全区之上。
- `LandingScreen` / `SettingsScreen` 在 `.background(Bg)` 之后加 `.navigationBarsPadding()` → `05` / `06` 底部内容不被遮挡。
- 根级 Snackbar：`snackbarBottomPadding(ready, showSettings, sheetOpen, navigationBarInset)` 所有分支均叠加 `WindowInsets.navigationBars` 底部 inset，就绪无抽屉基准由 76dp 改为 75dp（底栏 67dp + 8dp）；`07` 按该公式核对位置。
- 根 `Box` 的 `statusBarsPadding()` 未改，状态栏区域仍为页面底色；抽屉遮罩仍绘制在状态栏下方（`03` 可见状态栏未被压暗，与 C2 行为一致）。

## 5. 未覆盖项与说明

- **真机连接耳机后的就绪态点按**：本次自动化与截图均为状态驱动的 Compose 渲染 + 42 项真机仪器测试；未连接实体 Lolli Pro 3i 走完整 SPP 连接 → 就绪 → 真机手动点按底栏链路（本次未改协议 / `AppViewModel` / 切换逻辑，风险低；建议带耳机时顺手确认底栏切换与抽屉）。
- **截图环境**：截图 harness 为临时文件，生成后已从 `app/src/androidTest/` 删除；412×915 基准图通过 `LocalDensity Density(2.625f)` 在真机上复现（约 411×919dp），未另建独立 412×915 模拟器。
- **ColorOS 弹窗**：手动 `adb install` 与首次 `am instrument` 时 ColorOS 弹出「继续安装 / 30 天内允许」安全确认，需人工点选（与 `docs/verification-c2-two-page-touch-ui.md` 记录同类）；`gradlew connectedDebugAndroidTest` 阶段未受阻。
- **未改动**：协议、会话、`AppViewModel`、依赖、权限、控制页 / 触控页内容与信息层次。

## 6. OpenSpec 状态

- 已归档：`openspec/changes/archive/2026-12-29-tabbar-nav-redesign/`（含 proposal / specs / design / tasks，11/11 任务完成）。
- 主 spec `openspec/specs/device-console-ui/spec.md` 已合入「底部双 Tab 视觉与选中态」要求（14 项要求）；`openspec validate --specs --strict` 10/10 通过。
