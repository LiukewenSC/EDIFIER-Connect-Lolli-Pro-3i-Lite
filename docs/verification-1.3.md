# 真机验证记录（任务 1.3 & 1.4）

- 日期：2026-12-27 18:11–18:40（Asia/Shanghai）
- 手机：OnePlus NE2210（一加 10 Pro），Android 16 / API 36，user build，未 root
- 官方 App：`com.edifier.edifierconnect` 8.5.7（版本号 304）
- 耳机：EDIFIER Lolli Pro 3i，已配对 MAC `6C:16:29:7F:AD:57`
- 方法：官方 App 全流程操作 + `logcat`（`BTConnect ----` 原始帧日志）+ 开发者选项「启用蓝牙 HCI 信息收集日志=已启用（Full）」+ `adb bugreport` + 自写 Kotlin 探针 App（`com.kewen.pureheadphone`）

## 1.3 抓包与逐条对照

### 归档文件（`docs/captures/`）
| 文件 | 说明 |
|---|---|
| `bluetooth_stack_20261227_181142_11425.log` | bugreport 中的蓝牙栈日志（5.5MB，覆盖 18:11:42 起的整个会话，含 SPP/SPP 连接、RFCOMM/UUID 等底层事件） |
| `spp_frames_2026-12-27.txt` | logcat 里官方 App 打印的 `spp 发送数据/收到数据 rawData` 记录（注：抓取前多次清过 logcat 缓冲，只保留了尾部若干条；完整帧样本已整理进 `docs/lolli-pro-3i-commands.md` §10） |

**btsnoop 限制**：本机（Android 16 / OxygenOS 16）HCI snoop 已置为 Full（`dumpsys bluetooth_manager` 显示 `sSnoopLogSettingAtEnable = FULL`），但两次 bugreport 均未包含 `btsnoop_hci.log`；bugreport 主日志显示 `DumpSnoozLogToFile: btsnoop log is enabled, skip dumping btsnooz log`，完整 btsnoop 只写在 `/data/misc/bluetooth/logs/`（shell 无权限读取，且 user build 无法 `setprop persist.bluetooth.btsnooplogmode` / 用 `settings put bluetooth_hci_snoop_log` 生效，只能 UI 手动开启）。因此本轮以 **蓝牙栈日志 + 官方 App 原始帧 logcat + 自写探针实测** 作为帧级证据，未归档 btsnoop。若必须留存 btsnoop，需要 root 或可读该路径的工程机。

### 一致项（与 `docs/protocol-v2-handshake.md` / `docs/lolli-pro-3i-commands.md` 静态推断一致）
- `ProductSearchUuid=0x3401`、`protocol-version=2`、`encryption-method=0`、产品目录 `catalogId=467` 在运行日志中均得到印证（`[bleVersion = 2, encryption = 0]`、`产品检测 ... catalogId=467, productName=Lolli Pro 3i`）。
- 帧封装：`AA appCode cmdIdx lenHi lenLo payload… checksum(sum&0xFF)`、回包 `BB …`；`packFrame`/`addCRC` 的校验算法与 logcat 中所有帧逐条吻合。
- SPP UUID `edf00000-edfe-dfed-fedf-edfedfedfedf`（`SPP attempt start ... uuid=edf00000-…`）。
- 降噪 5 档/环境声、EQ、LDAC、触控、状态查询的命令号（193/204/196/213/145/146/240/241/242/198/195 等）全部与 `CommandIndex`/`CommandManager` 推断吻合。

### 差异项（静态推断错误或未覆盖，已修订文档）
1. **传输通道**：实际走 **SPP（经典蓝牙 RFCOMM）**，不是 BLE GATT。日志 `transport_connected transport=SPP protocol=2 encryption=0x0 aes=false ready=true`；BLE 只用于连接前的一次扫描识别 MAC。→ 已在协议文档 §7 更正。
2. **无 AES 握手**：SPP 路径 `aes=false`，帧为明文；协议文档第 3–5 节的 AES/CBC 握手是 BLE/`protocol==2` 的 AES 路径，Lolli Pro 3i 实测未走。→ 已在协议文档 §7 说明。
3. **请求 appCode=0xEC（236）**，不是 0：所有实测请求帧均为 `AA EC …`，回包 `BB EC …`（`appCode` 回显 EC）。→ 已修订命令文档。
4. **D8 响应样本**修正为 27 字节：`C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02`（原文档少记一个 `01`）。→ 已修订。
5. **深度降噪在未佩戴时被设备拒绝**：`anc_set [22 01]` → `device_exception(0x16) [06]`，App 弹「请将耳机的左右耳放入您的双耳」；其余 4 档正常。→ 已补充。
6. **Lolli Pro 3i 只有 LDAC、没有 LHDC 选项**（官方高清音频编解码页仅有 96kHz / 44.1/48kHz / 关闭LDAC）。→ 已补充。
7. **双设备连接**：官方 App 对 Lolli Pro 3i 无入口、整轮日志无 124/125 帧；1.4 探针直接发 124 查询 3 秒内**无任何响应**。→ 记录为「疑似不支持」。
8. **Android 12+ 上 `BluetoothAdapter.cancelDiscovery()` 需要 `BLUETOOTH_SCAN` 权限**（探针首次运行因此崩溃 `SecurityException`）；SPP 连接本身只需要 `BLUETOOTH_CONNECT`，探针去掉 `cancelDiscovery()` 后正常，未新增权限。→ 对最小权限设计的输入。

### 已实测验证的命令/样本（详见 `docs/lolli-pro-3i-commands.md` §10）
- D8 查询/响应（27B）、版本 1.1.1、状态/电量 `F2` 响应 `03 64 64 00 03 11`（L/R 100/100，仓离线；后续 99% 变化同步）、`a2dp_query`、`game_state_query`。
- 降噪 5 档 `anc_set [22 01..05]` 的发送帧、应答帧与 `anc_query` 状态推送；`[22 04]`=环境声、`[22 05]`=降噪关等全部逐条对齐。
- EQ `eq_set [index]`（0=经典、1=低音增强实测）→ `eq_query` 回读；应答 payload 固定 `[01]`。
- LDAC：`query 145 → [0C 00]`；`set 146 [0C 01]` → 重连后系统 A2DP 变为 LDAC 48kHz/32bit、查询返回 `[0C 01]`；`set 146 [0C 00]` → 回到 SBC。保存后 App/耳机自动重连。
- 触控：`tap_query 240`（index 1/4 响应）、`tap_set 241`（`[01 07]` 左耳双击=降噪模式、`[01 08]`=场景模式，含子菜单展开/恢复过程）。

## 1.4 最小 Kotlin 原型（真机）

工程：`app/`（Kotlin + Jetpack Compose，minSdk 26，`com.kewen.pureheadphone`，应用名「纯耳机」），当前为真机探针界面。
探针实现：`app/src/main/java/com/kewen/pureheadphone/LolliProtocol.kt` + `SppProbe.kt` + `MainActivity.kt`。流程：找已配对的 `Lolli Pro 3i` → RFCOMM 连接 SPP UUID → D8 查询校验 → 读状态/电量 → 查降噪状态 → 查 124 双设备 → 查 145 解码状态。

### 探针真机输出（原文，`docs/captures/probe_1.4_output.txt`）
```
目标: EDIFIER Lolli Pro 3i 6C:16:29:7F:AD:57
RFCOMM 连接中...
SPP 已连接
TX: AA EC D8 00 00 6E
RX: hdr=BB app=EC cmd=D8 payload=C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02
D8 响应 payload(27): C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02
TX: AA EC F2 00 00 88
RX: hdr=BB app=EC cmd=F2 payload=03 59 58 00 03 11
状态响应 payload(6): 03 59 58 00 03 11
解析: 左耳=89% 右耳=88% 充电盒=离线
TX: AA EC CC 00 00 62
RX: hdr=BB app=EC cmd=CC payload=22 04
降噪状态 payload: 22 04
TX: AA EC 7C 00 00 12
（3 秒内无 cmd=7C 响应）
TX: AA EC 91 00 00 27
RX: hdr=BB app=EC cmd=91 payload=0C 00
解码状态(145) payload: 0C 00
```

### 1.4 结论
- **「连接 → 握手（D8 校验）→ 读电量」在真机上成立**：新包名 `com.kewen.pureheadphone` 的独立 App 不依赖官方 SDK，SPP 直连耳机成功；D8 回包与官方 App 逐字节一致；`0xF2` 响应解析出左耳 89%、右耳 88%、充电盒离线（与当时官方 App 首页显示的 89/88/离线一致，电量实时变化过）。
- **Lolli Pro 3i 的双设备连接（124/125）无响应**，与官方 App 不提供入口一致，倾向判定该型号固件不支持。
- 145 查询回 `0C 00`（LDAC 关闭），说明解码状态查询可直接读到。
- 运行环境注意：Android 12+ 不要调用 `cancelDiscovery()`，除非申请了 `BLUETOOTH_SCAN`；SPP 方案只需要 `BLUETOOTH_CONNECT`（≤Android 11 用旧 `BLUETOOTH` 权限）。
- 本机 user build 无法导出 `/data/misc/bluetooth/logs` 的 btsnoop 原文件（见 1.3 限制）。

## 对规格/设计的影响（待确认后才改 OpenSpec 文件）
- `design.md`「只做 BLE 单通道 / 自行实现 protocol v2 AES 握手」与实测不符：真实可用的 Lolli Pro 3i 路径是 **SPP RFCOMM + protocol v2 明文帧**（`aes=false`）；BLE 只是官方 App 的可选发现手段。建议把连接层决策改为 SPP 优先（Classic Bluetooth 配对 + RFCOMM），AES 握手保留为 BLE 备选。
- `specs/device-connection/spec.md` 中关于「扫描 UUID 0x3401 / GATT 服务 `48093401-…` / 读写特征 / protocol v2 AES 握手」的 requirement/scenario 需要改写为 SPP/UUID `edf00000-…`/D8 校验/明文帧（或明确双通道）。
- `specs/audio-codec/spec.md`、`specs/multipoint-connection/spec.md` 需按实测收窄：Lolli Pro 3i 官方只提供 LDAC（无 LHDC）；双设备连接该型号疑似不支持（按「设备不支持则隐藏」场景处理）。
- `specs/touch-controls/spec.md` 等行为契约本身仍成立（设备数据驱动），只需在命令文档里补实测映射。
- 对应 `tasks.md` 中 3.x（AES 派生/握手状态机）与 4.x（BLE 扫描/GATT）措辞要按 SPP 路线重写；3.2 的 AES 部分可保留为 BLE 备用，不再阻塞主线。
