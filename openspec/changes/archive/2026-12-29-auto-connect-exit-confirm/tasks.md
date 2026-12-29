# Tasks

## 1. 返回策略与退出确认框

- [x] 1.1 将 `ConsoleBackAction` 顶层动作由「交给系统」改为「确认退出」（如 `ConfirmExit`），更新 `resolveConsoleBack` 并保持「抽屉 -> 设置页 -> 触控 Tab -> 顶层」优先级；更新 `ConsoleBackPolicyTest` 覆盖顶层返回确认退出与其余优先级不变，运行 `gradlew.bat :app:testDebugUnitTest --tests "com.kewen.pureheadphone.ui.ConsoleBackPolicyTest"` 通过
- [x] 1.2 新增无状态 `ExitConfirmDialog`（material3 `AlertDialog` + `ConsoleTokens` 配色）：标题「退出 EDIFIER Lite？」，就绪态正文「退出后将断开与 Lolli Pro 3i 的连接」、未就绪正文「确定退出应用？」，按钮「取消」/「退出」，带 `exit_dialog` / `exit_cancel` / `exit_confirm` testTag；在 `ConsoleScreensTest` 补充对话框显示、取消/确认回调、文案用例，运行对应仪器测试通过
- [x] 1.3 在 `ConsoleApp` 接入 `showExitDialog` 状态与对话框：顶层返回置显示；对话框打开时再按返回等价于取消；确认/取消分别回调，取消不改变当前页面与 Tab；运行 `gradlew.bat :app:compileDebugKotlin` 与相关 Compose 测试通过

## 2. 退出清理（完全退出）

- [x] 2.1 修复 `BluetoothSppTransport.connect()` 取消/失败路径不关闭 pending socket 的问题（创建 socket 后立即登记引用，`close()` 同时关闭 pending socket，取消或异常时关闭并清空），并在 `HeadphoneSession.connect()` 中先重抛 `CancellationException`；在 `HeadphoneSessionTest` 用 fake `SppTransport` 新增取消时 `close()` 被调用与取消不被吞为 `Failed` 的用例，运行 `gradlew.bat :app:testDebugUnitTest --tests "com.kewen.pureheadphone.session.HeadphoneSessionTest"` 通过
- [x] 2.2 为 `HeadphoneSession` 提供不依赖调用方作用域的关闭路径（同步关闭 socket、停读循环、结束 waiters），在 `AppViewModel` 增加幂等 `shutdown()` 并在 `onCleared()` 兜底调用：置 `userDisconnected`、取消 `autoReconnectJob` 与新增保存的 `connectJob`、关闭当前会话、取消 `viewModelScope`；验证：`gradlew.bat :app:compileDebugKotlin` 通过并核对 `shutdown()` 与 `onCleared()` 重复调用安全
- [x] 2.3 在 `ConsoleApp` 的确认退出回调中执行 `viewModel.shutdown()` 并以 `finishAndRemoveTask()` 结束界面（解包 `Activity` 或由 `MainActivity` 提供回调），同时关闭对话框；验证：`gradlew.bat :app:compileDebugKotlin` 通过，仪器/真机确认后应用从最近任务移除

## 3. 进入时自动连接与落地页衔接

- [x] 3.1 在 `AppViewModel` 创建时自动调用一次 `connect()`（`_busy` 守卫保留，仅入口触发，不新增前台生命周期回调）；在 `connect()` 预检中区分「蓝牙未开启」与「没有已配对目标」两类文案，不扫描/配对；验证：`gradlew.bat :app:compileDebugKotlin` 通过，真机/模拟器冷启动无配对设备时落在落地页「未连接」与对应说明且不循环重试
- [x] 3.2 在 `LandingScreen` 将 `busy && Disconnected` 纳入「正在连接」进度视图（禁用主按钮 + loading，权限态优先），避免首帧闪现「连接耳机」；在 `ConsoleScreensTest` 新增/更新该状态用例，运行 `gradlew.bat :app:connectedDebugAndroidTest --tests "com.kewen.pureheadphone.ConsoleScreensTest"` 通过（如设备可用）
- [x] 3.3 更新 `AppShellUiTest`：真实 `MainActivity` 冷启动自动尝试连接回落后仍渲染落地页（`landing_root` / `landing_primary` / `landing_status`），`landing_status` 接受「需要附近设备权限」或「未连接」，禁区入口断言保持；运行 `gradlew.bat :app:connectedDebugAndroidTest --tests "com.kewen.pureheadphone.AppShellUiTest"` 通过（如设备可用）

## 4. 文档

- [x] 4.1 更新 `README.md`：连接管理补「进入时自动尝试一次，失败回落落地页」、返回/退出确认与完全退出、后台保持运行说明，同步测试计数与功能描述；验证：逐条对照本变更 delta specs 与实现，文档无遗漏或过时描述

## 5. 集成验证

- [x] 5.1 运行完整验证：`gradlew.bat :app:testDebugUnitTest`、`gradlew.bat :app:assembleDebug`、`gradlew.bat :app:connectedDebugAndroidTest`；验证：全部通过（记录用例数与结果）
- [x] 5.2 真机（Lolli Pro 3i）端到端冒烟并写入 `docs/verification-auto-connect-exit-confirm.md`：冷启动自动连接直达控制台；无权限/蓝牙关/耳机未开时回落落地页并可重试；顶层返回确认框取消与退出；退出后最近任务移除且官方 App 可立即连接 SPP；连接中确认退出快速结束不残留连接；Home/切换 App/锁屏保持连接与断连自动重连；验证：验证记录包含每项的实际结果与结论

## Workflow follow-up

- 实现与验证完成后归档本变更（`openspec archive`），将 delta 合入 `openspec/specs/device-console-ui/spec.md` 与 `openspec/specs/device-connection/spec.md`。
- 归档后核对主 specs 中相关 Requirement 与 Scenario 已按本变更更新，再提交代码变更。
