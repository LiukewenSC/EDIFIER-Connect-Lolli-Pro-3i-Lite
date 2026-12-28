# EDIFIER Lite

> 面向 **EDIFIER Lolli Pro 3i** 的极简、离线、无账号 Android 耳机控制 App（个人自用移植版）。

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)](#)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)](#)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4)](#)
[![Offline](https://img.shields.io/badge/Offline-No%20Account-17191C)](#)

| C1 一屏控制台 | 桌面图标 |
|---|---|
| ![控制台](docs/captures/c1-console-ui/23-console-edifier-lite.png) | ![图标](docs/captures/c1-console-ui/22-launcher-edifier-lite.png) |

> 更多界面与验证截图见 [`docs/verification-c1-console-ui.md`](docs/verification-c1-console-ui.md) 与 [`docs/captures/c1-console-ui/`](docs/captures/c1-console-ui/)。

## 功能

- **连接管理**：只连接系统蓝牙中已配对的 `EDIFIER Lolli Pro 3i`（不做扫描）；SPP/RFCOMM 连接 → D8 握手校验 → 就绪；断连自动重连（有限次）；连接落地页覆盖未连接 / 连接中 / D8 校验中 / 失败 / 权限被拒 / 自动重连等状态。
- **C1 一屏控制台**：暖白底 + 白卡 + 墨黑选中 + 信号橙点缀，一屏内直接看到并操作：
  - **电量**：左耳 / 右耳 / 充电盒（离线明确显示「离线」）
  - **降噪**：深度降噪 / 舒适降噪 / 防风噪 / 环境声 / 降噪关（5 档）
  - **场景模式**：音乐 / 游戏 / 空间音效
  - **音效**：经典 / 低音增强 / 清晰人声 / 高音增强（4 预设）
  - **LDAC 高清解码**：关闭 / 44.1/48kHz / 96kHz（点选即下发，等待重连并回读）
  - **触控**：左耳 / 右耳摘要，进入二级页编辑「轻触2下 / 轻触3下 / 长按」× 9 种动作
- **场景模式与音效联动**：仅「音乐」场景下音效可调；「游戏」「空间音效」下音效区置灰、不显示选中项，并提示「当前场景模式已是最佳EQ设置，不建议再自行调整。」；切回音乐自动回读恢复。
- **设置页**：设备信息、同步时间、刷新状态、断开 / 重新连接；双设备连接仅在设备探测支持时展示（Lolli Pro 3i 当前固件实测不支持，自动隐藏）。
- **反馈**：底部 Snackbar 展示操作结果与设备异常（如未佩戴 `16/06`、音效锁定 `16/07`）；操作进行中禁用相关控件并显示进度条。
- **自适应图标**：墨黑底 + 橙色同心环 + 居中耳豆（方案 E），含 Android 13+ 单色主题图标层。
- **纯离线**：无账号、无网络、无第三方业务 SDK；仅申请 `BLUETOOTH_CONNECT`（Android ≤11 使用安装期 `BLUETOOTH`）。

## 支持范围与边界

- 仅适配 **EDIFIER Lolli Pro 3i**（官方 App 8.5.7 / 固件 1.1.1 研究，SPP protocol v2 明文帧）。
- 不包含：社区、商城、底部「音乐/我的」、登录注册、AI 翻译/问答、官方三页轮播/独立场景模式页、应用内更新、自定义 EQ、LHDC、固件升级等。
- 不重打包官方 APK，不引用官方 APK 的代码或图片资源；所有界面图标与配色均为自绘/自定。
- 与官方 **EDIFIER Connect** 互斥（同一时间只能一个应用占用 SPP）：使用本 App 前请先退出或强制停止官方 App。

## 技术栈

- Kotlin + Jetpack Compose + Material3，单 `app` 模块
- `minSdk 26` / `compileSdk 36` / `targetSdk 36`，JDK 17
- 依赖仅 AndroidX / Compose BOM / Kotlin 协程（无第三方业务 SDK、无网络权限）
- 协议层纯 Kotlin（可 JVM 单测），传输层使用系统 `BluetoothAdapter` RFCOMM SPP

## 项目结构

```text
app/src/main/java/com/kewen/pureheadphone/
├── MainActivity.kt            # 单 Activity，edge-to-edge 入口
├── AppShell.kt                # PureHeadphoneApp(viewModel) -> ui.ConsoleApp
├── AppViewModel.kt            # 连接/查询/切换/回读/自动重连/Snackbar 事件
├── SyncedAt.kt                # 同步时间 HH:mm 格式化
├── LolliProtocol.kt           # 早期探针用帧编解码
├── SppProbe.kt                # 早期 SPP 探针
├── protocol/                  # 帧编解码、命令与解析、快照归约、状态机
├── session/                   # HeadphoneSession（SPP 会话 + 请求匹配 + D8 门控）
├── transport/                 # BluetoothSppTransport / TargetDeviceFinder
└── ui/
    ├── ConsoleApp.kt          # 根壳层：落地页/控制台/二级页路由 + Snackbar
    ├── LandingScreen.kt       # 连接落地页（未连接/连接中/校验/失败/权限/重连）
    ├── ConsoleScreen.kt       # C1 一屏控制台
    ├── TouchEditScreen.kt     # 触控编辑页
    ├── SettingsScreen.kt      # 设置页
    ├── ConsoleUiState.kt      # 无状态 UI 模型
    ├── theme/ConsoleTokens.kt # C1 设计 token（浅色固定主题）
    ├── icons/ConsoleIcons.kt  # 自绘 ImageVector 图标
    └── components/            # 卡片/胶囊/分段控件/单选行等基础组件

app/src/test/                  # JVM 单测（协议/会话/归约/同步时间/manifest 审计）
app/src/androidTest/           # Compose UI 测试（AppShellUiTest / ConsoleScreensTest）
app/src/main/res/              # 自适应启动图标（前景/单色层/背景色/adaptive-icon）
docs/                          # 协议、验证记录、概念稿、图标候选与截图
openspec/                      # OpenSpec 规范、变更与任务（c1-console-ui）
```

## 构建与运行

前置条件：JDK 17、Android SDK（platform 36 / build-tools）、已配对并连接 Lolli Pro 3i 的 Android 8.0+ 手机。

```bash
# 构建 Debug APK
./gradlew :app:assembleDebug

# 安装（先退出/强制停止官方 EDIFIER Connect）
adb install -r app/build/outputs/apk/debug/app-debug.apk

# JVM 单测（59 项）
./gradlew :app:testDebugUnitTest

# 真机 UI 测试（22 项，需连接一台 Android 设备/模拟器，测试不依赖连接耳机）
./gradlew :app:connectedDebugAndroidTest
```

Windows 下将 `./gradlew` 换成 `gradlew.bat`。

## 协议与命令速览

所有帧为 protocol v2 明文：请求 `AA EC cmd lenHi lenLo payload… sum`，回包 `BB EC …`，`sum` 为前置字节累加低 8 位。

| 功能 | 命令 | 说明 |
|---|---|---|
| D8 握手校验 | 216 | 连接后立即发 `AA EC D8 00 00 6E`，校验 27 字节回包后进入就绪 |
| 电量/状态 | 242 | 回包 `payload[1..3]` = 左耳 / 右耳 / 充电盒（0=离线） |
| 降噪 | 193 / 204 | 设置 `[0x22, mode]`（01..05）；查询 204 回 `[0x22, mode]` |
| 场景模式 | 9 / 8 | 设置 `[目标 rr]`（0=音乐 / 1=游戏 / 2=空间音效）；查询 8 回 `[rr, supportIndex]` |
| 音效 EQ | 196 / 213 | 设置 `[eqIndex]`（0..3）；查询 213 回 `[eqIndex]`，非音乐场景回 `FF` |
| LDAC | 146 / 145 | 设置 `[0x0C, value]`（00 关闭 / 01 48kHz / 02 96kHz）；查询 145 回 `[0x0C, value]` |
| 触控 | 241 / 240 | `241 [combineIndex, actionValue]`（左右耳 × 轻触2下/3下/长按） |
| 双设备（探测） | 124 / 125 | 124 查询；Lolli Pro 3i 固件无响应视为不支持并隐藏入口 |
| 设备异常 | 22 (`0x16`) | `16 00 01 06` 未佩戴提示；`16 00 01 07` 非音乐场景音效锁定提示 |

完整抓帧、时序和说明见 [`docs/lolli-pro-3i-commands.md`](docs/lolli-pro-3i-commands.md)、[`docs/protocol-v2-handshake.md`](docs/protocol-v2-handshake.md)、[`docs/a2dp-codec-flow.md`](docs/a2dp-codec-flow.md)。

## 测试与验证

- JVM 单测 **59 项**（协议帧/命令解析/状态机/会话/快照归约/同步时间格式化/manifest 权限审计）。
- 真机仪器测试 **22 项**（落地页/控制台各状态与联动/触控编辑/设置/禁区文案），在 OnePlus NE2210（Android 16）上通过。
- 真机端到端验证（连接、D8、电量、降噪、场景模式、音效联动、LDAC 重连回读、触控编辑、设置刷新/断开/重连、断连自动重连）与缺陷修复记录见 [`docs/verification-c1-console-ui.md`](docs/verification-c1-console-ui.md) 与 [`docs/captures/c1-console-ui/`](docs/captures/c1-console-ui/)。
- 历史里程碑验证见 `docs/verification-*.md`、`docs/regression-11.4.md`、`docs/audit-*.md`。

## 设计资料

- C1 一屏控制台概念稿：[`docs/mockups/compare.html`](docs/mockups/compare.html)（C1/C2/C3 对比）与 `docs/mockups/c1-console.*`
- 启动图标候选与最终方案 E：[`docs/icon-candidates/compare-icons.html`](docs/icon-candidates/compare-icons.html)（`icon-e.svg` 为最终采用）
- OpenSpec 变更 `c1-console-ui`：`openspec/changes/c1-console-ui/`（proposal / design / specs / tasks，`device-console-ui`、`scene-mode` 与 `app-scope` 增量）

## 权限说明

| 权限 | 用途 |
|---|---|
| `android.permission.BLUETOOTH_CONNECT`（Android 12+ 运行时「附近设备」） | 查找已配对耳机并建立 SPP/RFCOMM 连接 |
| `android.permission.BLUETOOTH`（`maxSdkVersion=30`） | Android 11 及以下连接 SPP 所需 |

不申请 `BLUETOOTH_SCAN`、位置、存储、网络、通知、前台服务等权限；不调用 `startDiscovery`/`cancelDiscovery` 等扫描 API。

## 声明

- 本项目为个人学习/自用项目，与 EDIFIER（漫步者）官方无关，未获官方授权或认可；「EDIFIER」「Lolli Pro 3i」等商标归其权利人所有。
- 协议与界面行为来自对自有设备及官方 App 8.5.7 的静态/动态研究；仓库不包含官方 APK（已在 `.gitignore` 中排除）或官方 SDK/资源。
- 使用本 App 造成的任何设备问题或数据变化由使用者自行承担。
