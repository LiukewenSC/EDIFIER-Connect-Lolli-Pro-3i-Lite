# Proposal

## Why

EDIFIER Connect 8.5.7 把纯耳机控制与社区、商城（uni-app）、账号登录、AI 翻译/问答、健康运动、广告/推送等大量无关功能捆在一起：58 个唯一权限、32 个 exported 组件、12 个 SDK 生态（DCloud/微信/QQ/微博/支付宝/高德/Umeng 等）。你只需要 EDIFIER Lolli Pro 3i 的耳机功能，因此新建一个干净的自建 Android App，只实现耳机控制，不引入账号、社区、商城和第三方 SDK。

## What Changes

- 新增一个独立的 Android App（新包名、最小权限集合），仅支持 EDIFIER Lolli Pro 3i。
- 按真机实测（2026-12-27）实现 **经典蓝牙 SPP（RFCOMM，UUID `edf00000-edfe-dfed-fedf-edfedfedfedf`）** 连接与 **protocol v2 明文帧**会话，连接后用 D8 查询校验作为就绪门控（详见 `design.md` 与 `docs/verification-1.3.md`）。
- 只实现以下功能范围：
  - 连接、状态与电量（左/右/充电盒）
  - 降噪 5 档与环境声（深度降噪、舒适降噪、防风噪、环境声、降噪关）
  - 音效（Lolli Pro 3i 实测仅 4 个预设：经典、低音增强、清晰人声、高音增强）
  - 解码（LDAC：关闭 / 44.1/48kHz / 96kHz；该型号无 LHDC）
  - 双设备连接能力探测（Lolli Pro 3i 实测 124 无响应，按不支持隐藏）
  - 触控设置（左/右耳 × 轻触2下 / 轻触3下 / 长按 的动作映射）
- **不实现**（明确 Out of scope）：社区、商城、uni-app/DCloud 容器、账号登录、AI 翻译/问答、运动健康、会议记录、桌面小部件、开屏广告、推送通道、固件 OTA、自定义 EQ、BLE GATT/AES 会话。
- 不修改、不重打包官方 APK；只把官方 APK 与真机抓到的协议事实作为依据。

## Capabilities

### New Capabilities

- `device-connection`: 从已配对设备中选定 Lolli Pro 3i，经 SPP（UUID `edf00000-edfe-dfed-fedf-edfedfedfedf`）连接，D8 校验就绪后以 protocol v2 明文帧（`AA EC …` / `BB EC …`，累加和校验）收发命令，处理超时、设备异常帧、断连与重连。
- `device-status`: 读取并展示左/右耳与充电盒电量（`F2` 回包）、连接/佩戴等设备状态。
- `noise-control`: 读取与切换 5 档降噪/环境声模式（193 `[0x22, 0x01..0x05]`，204 回报）。
- `sound-effects`: 读取与设置 Lolli Pro 3i 的 4 个预设音效（196 `[eqIndex]` + 213 回读）。
- `audio-codec`: 查询与切换 LDAC（145 查询 `[0x0C, v]` / 146 设置 `[0x0C, v]`，保存后触发重连并以回读为准）。
- `multipoint-connection`: 探测双设备连接能力（124 查询），无响应/不支持时隐藏入口；支持时才展示 125 开关。
- `touch-controls`: 读取与设置触控动作（240 查询 / 241 设置，左/右耳可切换），选项与取值按实测表。
- `app-scope`: 约束应用范围与权限面——只包含耳机功能入口，不包含账号/社区/商城/AI 等模块，仅申请蓝牙连接所需的最小权限，离线可用。

### Modified Capabilities

（无，本项目为全新能力集合。）

## Impact

- 无既有代码可改，全部为新增（目录含官方 APK 证据、`docs/`、`openspec/`、`app/` Android 工程）。
- 依赖 REA 对 `EDIFIER Connect_8.5.7.apk` 的静态分析与 2026-12-27 真机实测（`docs/verification-1.3.md`、`docs/captures/`）。
- 关键外部接口：系统蓝牙配对、SPP RFCOMM 服务 `edf00000-edfe-dfed-fedf-edfedfedfedf`、经典蓝牙 A2DP（LDAC 切换后的系统重连）。
- 主要已知限制：未解析 D8 能力位（首版只校验不解析）；触控带子项的 `parentValues` 未补测（首版不做子项写入）；双设备连接在当前固件无响应；Android 16 上无法从 bugreport 取得 btsnoop 原件。
- 技术栈：Android 原生 Kotlin + Jetpack Compose（minSdk 26），包名 `com.kewen.pureheadphone`，应用名「纯耳机」。
