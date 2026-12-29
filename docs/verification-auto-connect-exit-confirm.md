# 验证记录：进入自动连接与顶层退出确认

- 变更：`auto-connect-exit-confirm`（规划与任务见 `openspec/changes/auto-connect-exit-confirm/`）
- 日期：2026-12-29
- 真机：OnePlus NE2210（Android 16，ColorOS），系统蓝牙已开启并配对 `EDIFIER Lolli Pro 3i`，`com.kewen.pureheadphone` 已授予 `BLUETOOTH_CONNECT`（USER_SET；§2.2 另通过卸载重装重置为未授权复验首次授权流程）；设备同时安装官方 `com.edifier.edifierconnect` 用于 SPP 占用 / 释放对照。

## 1. 自动化结果

| 命令 | 结果 |
|---|---|
| `gradlew.bat :app:testDebugUnitTest` | **通过**：74 项 JVM 单测，0 失败（11 个测试类；较基线 +4：`ConsoleBackPolicyTest` 4→6、`HeadphoneSessionTest` 新增 2） |
| `gradlew.bat :app:assembleDebug` | **通过**：生成 `app/build/outputs/apk/debug/app-debug.apk` |
| `gradlew.bat :app:connectedDebugAndroidTest` | **通过**：**42 项**仪器测试，0 失败（`AppShellUiTest` 2、`ConsoleHomeTest` 4、`ConsoleScreensTest` 36；较基线 39 项 +3） |
| `openspec validate auto-connect-exit-confirm --strict --json` | **通过**：`valid: true`，无警告 |

> 说明：实现中途首次仅运行 2 条新增对话框测试时，`exitConfirmDialog_connected_...` 出现过 1 次 `No compose hierarchies found` 偶发失败（单独重跑通过）；随后在两个对话框用例加入 `composeRule.waitForIdle()`，之后 38 项定向回归与最终 42 项全量回归均未复现。

### 新增 / 更新的测试覆盖

- **`ConsoleBackPolicyTest`（JVM，6 项）**：抽屉 > 设置页 > 触控 Tab 的优先级不变；「控制」Tab 根返回 `ConfirmExit`；落地页根走同一解析路径返回 `ConfirmExit`；内层动作永不提前触发退出确认。
- **`HeadphoneSessionTest`（JVM，新增 2 项）**：
  - `connectCancellationRethrowsAndClosesTransport`：连接挂起时取消协程 → `transport.close()` 被调用、状态回到 `Disconnected` 而非 `Failed`（取消不被吞成连接失败）。
  - `closeNowClosesTransportSynchronouslyAndIsRepeatable`：就绪会话同步关闭后 `Disconnected`、transport 被关闭；重复调用不抛异常且状态保持。
- **`ConsoleScreensTest`（新增 4 项、改写 1 项）**：
  - `ExitConfirmDialog` 就绪态文案（「退出后将断开与 Lolli Pro 3i 的连接」）与取消 / 退出回调；未就绪态文案（「确定退出应用？」）。
  - 落地页 `busy + Disconnected` 展示「正在连接 / 正在连接 Lolli Pro 3i… / 连接中…」且主按钮禁用（替代旧「连接耳机」断言）；权限态优先于该进度态。
- **`AppShellUiTest`（改写 2 项）**：真实 `MainActivity` 冷启动先等待入口落定——若仍在落地页则校验 `landing_root` / `landing_primary` / `landing_status` 文案属于 {未连接, 需要附近设备权限, 正在连接, 正在校验设备, 连接失败, 连接已断开} 并保留连接前确认引导；若自动连接成功进入 `console_root` 则校验状态胶囊与「控制 / 触控」双 Tab；两种情况均断言禁区入口文案为 0、旧 6 调试 tab 不再出现。
- 协议帧 / 命令语义、权限清单、依赖清单均未改动。

## 2. 真机冒烟记录（adb + uiautomator 文本 / `dumpsys bluetooth_manager` RFCOMM 日志）

### 2.1 冷启动自动连接直达控制台

- 09:48 安装 Debug APK 后直接 `am start` 冷启动（未点任何按钮）：
  - RFCOMM 事件：`09:48:15.816 STATE_CONNECTING` → `09:48:16.231 STATE_CONNECTED`（同一 SPP UUID）。
  - UI 文本：顶栏「EDIFIER LITE / Lolli Pro 3i / 已连接」、电量「左耳 99% / 右耳 96% / 充电盒 离线」、降噪「当前 舒适降噪」、场景「当前 音乐」、音效「当前 经典」、LDAC「当前 关闭LDAC」，约 6 秒后刷新完成显示「已同步 09:48」；底部「控制 / 触控」双 Tab。
- 冷启动复测：09:49:55、09:51:01 两次 force-stop 后重新打开同样自动连接成功（无需点击）。

### 2.2 失败回落落地页并可重试

- **蓝牙关闭**：`adb shell cmd bluetooth_manager disable` 后冷启动 → 落地页显示「未连接」「请先开启系统蓝牙」「连接耳机」及连接前确认引导，不出现控制台；`cmd bluetooth_manager enable` 后冷启动重新自动连接成功（RFCOMM `09:49:55.676 → 09:49:55.787`）。
- **SPP 被占用 / 连接失败**：官方 EDIFIER Connect 已占用 SPP 时冷启动本应用 → 落地页显示「连接失败」、原因「SPP 连接失败: read failed, socket might closed or timeout, read ret: -1」、「重试」按钮与官方 App 互斥引导（「官方 EDIFIER Connect 已退出或强制停止…」）。随后 `force-stop` 官方 App 并点击「重试」→ 自动连接成功进入控制台（「已同步 09:51」）。
- **首次无权限 → 授权后自动连接**：`pm uninstall` 卸载成功后重新安装 `app-debug.apk`（ColorOS 弹出「继续安装 / 取消安装」安全引导，点「继续安装」后 `Success`），`dumpsys package` 显示 `BLUETOOTH_CONNECT: granted=false`；冷启动 → 落地页直接显示「需要附近设备权限」、权限用途说明与「授予附近设备权限」主按钮，不自动弹出系统权限框（不出现控制台）。点击「授予附近设备权限」→ 系统弹窗「允许“EDIFIER Lite”访问附近的设备?」→ 点「允许」→ 无需再次点击连接，自动发起连接（RFCOMM `09:59:43.049 STATE_CONNECTING → 09:59:43.738 STATE_CONNECTED`），控制台显示「已连接 / 已同步 09:59」，权限状态变为 `granted=true`。

### 2.3 顶层返回确认框：取消与确认退出

- 控制台按系统返回键（`input keyevent 4`）→ uiautomator 节点：
  - 「退出 EDIFIER Lite？」/「退出后将断开与 Lolli Pro 3i 的连接」/「取消」/「退出」。
- 点「取消」→ 对话框关闭，仍在控制台（「已连接」「已同步 09:48 / 控制 / 触控」保持）。
- 再次返回 → 点「退出」：
  - `topResumedActivity` 变为 `com.android.launcher/.Launcher`；
  - `dumpsys activity recents` 的可见 Recent 列表不再包含 `com.kewen.pureheadphone`（当次 task 3093 已不在最近任务）；
  - RFCOMM 日志出现 `09:48:56.400 STATE_DISCONNECTED`（后续 09:51:10.149 复测同样立即 `STATE_DISCONNECTED`），说明退出时显式关闭了 SPP socket；
  - 进程可能短暂处于 cached（`pidof` 仍返回 pid），但无 Activity、无任务、无 socket、无重连任务。
- **退出后官方 App 可立即连接**：确认退出后启动官方 EDIFIER Connect → RFCOMM `09:51:21.146 STATE_CONNECTING` → `09:51:21.783 STATE_CONNECTED`，随后 4 秒以上保持连接，无本应用后台争抢重连（本应用已取消任务且进程不再发起连接）。

### 2.4 Home 后台保持与回前台不重连

- 控制台就绪后按 Home（`keyevent 3`）→ 进程 pid 不变（31656）；`am start` 返回「Activity not started, its current task has been brought to the front」，pid 仍为 31656，控制台仍显示「已连接」。
- RFCOMM 日志无新的 `STATE_CONNECTING`（仍停留在 `09:49:55.787 STATE_CONNECTED`），确认回前台不会重复触发入口自动连接，会话保持。
- **后台断连自动重连**：后台期间 `cmd bluetooth_manager disable` 再 `enable` → RFCOMM `09:50:24.743 STATE_CONNECTING` → `09:50:25.140 STATE_CONNECTED`；回到前台控制台显示「已连接」，既有自动重连在后台正常工作。

## 3. 未手动覆盖项与说明

- **连接进行中确认退出**：真机与 Lolli Pro 3i 建立 RFCOMM 仅约 0.1~0.4 秒，adb + uiautomator 脚本无法稳定在 `Connecting / Handshaking` 窗口内完成「返回 → 点退出」；取消路径由 JVM 单测 `connectCancellationRethrowsAndClosesTransport` 与代码路径保证（`BluetoothSppTransport.connect` 登记 socket 后在 `catch` 中关闭并取消阻塞任务；`HeadphoneSession.connect` 先重抛 `CancellationException`；`AppViewModel.shutdown()` 取消 `connectJob` 并 `closeNow()`）。
- **锁屏**：未单独做灭屏 / 解锁操作（避免干扰设备锁屏状态）；实现未注册任何 `onStop/onPause` 生命周期钩子，锁屏与 Home / 切 App 走同一「不主动断开」路径。
- 真机冒烟使用 uiautomator 文本导出与 `dumpsys` 证据，未另存截图。ColorOS 拒绝 `adb shell pm revoke`（`SecurityException`），首次无权限路径改用卸载重装重置权限后验证。

## 4. 结论

- 自动化：JVM 74/74、仪器 42/42、`assembleDebug` 与 `openspec validate --strict` 全部通过。
- 真机冒烟：冷启动自动连接成功 / 首次无权限回落权限页且授权后自动连接 / 蓝牙关闭与 SPP 占用回落并可重试 / 顶层返回确认取消与确认退出 / 退出释放 RFCOMM 且任务移出最近任务 / 退出后官方 App 可接管 SPP / Home 后台保持且回前台不重连 / 后台断连自动重连 均通过；连接中退出时机与锁屏由单测与代码路径覆盖并已注明。
- README 已同步更新连接管理、返回与退出行为、项目结构与测试计数。
