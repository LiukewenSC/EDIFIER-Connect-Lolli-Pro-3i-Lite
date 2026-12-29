# Tasks

## 1. 设计 token 与视觉参考

- [x] 1.1 更新 `app/src/main/java/com/kewen/pureheadphone/ui/theme/ConsoleTokens.kt`：`ConsoleDimens` 新增 `TabBarTopPadding = 6.dp`、`TabBarHorizontalPadding = 16.dp`、`TabItemSpacing = 8.dp`、`TabItemRadius = 30.dp`、`TabIconSize = 22.dp`、`TabIconLabelGap = 2.dp`、`TabElevation = 6.dp`，将 `TabItemHeight` 改为 `60.dp`、`TabBarHeight` 改为 `67.dp`（导航区之上的底栏总高）；`ConsoleTextStyles` 新增 `TabLabel`（12.5sp、Bold）。验证：运行 `gradlew.bat :app:compileDebugKotlin` 通过，全仓库无旧 token 语义残留（`TabItemHeight == 48dp` 不再存在）。
- [x] 1.2 把 `docs/mockups/tabbar-options/option-A.html` / `option-A.png` 更新为本次选定的「整格墨黑大胶囊」版（60dp 高、30dp 圆角、16dp 边距 + 8dp 间距、图标在上文字在下），同步更新 `board.html` / `board.png` 中方案 A 的截图与说明文字；验证：打开 `board.html` 目检三列正常显示、方案 A 与 `design.md` 的 token 一致。

## 2. 底栏组件重做

- [x] 2.1 重写 `ui/components/ConsoleComponents.kt` 的 `ConsoleTabBar` 与 `ConsoleTabItem`：白底 `Column`（顶部 `ConsoleHairline` + 高 66dp 的 `Row`，行内上边距 6dp、左右边距 16dp、项间距 8dp + 末尾 `Spacer(windowInsetsBottomHeight(WindowInsets.navigationBars))`）；两个 `weight(1f)` 的 Tab 高 60dp、`RoundedCornerShape(30.dp)`、内容为居中 `Column`（22dp 图标 + 2dp 间距 + 12.5sp 粗体标签）；选中态 `Modifier.shadow(6.dp, shape, clip = false)` + 墨黑底 + 橙色图标 + 白色标签，未选中态透明底 + `TextMuted` 图标与标签，移除 5dp 橙点；保留 `selectableGroup()`、`Role.Tab`、tags `console_tabbar` / `console_tab_control` / `console_tab_touch` 与「控制」「触控」文案。验证：`gradlew.bat :app:compileDebugKotlin` 通过，`ConsoleHomeTest` / `ConsoleScreensTest` 中双 Tab 选择与切换用例在设备上通过（无设备时至少 `compileDebugAndroidTestKotlin` 通过）。
- [x] 2.2 审阅并最小更新 `app/src/androidTest/java/com/kewen/pureheadphone/ConsoleHomeTest.kt`：保留既有默认选中、切换、不触发控制回调等断言，补充底栏 Tab 节点尺寸断言（高 ≥ 60dp、宽 ≥ 48dp，符合点击热区与整格胶囊）；若 Compose 测试 API 不便断言尺寸则只补 `assertIsSelectable` / 选中态语义并说明。验证：`gradlew.bat :app:compileDebugAndroidTestKotlin` 通过，连接设备时 `ConsoleHomeTest` 全部通过。

## 3. 系统导航栏 inset 归属调整

- [x] 3.1 修改 `ui/ConsoleApp.kt`：移除根 `Box` 的 `.navigationBarsPadding()`（保留 `.background(ConsoleTokens.Bg).statusBarsPadding()`）；用 `WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()` 取得底部 inset，并让 `snackbarBottomPadding(...)` 的返回值加上该 inset（就绪无抽屉基准 76dp → 75dp 以匹配新底栏 67dp + 8dp，其余保持 8dp / 84dp 基准）。验证：`gradlew.bat :app:compileDebugKotlin` 通过，代码审阅确认 Snackbar 在所有分支都叠加了导航栏 inset。
- [x] 3.2 修改 `ui/TouchActionSheet.kt` 的 `TouchActionSheet`：在 `.background(ConsoleTokens.Surface, shape)` 之后、内容 `padding(...)` 之前加入 `Modifier.navigationBarsPadding()`，使抽屉白底延伸至导航区底部、把手与「完成」按钮位于安全区之上。验证：`compileDebugKotlin` 通过，`TouchActionSheet` 相关 Compose 测试（九宫格、关闭、禁用）通过。
- [x] 3.3 修改 `ui/LandingScreen.kt` 与 `ui/SettingsScreen.kt`：在各自根 `Column` 的 `.background(ConsoleTokens.Bg)` 之后加入 `.navigationBarsPadding()`（落地页放在 `verticalScroll` 之前的容器上，设置页加在根容器上），保证根级 `navigationBarsPadding` 移除后底部按钮与内容不被手势导航条遮挡。验证：`compileDebugKotlin` 与 `compileDebugAndroidTestKotlin` 通过，代码审阅确认两页底部均有 inset。
- [x] 3.4 在可用设备 / 模拟器上检查 inset 行为：手势导航下控制页与触控页底栏白底铺到屏幕底部、手势条在白底上；打开动作抽屉时白底铺到底部且「完成」不被遮挡；落地页与设置页底部内容不被遮挡；Snackbar 在控制页、触控页、抽屉打开与落地页各状态均位于导航区之上。验证：截图归档并在验证文档记录；若无设备则在验证文档标注待真机确认并说明已由代码与 Compose 测试覆盖的部分。

## 4. 集成验证与文档

- [x] 4.1 更新 `README.md`：同步「两页控制台（方案 A）」中底部双 Tab 的视觉描述（图标在上文字在下、整格墨黑胶囊、白底延伸至导航区），保留旧 `touch-redesign.html` 资料链接并新增 `docs/mockups/tabbar-options/` 链接，更新相关测试计数（如新增用例）。验证：逐项核对文档内路径存在（`Test-Path`），描述与实现及 specs 一致。
- [x] 4.2 编写 `docs/verification-tabbar-nav-redesign.md`：记录执行命令（单测 / 构建 / 设备测试 / openspec validate）、结果、截图索引（底栏控制页、触控页、360dp + 1.3 字体、抽屉、落地页）、未覆盖项；并在 `README.md` 链接该文档。验证：文档内命令与路径可复现、链接有效。
- [x] 4.3 运行 `gradlew.bat :app:testDebugUnitTest`、`gradlew.bat :app:assembleDebug`，连接设备时运行 `gradlew.bat :app:connectedDebugAndroidTest`；运行 `openspec validate "tabbar-nav-redesign" --strict --json` 与 `openspec status --change "tabbar-nav-redesign" --json`，确认全部任务可勾选、校验通过（仅允许既有已说明的 c1 基线 INFO）。

## Workflow follow-up

- 实现与验证完成后运行 `openspec archive "tabbar-nav-redesign"`，确认主 spec `openspec/specs/device-console-ui/spec.md` 已合入「底部双 Tab 视觉与选中态」要求且 `openspec validate --specs --strict` 通过。
- 若真机手势导航验证因无设备顺延，归档前在验证文档保留「待真机确认」项并在交付说明中注明。
