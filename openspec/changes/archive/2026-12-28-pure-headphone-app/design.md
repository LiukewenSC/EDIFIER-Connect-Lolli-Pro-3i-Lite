# Design

## Context

- 证据来源：官方 `EDIFIER Connect_8.5.7.apk`（sha256 `fac77091…3779`）静态分析（REA/JADX，未执行、未验签）+ **2026-12-27 真机实测**（OnePlus NE2210 / Android 16，官方 App 8.5.7 + 自写探针，见 `docs/verification-1.3.md`）。动机见 `proposal.md`，行为契约见 `specs/`。
- 目标设备 Lolli Pro 3i（产品库 `id=467`，`ProductScheme=JL`，TWS，`HeadsetType=1`）实测结论：
  - **通道：经典蓝牙 SPP / RFCOMM**，服务 UUID `edf00000-edfe-dfed-fedf-edfedfedfedf`（产品库 `ProductSPPUuid`）；官方 App 走「历史成功路径优先回连 SPP」，BLE 扫描（`0x3401`）只用于识别 MAC，不建 GATT 连接。
  - **协议：protocol v2 明文帧**（`encryption=0x0`，`aes=false`）：请求 `AA EC cmd lenHi lenLo payload… sum`，回包 `BB EC cmd lenHi lenLo payload… sum`，校验=全部前置字节累加低 8 位；`appCode=0xEC`。
  - **握手即 D8 校验**：连上后立即发 `AA EC D8 00 00 6E`，校验回包（27 字节），再发状态查询。
  - **能力**：只有 LDAC（无 LHDC）；双设备查询(124) 3 秒无响应、官方无入口（按不支持隐藏）；官方无自定义 EQ/音效页，只暴露 4 个预设音效（`eq_set [index]` + `eq_query` 回读）；触控由 240/241 查询与设置；电量在 `F2` 响应 `payload[1]/[2]/[3]`（左/右/仓，0=离线）。
  - 反向证据保留：`docs/protocol-v2-handshake.md` 第 3–5 节的 AES/CBC 握手与 GATT 特征只属于 BLE/protocol-v2-AES 路径，对 Lolli Pro 3i 实测未触发，本项目不作为主线（仅作备用文档）。
- 约束：`EDFAesSDK` 包名白名单/官方 SDK 均不引入；不改官方 APK；仅系统蓝牙 API；仅对本机（自己的耳机）互操作。

## Goals / Non-Goals

**Goals:**

- 用最少自研代码实现「已配对设备 → SPP 连接 → D8 校验 → 明文 protocol v2 帧」会话，并覆盖 `specs/` 中全部耳机功能。
- 纯离线、无账号、无第三方业务 SDK；manifest 权限只保留 SPP 连接所需。
- 每层可单独验证：协议层纯 JVM 可测；真机可回归（官方 App 对照）。

**Non-Goals:**

- 不做 BLE GATT/AES 会话实现（已有文档备用）、不做 SPP 以外的 USB/盒类通道、不做多型号通用适配；不做官方账号/社区/商城/AI/OTA 等。
- 不重打包官方 APK，不引用官方 APK 内的 SDK 代码或资源；不要求手机已 root。

## Decisions

1. **传输采用 SPP（Classic Bluetooth RFCOMM）**：通过 `BluetoothAdapter.getBondedDevices()` 找到名为 `EDIFIER Lolli Pro 3i`（或用户确认的已配对设备）的 `BluetoothDevice`，用 `createRfcommSocketToServiceRecord(UUID.fromString("edf00000-edfe-dfed-fedf-edfedfedfedf"))` 连接。备选 BLE GATT（0x3401/`48093401-…`/AES 握手）：真机证明官方链路不走 BLE，放弃作为主线。不需要 `BLUETOOTH_SCAN`；**不要调用 `cancelDiscovery()`**（Android 12+ 需要 SCAN 权限，实测会 SecurityException）。
2. **protocol v2 明文帧 + 单一串行会话**：纯 Kotlin 模块实现帧编解码/校验（`AA EC …`、`BB EC …`）、按 `cmdIndex` 匹配请求与回包、超时（默认 3s）、`0x16 device_exception` 作为设备拒绝处理、主动上报帧分发；一个连接管理类持有 socket 与读写协程，命令串行队列。备选复用官方 `CommandManager` 规则（已从反编译核对一致：`packFrame`/`addCRC` 求和校验）。
3. **D8 校验作为就绪门控**：`connect()` → 发 D8 → 校验收到 `BB EC D8` 27 字节回包 → 状态置 READY；只有 READY 才能发业务命令；断连清理并允许重连（重连后重新 D8，不复用旧 socket/状态）。首版 D8 只做原样校验与保存，不解析能力位（能力项从实测与专用查询获得；后续如需要再按 `D8Bean` 反编译解析）。
4. **命令层数据驱动 + 实测常量**：已实测映射固化为代码常量（ANC 5 档 `[22 01..05]`；EQ 索引 0..3；LDAC `[0C 00/01/02]`；触控 combineIndex/选项值）。音效/触控选项集合与文案：Lolli Pro 3i 首版使用实测选项表（官方 UI 文案一致），后续可改为设备数据驱动；设备不响应/不支持的功能（双设备）隐藏入口。
5. **A2DP 协同**：LDAC 保存后设备/系统会重连（实测 UI 提示「产品即将重连APP」）；应用发送 `146 [0C v]` 并收到回包后，等待 SPP 重连（重新 D8）与系统 A2DP 状态变化，再回读 `145` 作为真实解码状态；失败/超时回读原值并提示。读取 A2DP 当前 codec 可选（`BluetoothA2dp`/`dumpsys` 不可用时仅靠 145 回读）。
6. **权限与范围硬约束**：Android 12+ 仅运行时申请 `BLUETOOTH_CONNECT`；`≤Android 11` 使用安装期 `BLUETOOTH`/`BLUETOOTH_ADMIN`（旧权限，`maxSdkVersion=30` 声明）；不申请 `BLUETOOTH_SCAN`、`INTERNET`、位置、存储、相机、麦克风、电话状态、`AD_ID`、`REQUEST_INSTALL_PACKAGES`、通知/前台服务（首版应用仅前台操作，不驻留后台）。目标 SDK 36，minSdk 26。
7. **技术栈：Android 原生 Kotlin + Jetpack Compose**（用户已确认）：单 `app` 模块，无第三方 BLE/业务 SDK；依赖仅 AndroidX/Compose/Kotlin 协程/JUnit。

## Risks / Trade-offs

- [系统蓝牙未配对/耳机未连接 A2DP 时 SPP 不可用] → 首版明确提示「请先在系统蓝牙里配对并连接 Lolli Pro 3i」；配对流程不在应用内做（降低权限与复杂度）。
- [LDAC 切换触发重连，若重连慢/失败会短暂失去会话] → 发送后等待重连并回读 145；超时提示并将界面回滚到回读值。
- [深度降噪在未佩戴时被设备拒绝（exception 06）] → 把 `device_exception` 载荷映射为提示文案（如「请将耳机放入双耳」），保持原档位。
- [触控子项（带 parentValues）写入布局未完全确认] → 首版只实现已测的顶层选项（左/右耳 × 轻触2下/3下/长按 × 选项值 07/08 等），带子项的功能先读不写或经真机补测后再开。
- [不同手机厂商/系统对 SPP 并发连接限制] → 与官方 App 互斥：官方 App 若占用 SPP，需要先断开/强停官方 App（提示用户）；重连重试有限次。
- [D8 能力位未解析] → 首版不依赖能力位，仅校验 D8 回包；不支持的功能用专门查询（如 124 无响应）或实测结论隐藏。

## Migration Plan

全新 App，无存量数据迁移；官方 App 不受影响、可并存（但不能同时占用 SPP）。按里程碑在真机验证：M1 协议层（纯 JVM 单测）→ M2 SPP 连接/D8/电量 → M3 降噪/音效/LDAC → M4 触控（+ 双设备探测）→ M5 权限/依赖/离线审计与回归。回滚即卸载新 App。

## Open Questions

- 触控带子项选项（降噪模式/场景模式的具体子项）的 `parentValues` 编码，待后续真机补测；首版仅实现顶层选项。
- 自定义 EQ / 音效 187/188 等未在官方 Lolli Pro 3i 界面出现的能力，首版不做（隐藏）；如需后续再研究。
- 双设备连接在其他固件版本是否开放未知；按「探测无响应即隐藏」实现。
