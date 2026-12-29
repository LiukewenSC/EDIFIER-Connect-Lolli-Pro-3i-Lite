# Design

## Context

见 `proposal.md`（为什么做）与 delta specs（行为契约）。与实现直接相关的现状与约束：

- 入口链路：`MainActivity`（`by viewModels()` 创建单一 `AppViewModel`）→ `PureHeadphoneApp` → `ui.ConsoleApp`。`ConsoleApp` 以 `viewModel.ready` 分流：未就绪渲染 `LandingScreen`，就绪渲染 `ConsoleHome`（控制 / 触控双 Tab）。`MainActivity` 是默认 `standard` 启动模式的单 Activity，无 Service / 前台服务。
- 连接入口：`AppViewModel.connect()` 先做 `hasBluetoothPermission()` 检查（无权限则置 `_permissionDenied=true` 并返回），再用 `TargetDeviceFinder.findPairedTarget(adapter)` 查已配对目标（蓝牙关闭或无目标返回 null 并提示「请先在系统蓝牙中配对并连接 Lolli Pro 3i」），随后 `_busy=true` 并在 `viewModelScope` 启动协程：`newSession(device)` → `HeadphoneSession.connect()`（RFCOMM 10s 超时 → D8 3s 超时）→ 成功后 `refreshAll()`。失败进入 `ConnectionState.Failed(reason)`；`_busy` 在整个连接 + 刷新期间保持 `true`。当前只有用户点击落地页主按钮或 `onPermissionResult(true)` 才会调用 `connect()`，冷启动没有自动触发。
- 自动重连：`scheduleAutoReconnect()` 仅在会话从就绪变为意外断连（`!userDisconnected && !_busy && session === s`）时触发，`8 × 1.8s` 有限次重试，期间 `reconnecting=true`。用户主动 `disconnect()` 会置 `userDisconnected=true` 并停止重连。
- 返回键：`ConsoleApp` 用 `resolveConsoleBack(sheetOpen, settingsOpen, activeTab)` 得到 `CloseSheet / CloseSettings / GoToControl / System`；`BackHandler(enabled = backAction != System)`，`System` 时交回系统默认 `finish()`。`ConsoleBackPolicyTest` 对纯函数做单测。
- 退出清理缺口：`AppViewModel` 没有 `onCleared` 清理；`HeadphoneSession.disconnect()` 是 `suspend`，`transport.close()` 只关闭 `socket` 字段——而 `BluetoothSppTransport.connect()` 在 `s.connect()` 阻塞成功后才把 `socket = s` 赋值，取消（非超时）路径既不关闭正在建立的 socket，`HeadphoneSession.connect()` 的 `catch (e: Exception)` 还会吞掉 `CancellationException`。顶层 `finish()` 后 `viewModelScope` 虽被取消，但 socket 未必关闭；按 Home 时 ViewModel 仍存活，连接、读循环与重连循环都会在后台继续。
- 约束：不新增依赖（仅 Compose / activity-compose / lifecycle-runtime-ktx / coroutines / core-ktx）、不新增权限、不动协议帧与会话状态机语义；界面固定浅色主题，文案直接内联 zh-CN。

## Goals / Non-Goals

**Goals:**

- 应用入口自动发起且仅发起一次连接尝试，由现有落地页「正在连接 / 校验中」进度态承接，成功直达控制台，失败自然落到落地页对应状态，首帧不闪现手动「连接耳机」等待态。
- 顶层返回不再直接退出，改为退出确认框；确认后同步完成会话关闭、任务取消与任务移除（含连接中 / 校验中的 pending socket）。
- Home / 切换 App / 锁屏完全保持现状：不拦截、不断开、后台自动重连照旧。
- 返回策略保持纯函数可单测；对话框拆为无状态 Composable 可测；关键清理路径有 JVM 单测（fake transport）。

**Non-Goals:**

- 不监听 `onStop` / 进程生命周期做后台清理，不引入 `lifecycle-process` 或前台服务。
- 不做强制 `Process.killProcess`、通知栏常驻或后台保活。
- 不自动弹出系统权限请求框；不改变 `connect()` 的协议流程、超时时长与失败文案体系（仅区分蓝牙关闭与未配对）。
- 不改变断连后的 8 次自动重连、LDAC 重连后的 `ensureReadySession` 恢复逻辑。

## Decisions

### 1. 自动连接触发点放在 `AppViewModel` 创建时，而不是 Compose / Activity 生命周期回调

`AppViewModel` 增加一次性入口触发（`init` 中或由 `MainActivity` 在 `savedInstanceState == null` 时显式调用 `connect()`；推荐 `init { connect() }`，ViewModel 构造即触发）。理由：

- ViewModel 在配置变更（旋转、深浅色/字体变化）时由 `ViewModelStore` 保留，不会重复触发；`LaunchedEffect(Unit)` 会随 Activity 重建再次执行，存在误重连风险。
- 不使用 `onStart` / `onResume` 触发，满足「仅进入时一次、后台切回不重复触发」的决策 A。
- 进程被杀后重新进入、或确认退出后重新打开都会新建 Activity + ViewModel，自然再次触发一次。
- 备选：`MainActivity.onCreate` 判断 `savedInstanceState == null` 再调用；语义等价，但把业务决策留在 ViewModel 更内聚，且 UI 测试用真实 `MainActivity` 也能自然覆盖。采用 `init { connect() }`，并在实现中确认 `connect()` 在 `init` 阶段可安全访问 `viewModelScope` / `getApplication()`。

`connect()` 已有的 `if (_busy.value) return` 守卫保留：权限授权回调 `onPermissionResult(true) -> connect()` 或用户点击「重试」时不会与进行中的尝试并发。

### 2. 进入时只尝试一次；失败原因复用现有分支，补充蓝牙关闭文案

入口直接复用 `connect()`：单次 RFCOMM（10s）+ D8（3s），失败即结束，不套 `scheduleAutoReconnect` 的 8 次循环（耳机未开或不在范围时每次都可能耗满超时，进 App 会长时间停在进度态）。

- 无权限：`connect()` 既有权限预检同步置 `_permissionDenied=true` 后返回（不置 `_busy`），落地页进入权限说明态，不自动拉起系统弹窗；授权成功后由既有 `onPermissionResult(true)` 自动 `connect()`。
- 蓝牙未开启 / 无已配对目标：`TargetDeviceFinder` 维持只查 `bondedDevices` 不扫描。在 `connect()` 预检中区分 `adapter?.isEnabled == false` → 「请先开启系统蓝牙」与找不到目标 → 既有「请先在系统蓝牙中配对并连接 Lolli Pro 3i」，均为 `Disconnected + status`，落地页显示「未连接」+「连接耳机」。
- SPP / D8 失败：沿用 `ConnectionState.Failed(reason)`，落地页「连接失败」+ 原因 +「重试」。

### 3. 连接进度态复用落地页；用 `busy && Disconnected` 消除首帧闪现

`connect()` 同步置 `_busy = true` 后才启动协程，随后会话状态依次发出 `Connecting` → `Handshaking` → `Ready/Failed`。为避免第一帧 `Disconnected + busy=true` 被渲染成「未连接 + 连接耳机」，在 `LandingScreen` 状态映射中把 `state.busy && state.connection is ConnectionState.Disconnected` 归入「正在连接」进度视图（主按钮禁用 + loading，与 `Connecting` 同文案），不改动 `HeadphoneSession` 的状态流，也不新增页面。权限态优先于该分支（无权限时 `_busy` 为 false，天然不冲突）。

`_busy` 在连接后覆盖 `refreshAll()`，就绪后控制台顶部进度条照旧；`ready` 一旦为 true 即切入 `ConsoleHome`。

### 4. 返回策略：顶层动作由「交给系统」改为「确认退出」

`ConsoleBackAction` 用 `ConfirmExit` 取代 `System`（或保留 `System` 仅用于无拦截的兜底，实际顶层返回 `ConfirmExit`）；`resolveConsoleBack` 优先级不变：抽屉 → 设置页 → 触控 Tab → 顶层确认退出。`ConsoleApp` 中 `BackHandler` 常开（`enabled = true`），`ConfirmExit` 时置本地状态 `showExitDialog = true`（`rememberSaveable`）。落地页与设置页从落地页打开关闭后的顶层返回走同一分支，因此控制台根与落地页根都会弹确认框。

- 备选：Activity 层 `OnBackPressedDispatcher` 回调。否决：现有返回优先级都在 Compose 纯函数里并有单测，延续同一处处理更一致。
- 对话框使用 material3 `AlertDialog`（已在依赖内）并套 `ConsoleTokens` 配色：标题「退出 EDIFIER Lite？」，正文在就绪时提示「退出后将断开与 Lolli Pro 3i 的连接」、未就绪时「确定退出应用？」，按钮「取消」/「退出」；提供 `exit_dialog` / `exit_cancel` / `exit_confirm` testTag。拆成无状态 `ExitConfirmDialog(connected, onCancel, onConfirm)` 便于 Compose 测试。`showExitDialog` 为 true 时若有新的系统返回键，应优先关闭对话框（取消），不再叠弹。

### 5. 「完全退出」的清理契约：同步关闭、可取消连接、可重入

新增 `AppViewModel.shutdown()`（供确认退出调用），并覆写 `onCleared()` 作为兜底调用同一实现（`finish` 正常路径 `onCleared` 也会被调用；用 `exited` 标志保证幂等）：

1. `userDisconnected = true`，取消 `autoReconnectJob`，置 `_reconnecting=false`。
2. 取消入口/手动连接协程：把 `connect()` 中 `viewModelScope.launch` 的 Job 存为 `connectJob` 并在 `shutdown()` 中 `cancel()`；`ensureReadySession` 等位于其它操作协程内的重连随 `viewModelScope` 一并取消。
3. 同步关闭会话：`session?.let { session = null; it.closeNow() }`。为 `HeadphoneSession` 提供非挂起关闭（或让 `disconnect()` 内部先同步 `transport.close()` + `readJob?.cancel()` + 取消/清空 waiters，不再依赖调用方存活的作用域）；随后取消 `viewModelScope`（或交给 `onCleared`）。关闭 socket 等副作用不能依赖即将被取消的 `viewModelScope` 协程完成。
4. UI 确认按钮回调 `viewModel.shutdown()` 后调用 `finishAndRemoveTask()`（通过 `LocalContext` 解包 `ComponentActivity`/`Activity`，或由 `MainActivity` 传 `onExit` 回调）。

**传输层补齐 pending socket 关闭**：`BluetoothSppTransport.connect()` 在创建 socket 后立即保存引用（或单独 `pendingSocket` 字段），`close()` 同时关闭它；`connect()` 用 `try/finally`/`onCancellation` 在取消或失败时关闭并清空引用；`HeadphoneSession.connect()` 先 `catch (e: CancellationException) { throw e }` 再处理其它异常，避免把取消吞成 `Failed`。对应 JVM 单测用 fake `SppTransport` 验证取消时 `close()` 被调用。

**不调用 `Process.killProcess`**：清理后进程可能被系统列为 cached，但无 Activity、无 socket、无协程、无重连任务，不占用耳机连接；系统可随时回收。满足「完全退出」的语义且避免强杀带来的副作用（测试进程同进程时也会被杀）。从最近任务划掉 / 系统清理走系统杀进程路径，socket 由内核回收，不依赖 `onCleared` 一定执行。

### 6. 后台行为完全不改

不新增 `onStop` / `onPause` / `ProcessLifecycleOwner` 逻辑。Home、切换 App、锁屏、多任务界面停留时 ViewModel 与 `HeadphoneSession` 存活，连接保持、读循环继续、意外断连后 8 次自动重连照旧；回到前台不触发入口自动连接。锁屏 / 切后台期间被系统杀进程与从最近任务划掉等价，下次进入为冷启动自动连接。

## Risks / Trade-offs

- [ViewModel `init` 中触发 `connect()` 的时序/线程] → `viewModelScope` 为 `Main.immediate`，`connect()` 同步段只做权限检查、目标查找与状态置位，IO 都在 `BluetoothSppTransport` 的 `Dispatchers.IO` 中；实现后在真机与仪器测试确认首帧不闪「连接耳机」。
- [退出时正处 RFCOMM 阻塞 `s.connect()`] → socket 引用提前登记 + 取消时 `close()` 促使阻塞调用抛错返回 + `HeadphoneSession` 重抛 `CancellationException`；用 fake transport 单测覆盖，真机验证连接中确认退出后官方 App 可立即占用 SPP。
- [`shutdown()` 与 `onCleared()` 重复执行] → `exited` 幂等标志；`closeNow()` / `transport.close()` 可重复调用。
- [Compose 测试对自动连接结果不稳定（模拟器权限、无配对设备）] → `AppShellUiTest` 只断言落地页容器与允许的状态文案集合（「需要附近设备权限」或「未连接」），不断言具体连接结果；自动连接成功/失败路径由真机冒烟验证，返回策略与对话框用纯函数 + 无状态 Composable 测。
- [确认框期间又收发系统返回] → 返回键在对话框打开时等价于「取消」。
- [不杀进程与用户对「完全退出」的预期差异] → 说明 cached 进程不持有连接与任务；如后续需要连进程立即结束，可单独评估追加。

## Migration Plan

- 纯应用行为变更，无存储 / 协议 / 数据迁移；回滚 `git revert` 本次提交即可。
- 实现顺序：返回策略与对话框 → ViewModel 入口自动连接与落地页 busy 分支 → `shutdown()` / `onCleared` 与传输层 pending socket 关闭 → 测试与 README / 验证记录。
- 验证：`gradlew.bat :app:testDebugUnitTest`（更新返回策略测试 + 新增取消关闭单测）→ `gradlew.bat :app:assembleDebug` → `gradlew.bat :app:connectedDebugAndroidTest`（`AppShellUiTest`、`ConsoleScreensTest` 更新）→ 真机（Lolli Pro 3i）冒烟：冷启动自动连接成功直达控制台、耳机未开/蓝牙关/无权限时回落落地页、顶层返回确认取消与确认退出、退出后最近任务移除且官方 App 可连接耳机、Home 后台保持连接与自动重连。
