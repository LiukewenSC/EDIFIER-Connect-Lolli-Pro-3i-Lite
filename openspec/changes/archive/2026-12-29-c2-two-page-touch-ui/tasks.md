# Tasks

## 1. 设计 token 与自绘图标

- [x] 1.1 在 `app/src/main/java/com/kewen/pureheadphone/ui/theme/ConsoleTokens.kt` 增加触控页与抽屉所需 token（`FieldBg`、`AccentBorderSoft`、`SheetDim`、`TabBarHeight`、`TabItemHeight`、`TouchFieldHeight`、`SheetRadius`、`SheetTileHeight`、`AncChipHeight`、`AncChipTouchTarget` 等，优先复用既有颜色/文本样式）；验证：运行 `gradlew.bat :app:compileDebugKotlin` 通过，且无重复或未使用常量。
- [x] 1.2 在 `app/src/main/java/com/kewen/pureheadphone/ui/icons/ConsoleIcons.kt` 按 `docs/mockups/touch-redesign.html` 的 SVG 路径手写新增 `Sliders`、`Touch`、`ChevronDown`、`Close`、`Loop`、`Info`、`Earbud` 自绘 `ImageVector`（24dp viewBox，风格与现有 1.7–1.8 描边一致）；验证：`compileDebugKotlin` 通过，所有新图标可被 Compose 解析，并在 4.x/5.x 的 412×915 截图中与设计稿目检一致。

## 2. 共享组件与第一页「控制」瘦身

- [x] 2.1 在 `ui/ConsoleUiState.kt` 新增 `ConsoleTab`、`TouchSettingsUiState`、`TouchActionSheetTarget` 以及触控手势顺序 / 有效 `ancKeys` / key 解析等纯 UI 小工具，并从 `ConsoleUiState` 移除 `touchValues`；验证：`compileDebugKotlin` 通过，全仓库 grep 确认 `ConsoleUiState` 构造点仅剩 `ConsoleApp` 与待更新测试。
- [x] 2.2 在 `ui/components/ConsoleComponents.kt` 新增 `ConsoleTabBar`（「控制 / 触控」两项、项高 48dp、墨黑选中 + 橙点、`selectableGroup` + `Role.Tab`、tags `console_tabbar` / `console_tab_control` / `console_tab_touch`）、`ConsoleTopBar`（kicker + 标题 + 已连接胶囊 + 齿轮，保留 `settings_entry`、`console_status_pill`）与 `SyncFooter`（`sync_label`，不可点击）；验证：`compileDebugKotlin` 通过，并在 4.3 的组件/壳层测试中覆盖选中态、回调与禁用态。
- [x] 2.3 重构 `ui/ConsoleScreen.kt`：移除 `TouchSummarySection`、`TouchColumn` 与 `onEditTouch` 参数，保留顶栏、电量卡（三列）、降噪 5 档、场景模式 3 段、音效 4 预设、LDAC 3 段与固定 `SyncFooter`，并按设计调整间距/高度（降噪 tile 94dp、分段控件约 50dp、音效胶囊 48dp、区块间距约 26dp）确保 412×915 一屏完整；验证：`compileDebugKotlin` 通过，2.4 测试通过，5.4 截图确认 412×915 无截断。
- [x] 2.4 更新 `app/src/androidTest/java/com/kewen/pureheadphone/ConsoleScreensTest.kt` 中控制台相关测试：`ConsoleUiState` 改按新字段构造，移除 `touch_summary` / `touch_edit_entry` 断言，新增断言「控制页不存在触控摘要与编辑入口」，保留 ANC / 场景 / 音效 / LDAC / 未知占位 / busy / 场景锁定与回调用例；验证：`gradlew.bat :app:compileDebugAndroidTestKotlin` 通过，连接设备时 `ConsoleScreensTest` 控制台用例全部通过。

## 3. 触控页、降噪循环卡与 3×3 底部抽屉

- [x] 3.1 新建 `ui/TouchSettingsScreen.kt`，定义无状态 `TouchSettingsScreen(state: TouchSettingsUiState, contextKey, onSelectContext, onOpenSheet, onToggleAncSub, onOpenSettings, modifier)`：顶栏标题「触控设置」、提示行、可滚动主体、固定 `SyncFooter`；验证：`compileDebugKotlin` 通过，3.6 测试覆盖根节点 `touch_root`、设置齿轮与同步栏。
- [x] 3.2 在触控页实现左右耳双栏卡片（`EarConfigCard` + 3 个 `GestureActionField`，共 6 个字段）：左耳在左、右耳在右；显示回读动作；「降噪模式」且 `subMask != null` 显示 `n/5` 徽标，`subMask == null` 不显示徽标；未设置显示灰字「未设置」+ 虚线描边且不预选动作；字段值允许 2 行避免 360dp 截断「唤醒手机语音助手」；字段高 56dp，`clickable(enabled = ready && !busy, role = Role.Button)`，`testTag = "touch_field_<SIDE>_<GESTURE>"`；验证：`compileDebugKotlin` 通过，3.6 测试覆盖回读值、徽标、未设置与禁用。
- [x] 3.3 实现共享 `AncSubChip`（外层 48dp 触控热区 + 内层 38dp 视觉，选中橙底橙描边 + 橙点，`toggleable(role = Role.Checkbox)`）与 `AncLoopContextCard`：仅存在 `ANC_MODE` 手势时渲染；头部 `Loop` 图标 +「降噪循环」+ 耳侧/手势副标题 + 已选 `n/5`（`subMask == null` 显示「未读取」）；5 个档位 5 列等宽；多个降噪手势时显示可横滑的 `AncContextSwitcher`（仅调用 `onSelectContext`，不下发命令）；tags `touch_anc_context`、`touch_anc_context_count`、`touch_anc_context_switch_<KEY>`、`touch_anc_context_<OPTION>`；验证：`compileDebugKotlin` 通过，3.6 测试覆盖单/双耳 ANC、0x13/0x1F、未读取、busy 禁用。
- [x] 3.4 实现 `TouchActionSheet` 与 `TouchActionSheetOverlay`：自绘覆盖层（遮罩 + 底部面板滑入/淡入 + 退场保留 last target），包含拖动条、kicker「左耳/右耳 · 手势」、标题「选择动作」、关闭按钮、3×3 九宫格（9 个 `TouchAction.entries`、52dp 高、选中墨黑 + 橙点、当前动作不重复触发 `onPick`、`!enabled` 禁用）、ANC 子项区（仅 `current?.action == ANC_MODE` 时显示、复用 `AncSubChip`、独立 tags `touch_sheet_anc_*`）、「完成」按钮；关闭（完成 / 关闭 / 遮罩）始终可用且不发送命令；`paneTitle = "选择动作"` 语义；tags `touch_sheet`、`touch_sheet_scrim`、`touch_sheet_close`、`touch_sheet_done`、`touch_sheet_action_<ACTION>`、`touch_sheet_anc_panel`、`touch_sheet_anc_count`、`touch_sheet_anc_<OPTION>`；验证：`compileDebugKotlin` 通过，3.7 测试覆盖九动作、ANC 区显隐、禁用与三种关闭回调。
- [x] 3.5 在触控页底部加入「触控小贴士」卡片（3 条说明）并确认无降噪手势时上下文卡不渲染、页面自然留白；验证：`compileDebugKotlin` 通过，3.6 测试断言 3 个文案存在、无 ANC 手势时 `touch_anc_context` 不存在。
- [x] 3.6 在 `ConsoleScreensTest.kt` 新增 / 重写 `TouchSettingsScreen` 无状态 Compose 测试：双栏 6 字段与回读值、ANC `3/5` 徽标、`subMask == null` 无徽标、未设置字段虚线占位、上下文卡 0x13 已选 3/5、chips 回调正确三元组、取消最后一项回调仍上抛（由后续 ViewModel 拦截）、双耳 ANC 切换只触发 `onSelectContext` 且展示对应 mask、无 ANC 时无上下文卡、`busy` / `ready == false` 禁用且不触发回调、`sync_label` 与设置入口存在；验证：`compileDebugAndroidTestKotlin` 通过，连接设备时 `connectedDebugAndroidTest` 对应用例通过。
- [x] 3.7 在 `ConsoleScreensTest.kt` 新增 `TouchActionSheet` 无状态 Compose 测试：9 个动作节点均存在、当前 ANC 动作高亮并显示 `touch_sheet_anc_panel`（已选 3/5）、当前为场景模式不显示 ANC 区、`current == null` 无预选动作且 9 项可点、点未选动作触发 `onPick`、点已选动作不触发 `onPick`、点 ANC chip 触发 `onToggleAncSub`、`enabled = false` 时动作与 chips 不可用但关闭 / 完成可用、关闭按钮 / 完成 / 遮罩分别触发 `onDismiss`；验证：`compileDebugAndroidTestKotlin` 通过，连接设备时对应用例通过。

## 4. 壳层整合：双 Tab、设置返回、抽屉层级与旧页清理

- [x] 4.1 重构 `ui/ConsoleApp.kt`：实现无状态 `ConsoleHome`（`activeTab` + 页面区 + `ConsoleTabBar` + `TouchActionSheetOverlay`）与 `ConsoleApp` 本地状态（`homeTab`、`showSettings`、`settingsReturnTab`、`sheetKey`、`ancContextKey` 均 `rememberSaveable`）；就绪态默认 `Control`；打开设置记录来源 Tab、设置返回恢复来源 Tab；`LaunchedEffect(ready)` 在 `!ready` 时清空 Tab / 设置 / 抽屉 / 上下文状态，重新就绪默认「控制」；`ConsoleUiState` 不再传 `touchValues`，`TouchSettingsUiState` 由现有 StateFlow 组装；打开抽屉时 `ancContextKey = clickedKey`，有效上下文 key 由 `values` 与 `ancContextKey` 派生；验证：`compileDebugKotlin` 通过，4.3 / 3.6 / 3.7 测试通过。
- [x] 4.2 整合返回键与层级：合并 `BackHandler` 优先级为「抽屉打开 → 关闭抽屉；设置页打开 → 返回来源 Tab；位于触控 Tab → 回到控制 Tab；否则交还系统」；确认抽屉覆盖 TabBar，根 `SnackbarHost` 位于抽屉与进度条之上并按状态调整底部 padding（落地页 8dp、就绪无抽屉约 76dp、抽屉打开约 84dp），`LinearProgressIndicator` 在抽屉打开时仍可见；验证：`compileDebugKotlin` 通过，4.3 覆盖抽屉关闭回调，5.4 真机 / 截图确认失败 Snackbar 与进度条在抽屉上方且不遮完成按钮。
- [x] 4.3 新增 `ConsoleHome` 与 `ConsoleTabBar` 壳层 Compose 测试：默认显示控制页并选中「控制」；点「触控」显示 `touch_root` 且不触发控制回调；点触控字段后由测试 harness 更新 `sheetKey` → `touch_sheet` 出现并覆盖 TabBar；关闭 / 完成 / 遮罩触发 `onDismissSheet` 且无动作回调；`busy` 时字段 / 抽屉选项禁用；返回顺序（抽屉 > 设置 > 触控 Tab > 系统）以状态机测试或 Compose 测试覆盖；验证：`compileDebugAndroidTestKotlin` 通过，连接设备时对应用例通过。
- [x] 4.4 删除旧 `ui/TouchEditScreen.kt`、`ChoiceRow`（若无其他调用）与旧 `touch_side_*` / `touch_option_*` / `touch_anc_sub_*` / `back_button` 触控测试引用，清理未使用 import；验证：grep 全仓库（除 `openspec/` 历史与 `docs/` 记录外）无 `TouchEditScreen`、`touch_summary`、`touch_edit_entry`、`touch_side_`、`touch_option_` 残留，`compileDebugKotlin` 与 `compileDebugAndroidTestKotlin` 均通过。
- [x] 4.5 更新 `README.md`：功能列表改为「控制 / 触控」双 Tab 与方案 A 触控页（左右耳双栏、3×3 底部抽屉、降噪循环上下文卡、未设置 / busy 规则），更新项目结构（新增 `TouchSettingsScreen.kt`、移除 `TouchEditScreen.kt`）、测试计数与设计资料链接 `docs/mockups/touch-redesign.html`；验证：逐项核对 README 中文件路径（`Test-Path`）与命令存在，描述与当前实现和 specs 一致。
- [x] 4.6 审阅并最小更新 `AppShellUiTest.kt`：保留落地页与禁区文案断言（落地页不出现双 Tab），确认旧「6 个底部 tab」检查仍成立（落地页不出现「控制 / 触控」），不引入依赖真机连接的假就绪态；验证：`compileDebugAndroidTestKotlin` 通过，真机 / 模拟器运行 `AppShellUiTest` 通过。

## 5. 集成验证与交付

- [x] 5.1 运行 `gradlew.bat :app:testDebugUnitTest`，确认全部 JVM 单测通过且协议 / 会话 / 权限测试无改动失败。
- [x] 5.2 运行 `gradlew.bat :app:assembleDebug`，确认 Debug APK 构建成功。
- [x] 5.3 连接 Android 设备或模拟器运行 `gradlew.bat :app:connectedDebugAndroidTest`，确认 `AppShellUiTest` 与重写后的 `ConsoleScreensTest` 全部通过；若当前无设备，在验证文档中明确标注未执行并列为交付前必做。
- [x] 5.4 在真机 / 模拟器上完成冒烟验证并截图归档到 `docs/captures/c2-two-page-touch-ui/`：412×915 控制页 5 区完整可见无截断；触控页双栏 6 字段、降噪循环上下文卡、双耳 ANC 切换；抽屉 3×3、ANC 子项区、当前动作不重复下发；抽屉打开时失败 Snackbar 可见、进度条在抽屉上方、Snackbar 不遮完成 / 关闭；返回键顺序（抽屉 → 设置 → 触控 → 系统）；360dp 宽与 1.3 倍字体下「唤醒手机语音助手」不截断、页面可滚动；场景模式→音效锁定回归；截图与 `docs/mockups/touch-redesign.html` 目检一致。
- [x] 5.5 编写 `docs/verification-c2-two-page-touch-ui.md`（执行命令、结果、截图索引、未覆盖项与无设备说明），并在 `README.md` 链接该验证文档；验证：文档内命令 / 路径可复现、链接有效。
- [x] 5.6 运行 `openspec validate "c2-two-page-touch-ui" --strict --json` 与 `openspec status --change "c2-two-page-touch-ui" --json`，确认 artifacts 全为 done / tasks 全部勾选、校验通过（仅允许计划内已说明的 c1 基线 INFO 提示）。

## Workflow follow-up

- 归档前先归档已完成的 `c1-console-ui`：`openspec archive c1-console-ui`，确认 `openspec/specs/device-console-ui/spec.md` 已生成且 `touch-controls` 已合入 c1 增补要求。
- 再归档本变更 `c2-two-page-touch-ui`：`openspec archive c2-two-page-touch-ui`，确认 delta 全部合入主 specs 且 `openspec validate --specs --strict` 通过。
- 归档后检查 `docs/mockups/touch-redesign.html` 保留为设计资料，并确认 `README.md` 的设计资料与验证记录索引完整。
