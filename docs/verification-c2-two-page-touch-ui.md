# C2 验证记录：两页化与方案 A 触控设置

- 变更：`c2-two-page-touch-ui`（OpenSpec 规划与任务见 `openspec/changes/c2-two-page-touch-ui/`）
- 日期：2026-12-29
- 设计参考：`docs/mockups/touch-redesign.html`

## 1. 执行环境

| 环境 | 说明 |
|---|---|
| 最终自动化复跑设备 | Android 模拟器 AVD `kewen-c2`：Android 16（API 36），x86_64，1080×2400 @ 420dpi（约 411×914dp，对齐 412×915 基准视口） |
| 真机（阶段性） | OnePlus NE2210（Android 16）：完整 39 项仪器测试在最后一轮小改动前通过；ColorOS 安装 / 关联启动弹窗需人工确认，属系统安全提示 |
| 构建 | `gradlew.bat`（Gradle 8.14.3），Android SDK 36 |

## 2. 自动化结果

| 命令 | 结果 |
|---|---|
| `gradlew.bat :app:testDebugUnitTest` | **通过**：70 项 JVM 单测，0 失败（含新增 `ui/ConsoleBackPolicyTest` 4 项，验证返回键优先级：抽屉 > 设置页 > 触控 Tab > 系统） |
| `gradlew.bat :app:assembleDebug` | **通过**：生成 `app/build/outputs/apk/debug/app-debug.apk`（11,800,754 bytes） |
| `gradlew.bat :app:connectedDebugAndroidTest` | **通过**：**39 项**仪器测试，0 失败（`AppShellUiTest` 2 项、`ConsoleHomeTest` 4 项、`ConsoleScreensTest` 33 项） |
| `openspec validate "c2-two-page-touch-ui" --strict --json` | **通过**：`valid: true`；仅保留 2 条预期 INFO 提示（`c1-console-ui` 尚未归档导致 `device-console-ui` 与 `touch-controls` 的 delta 归档前置提示，见 §5） |

### 测试覆盖摘要

- **控制页（`ConsoleScreen`）**：5 个控制区 + 同步时间存在；无触控摘要 / 编辑入口 / 触控文案；ANC / 场景 / 音效 / LDAC 选中态与回调；未知占位；busy 禁用；游戏 / 空间音效锁定 EQ 与官方提示；音乐场景可调。
- **触控页（`TouchSettingsScreen`）**：6 字段回读值；ANC `3/5` 徽标；`subMask == null` 无徽标且上下文卡显示「未读取」；未设置字段仅影响自身；无 ANC 手势时上下文卡不渲染；上下文 chips 回传正确三元组；单耳仅剩 1 项时仍上抛（由 ViewModel 拦截「至少选择 1 项」）；0x1F 全选；双耳 ANC 上下文切换只触发 `onSelectContext` 且展示对应 mask；busy / 未就绪时字段、chips、上下文切换器禁用并阻断回调；360dp 宽度下长动作标签文本完整；触控小贴士 3 条文案。
- **动作抽屉（`TouchActionSheet` / `TouchActionSheetOverlay`）**：9 个动作节点；当前 ANC 高亮并展示子项区（已选 3/5）；场景模式无子项区；`current == null` 无预选且 9 项可点；未选动作触发 `onPick`、已选动作不重复触发；chips 触发 `onToggleAncSub`；`enabled = false` 时动作 / chips 禁用但关闭 / 完成仍可用；关闭 / 完成 / 遮罩三种关闭回调不产生写入。
- **壳层（`ConsoleHome` / `ConsoleTabBar`）**：默认「控制」Tab；切到「触控」不触发控制回调；点字段打开抽屉（覆盖在 TabBar 之上）；关闭 / 完成 / 遮罩收起；busy 时抽屉选项与字段禁用、关闭仍可用；底部 Tab 文案、选中态与回调。
- **落地页**：`AppShellUiTest` 保留落地页内容与禁区文案检查，并确认落地页不出现「控制 / 触控」双 Tab 或旧 6 个调试 tab 文案。
- **协议 / 会话 / 权限**：JVM 单测全部保持通过；`AppViewModel`、`protocol/`、`session/`、`transport/` 未修改。

## 3. 截图与目检

截图位于 `docs/captures/c2-two-page-touch-ui/`。`01`–`07` 由临时 Compose 截图测试在 `kewen-c2` 模拟器（1080×2400 @420dpi）渲染**实际的** `ConsoleHome` / `TouchSettingsScreen` / `TouchActionSheet` / `ConsoleTabBar` 与 C1/C2 token（示例状态数据与设计稿一致）；生成后临时测试已删除，不在 39 项测试计数内。`08` 为真实 Debug APK 冷启动 `MainActivity` 的设备截图。

| 截图 | 核对要点 | 结果 |
|---|---|---|
| `01-control.png` | 控制页 5 区（电量 / 降噪 / 场景 / 音效 / LDAC）+「已同步 17:00」+ 双 Tab 在 412×915 基准内完整显示，无截断、无触控摘要；底部 Tab 选中「控制」 | 通过 |
| `02-touch.png` | 触控页左右耳双栏 6 字段；左耳轻触 2 下 = 降噪模式 + `3/5` 徽标；「唤醒手机语音助手」单行完整；降噪循环卡（0x13：已选 3/5，深/舒/关选中）；触控小贴士；Tab 选中「触控」 | 通过 |
| `03-touch-sheet-anc.png` | 3×3 抽屉打开；kicker「左耳 · 轻触 2 下」+ 标题「选择动作」；降噪模式墨黑高亮 + 橙点；降噪循环子项区 3/5；「完成」按钮完整可见；抽屉覆盖 TabBar，背景压暗 | 通过 |
| `04-touch-sheet-scene.png` | 选中场景模式时抽屉变短、不出现降噪循环子项区；「完成」与关闭按钮可见 | 通过 |
| `05-touch-dual-anc-right.png` | 左耳轻触 2 下（3/5）与右耳长按（2/5）均为降噪模式；上下文卡出现耳侧 / 手势切换器并选中「右耳 · 长按」，展示右耳 mask（深度降噪、降噪关）；左耳徽标保持 3/5 | 通过 |
| `06-touch-sheet-busy-snackbar.png` | busy 时九宫格与子项按钮禁用（降噪模式仍为选中态）；顶部进度条绘制在抽屉之上；失败 Snackbar「触控设置超时，已保留原值」位于 SnackbarHost 最上层、不遮「完成」与关闭按钮 | 通过 |
| `07-touch-360dp-font130.png` | 360dp 宽 + 1.3 倍字体：左耳「降噪模式」与右耳「唤醒手机语音助手」均换两行完整显示；LEFT/RIGHT 不再被裁切；降噪 chips 自适应 3+2 两行，「深度降噪 / 舒适降噪 / 降噪关」不截断；内容超过一屏，由纵向滚动兜底（底部小贴士可继续滚动查看） | 通过 |
| `08-landing-real-app.png` | 真实 Debug APK 在模拟器冷启动 `MainActivity`：落地页「未连接」、连接按钮、连接前确认与离线提示正常显示，无崩溃；落地页无「控制 / 触控」Tab | 通过 |

> 说明：`06` 为避免不定进度动画在静帧中恰好落在空隙，截图 harness 用确定进度 0.55 绘制同样的 `AccentIndicator` 顶条；`ConsoleApp` 实际使用 `LinearProgressIndicator` 的默认不定进度动画，绘制顺序一致（`ConsoleHome` → 进度条 → `SnackbarHost`）。

### 与设计稿的偏差 / 主动补充

- 触控页在 412×915 内完整显示（6 字段 + 上下文卡 + 小贴士 + 同步时间 + 双 Tab），与 `docs/mockups/touch-redesign.html` 方案 A 对齐；实际渲染的字段圆角、间距、灰阶与稿一致。
- **大字体 / 窄宽 fallback**：当 `fontScale > 1.15` 或可用宽度 `< 300dp` 时，降噪 chips 从「一行 5 列」改为「3+2 两行」，避免 4 字档位名在 1.3 倍字体下被省略号截断（默认字体 / 412dp 仍为 5 列）。此为 5.4 目检发现后的无障碍补强，不改变绑定、顺序或事件。
- 「耳侧 / 手势切换器」在 busy 或未就绪时同样禁用（与字段、chips 一致），补充了对应测试断言。

## 4. 真机 / 模拟器冒烟记录

- **真实 Debug APK 冷启动**：在 `kewen-c2` 模拟器安装 `app-debug.apk`，授予 `BLUETOOTH_CONNECT`，`am start -W -n com.kewen.pureheadphone/.MainActivity` 冷启动成功（Status ok）；可见连接落地页（截图 `08`），无崩溃、无旧 6 tab 文案。
- **就绪态 UI 冒烟**：通过设备上的 Compose 渲染与 39 项仪器测试，覆盖控制页 / 触控页 / 抽屉 / 上下文卡 / 双 Tab / 返回策略 / busy / Snackbar / 1.3 字体与 360dp 窄宽（`01`–`07` + 测试用例）。
- **返回键顺序**：由 `ui/ConsoleBackPolicyTest`（4 项 JVM 单测）与 `ConsoleHomeTest` 的抽屉关闭路径覆盖；`ConsoleApp` 的 `BackHandler` 按 `resolveConsoleBack` 同一策略执行。
- **设置页返回来源 Tab**：由 `ConsoleApp.closeSettings()` 记录 / 恢复 `settingsReturnTab`；未连接真机耳机进入就绪态，故未在真实设备上手动点验「触控 → 设置 → 返回触控」路径，逻辑由代码审阅与 `ConsoleBackAction` 单测覆盖。

## 5. 未覆盖项与说明

- **真实 Lolli Pro 3i 硬件端到端未在本轮执行**：物理 OnePlus NE2210 上耳机状态为 `NotConnected`，模拟器无实体蓝牙耳机。因此「连接 → D8 → 240 回读 → 在抽屉 / 上下文卡实际写入 241 → 耳机回显」的真机链路未重新走查；本次未改动 `AppViewModel` 与协议 / 会话层，真实写入语义沿用既有实现与 JVM 单测。交付前若需要，请在已配对并连接 Lolli Pro 3i 的真机上补一次冒烟（控制页、触控页、抽屉改动作、降噪循环、失败 / 超时 Snackbar）。
- **阶段性真机结果**：在 OnePlus NE2210（Android 16）上，`connectedDebugAndroidTest` 39 项已通过一轮（ColorOS 安装 / 关联启动安全确认弹窗人工点选「继续安装 / 30 天内允许」后执行）；随后做的大字体 chips 3+2 fallback、切换器 busy 禁用与测试断言更新，最终完整 39 项回归在 `kewen-c2`（Android 16）模拟器上通过（1080×2400 @420dpi）。
- **临时环境**：`kewen-c2` AVD 仅用于本次 412×915 基准截图与最终回归，不随仓库提交；`ScreenshotCaptureTest` 为临时截图工具，生成后已从 `app/src/androidTest/` 删除。
- **设计资料**：`docs/mockups/touch-redesign.html`（方案 A 交互稿）保留在仓库中，未作为运行时资源引用。

## 6. OpenSpec 归档前置

`c1-console-ui` 已完成但尚未归档；`device-console-ui` 主 spec 尚未生成，`touch-controls` 的增补要求也仍在 c1 delta 中。本变更为叠在 c1 之上的 delta，归档顺序必须为：

1. `openspec archive c1-console-ui`（生成 `openspec/specs/device-console-ui/spec.md`，合入 `touch-controls` 增补要求）
2. `openspec archive c2-two-page-touch-ui`（合入本变更 delta）
3. `openspec validate --specs --strict`
