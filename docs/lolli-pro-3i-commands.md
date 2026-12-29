# Lolli Pro 3i 命令表（v1 范围）

> 来源：`EDIFIER Connect_8.5.7.apk` 静态分析（`CommandManager` 反编译 + `CommandIndex` 的 DEX 静态字段值 + 产品库记录）。
> 协议与加密见 `docs/protocol-v2-handshake.md`。所有业务命令均在握手 READY 后发送，payload 会被会话层 AES-CBC 加密（`AesManager.prepareSend`/`transformFrame`）。
> 状态：`已验证` = 由反编译代码直接确认；`待抓包` = 需任务 1.3 真机抓包/继续追代码确认完整取值或响应布局。

## 0. 本机参数

- 产品：Lolli Pro 3i（id 467，`ProductScheme=JL`，TWS，`HeadsetType=1`）
- 扫描 UUID `0x3401`；服务 `48093401-…`、写 `48090002-…`、读/通知 `48090001-…`
- `protocol-version=2`、`encryption-method=0`（`bleVersion=2`）
- 应用层请求帧（加密前）：`AA appCode cmdIdx HL LL payload CS`；**真机实测 `appCode = 0xEC`（236）**（见 §10；早先从 `CommandBean` 构造参数推断的 `appCode=0` 有误）。`CS`=累加低 8 位。
- 响应帧：`BB appCode cmdIdx HL LL payload CS`（实测全部 `0xBB` 开头、`appCode=0xEC`）；解析出 `CommandBean(header, appCode, commandIndex, payload…)`。

> 注：`CommandBean` 的 6 参构造第 4 参按调用点写法为 `0`（appCode）。各命令响应统一按 `CommandBean.getPayload()` 的字节下标读取（`EDUtils.getByteValue(payload, i)` 为无符号取值）。

## 1. 能力/配置查询（D8）

| 命令 | 编号 | 请求 payload | 说明 |
|---|---|---|---|
| `device_function_query`（D8） | 216 | 空 | 设备能力位图/结构，响应解析为 `D8Bean`（`ConnectManager.dispatchReceivedCommand`：`commandIndex==216` → `setD8Bean(new D8Bean(payload))`，`ev_8335117a…fbe6`）。`CommandManager` 里 `queryBatteryByProtocol`/`getHeadsetStateSafe` 等按 `D8Bean`（B29/B25 等）决定是否发对应查询。**待抓包**：D8 中各能力位与 Lolli Pro 3i 的实际返回。 |

## 2. 设备状态、电量、佩戴

| 功能 | 命令 | 编号 | 请求 payload | 响应/说明 | 状态 |
|---|---|---|---|---|---|
| 读取电量（F2 电量查询） | `battery_query` | 208 | 空（`queryElectricity`） | 响应布局**待抓包**（`DeviceHomeViewModel.commandBean` 的 `0xD0` 分支未逐条展开） | 请求已验证 / 响应待抓包 |
| TWS 状态查询（电量/状态） | `device_state_query` | 242 | 空（`queryTwsState`） | 同上；`queryBatteryByProtocol` 选择逻辑：`D8.B29.isSupportF2PowerQuery || (!overEar && !neckband)` → 发 208，否则 242 | 请求已验证 / 响应待抓包 |
| 耳机状态查询 | `wired_headset_query` | 192 | 空（`getHeadsetStateSafe`） | 仅当 `D8.B25.isSupportHeadsetState` 才发 | 请求已验证 |
| 佩戴/入耳检测状态查询 | `in_ear_detection_state_query` | 251 | 空（`getWearDetection`） | 响应布局**待抓包** | 请求已验证 |
| 入耳检测开关 | `in_ear_detection_state_set` | 252 | 待查（`setWearDetection` 参数签名） | 待抓包 | 待核对 |
| 连接/佩戴事件 | `0xCC` 帧 | — | — | 状态变化上报（头部语义待抓包确认） | 待抓包 |

## 3. 降噪与环境声（5 档）

首页 5 档：深度降噪、舒适降噪、防风噪、环境声、降噪关（来自官方首页截图）。

| 功能 | 命令 | 编号 | 请求 payload | 响应/说明 | 状态 |
|---|---|---|---|---|---|
| 查询降噪状态 | `anc_query` | 204 | 空（`queryDenioseStatus`） | 响应布局**待抓包**（`DeviceHomeViewModel` 的 `0xCC` 分支包含 ANC 状态处理，未逐条展开） | 请求已验证 / 响应待抓包 |
| 设置 ANC | `anc_set` | 193 | `bleVersion==2`：`[ancIndex, ancValue]` 或 `[ancIndex, ancValue, ancProgress]`（`getANCCommand`/`setANCCommand`，`ancProgress>0` 才带第三字节） | 档位 `ancIndex/ancValue` 与 5 档枚举的对应值**待抓包/查枚举** | 请求格式已验证 / 枚举值待确认 |
| 设置降噪模式（旧/通用路径） | `denoise_mode_set` | 131 | `[mode]`（`setDenoiseMode(value)`） | 该型号走 `anc_set`(193) 还是 `denoise_mode_set`(131) **待抓包确认** | 待确认 |
| 查询降噪模式 | `denoise_mode_query` | 127 | 空 | 同上 | 待确认 |
| 抗风噪状态查询 | `wind_noise_state_query` | 92 | 空（`getWindNoise`） | 响应**待抓包** | 请求已验证 |
| 抗风噪设置 | `wind_noise_state_set` | 93 | `[value]`（`setWindNoise(value)`） | 与 5 档中「防风噪」的关系**待抓包确认** | 请求格式已验证 |

> 备注：5 档在首页是独立卡片（`AncSecondaryAdapter`、`AncType`/`AncConfigBean` 等）；要确定 5 档对应哪个命令序列（`anc_set` 多字节还是 `denoise_mode_set`），以真机抓包为准。

## 4. 音效 / EQ

官方入口：`page.newskin.audioquality.AudioQualityActivity` / `AudioQualityViewModel`（`ev_dd0b2cff…8b3c`）。`queryEq()` 发 213（`ev_19c341ac…0701`）。

| 功能 | 命令 | 编号 | 请求 payload | 响应/说明 | 状态 |
|---|---|---|---|---|---|
| 查询当前 EQ/音效 | `eq_query` | 213 | 空（`getEqCommand`） | 响应：`payload[0]` = 当前 EQ 索引（`AudioQualityViewModel.commandBean`：`commandIndex==213 → getByteValue(payload,0)`，`ev_3de7165d…1809`） | 已验证 |
| 设置 EQ | `eq_set` | 196 | `[rr]` + `EqCalibrationBean.toCmdByteArray()` 字节（`setEq(rr, eqCalibrationBean, desc)`） | 设置后 `AudioQualityViewModel.commandBean` 收到 `196` 会重新 `getEqCommand()`（213）刷新；具体字段布局由 `EqCalibrationBean` 定义，**待展开** | 部分已验证 |
| 查询自定义 EQ | `custom_eq_query` | 67 | 空（`getCustomEq`） | 响应**待展开**（`EqBean`/`AudioQualityEqState`） | 待展开 |
| 自定义 EQ 设置/开关/重命名/重置 | `custom_eq_set`(68) / `custom_eq_switch`(70) / `custom_eq_name_set`(71) / `custom_eq_reset`(69) | 68/70/71/69 | `CommandManager` 有专用方法（`setSingleCustomEq` 等） | **待展开** | 待展开 |
| 查询音效设置 | `sound_setting_query` | 187 | 空（`querySoundSetting`） | 响应解析入口**待抓包/追踪**（`SoundSettingBean`） | 请求已验证 |
| 设置音效 | `sound_setting_set` | 188 | `[index, config]`（`setSoundSetting(index, config, desc)`） | — | 请求格式已验证 |
| 低音等级查询/设置 | `bass_sound_level_query`(190) / `bass_sound_level_set`(191) | 190/191 | `queryBassSoundLevel`/`setBassSoundLevel` | **待展开** | 待展开 |
| 自适应音效查询/设置 | `sound_adaptive_query`(183) / `sound_adaptive_set`(184) | 183/184 | `querySoundAdaptive`/`setSoundAdaptive` | **待展开** | 待展开 |
| 场景模式 | `game_state_query`(8) / `game_state_set`(9) | 8/9 | 查询空 `AA EC 08 00 00 9E`；设置 `[目标场景 rr]`（1 字节，0=音乐/1=游戏/2=空间音效） | 查询响应 `[rr, supportIndex]`（Lolli Pro 3i `supportIndex=06`，0/1/2=音乐/游戏/空间音效，见 §12）；设置响应 `[新 rr]`；非音乐场景下音效查询 213 回 `FF`（无可用预设）；非音乐场景写 EQ 回异常 `16 00 01 07` | 已验证（2026-12-28 真机抓帧 + REA） |

## 5. 解码（LDAC / LHDC）

| 功能 | 命令 | 编号 | 请求 payload | 响应/说明 | 状态 |
|---|---|---|---|---|---|
| 查询高清解码 | `query_hd_audio_codec` | 145 | 空（`queryHDAudioCodecMode`，仅当 `isCurrentDeviceSupportHdCodec()` 时发） | 响应 `postCodecState(payload)`（`ev_bfc52af6…9f2`）：`payload[0]`=当前解码值；若设备支持 LDAC，`payload[1]`=LDAC 选项；若同时支持 LDAC 与 LHDC，`payload[2]`=LHDC 选项（若仅支持 LHDC，则对应字节为 LHDC 选项）；选项明细由 `CommandParserHelper.getHDAudioCodecOptionsLDAC/LHDC(value)` 给出（**待展开**） | 部分已验证 |
| 设置高清解码 | `set_hd_audio_codec` | 146 | `[index, value]` 或 `[index, value, value2]`（`setLDACAndLHDCState(index, value, value2, desc)`） | **重要**：`ConnectManager.sendData2Device` 对 `commandIndex==146` 且 payload 非空会先走 `beginHdCodecRestart`（A2DP 重启协同）；写入回调失败则 `cancelHdCodecRestartSubmission`（`ev_825f2b0f…b135`） | 请求格式/协同入口已验证 |
| LDAC 开关（旧路径） | `ldac_state_set` | 73 | `[value]`（`setLDAC(value, desc)`） | 查询 `ldac_state_query`(72) | 请求格式已验证 |
| LHDC 开关（旧路径） | `lhdc_sate_set` | 56 | `[value]`（DPP 时 `[2, value]`，`setLHDC(value, isDpp, desc)`） | 查询 `lhdc_state_query`(55)；`DeviceHomeViewModel.commandBean`（`ev_93435335…f59582`）按 appCode `0xEC`(236) 分支处理回复：命令号 `0x91/0x92`(145/146)、`0x73/0x74`(115/116)、`0x81/0x82`(129/130)、`0xC1`(193)、`0xC3`(195)、`0xCC`(204)、`0xD0`(208)、`0xF2`(242) 等（smali 分支未逐条展开） | 请求格式已验证 |
| 手机端音频解码查询 | `phone_audio_decoding_query` | 104 | 空（`queryAudioDecoding`） | 旧路径查询 | 请求已验证 |

> 备注：Lolli Pro 3i 属于新首页（newskin）产品，官方 `AudioQualityViewModel` 使用 145/146；73/56 属旧路径，是否该型号使用以抓包为准。选项值/解码枚举（`AudioQualityCodecState`、`HDCodecAdapter`、`AudioQualityCodecState`/`normalizeCodecValue`）**待展开**。

## 6. 双设备连接（one-to-two）

| 功能 | 命令 | 编号 | 请求 payload | 响应/说明 | 状态 |
|---|---|---|---|---|---|
| 查询双设备连接 | `one_to_two_query` | 124 | 空（`getDoubleDevice`） | 响应见下（`DoubleDeviceConnectAc.m1149createObserver$lambda4` `ev_adaaffa7…625b`） | 已验证 |
| 设置双设备连接 | `one_to_two_set` | 125 | `[index, value]`（`index!=null`）或 `[value]`（`setDoubleDevice(index, value)`） | 同上 | 已验证 |

响应解析（命令 124/125，`payload.length`）：
- 2 字节：`payload[0]=index`，`payload[1]=value`；支持/开启判定：`value == 1` 为支持。
- 1 字节：`payload[0]=value`；`value ∈ {2, 4}` 表示支持。
- `index` 文案映射（仅 UI 提示用）：`0`/`2`/`255`、`1`、`3` 分别对应不同提示字符串（`R.string.double_device_connect_tip*`）；`index==1/3` 切换时提示与高清编解码操作互斥（`R.string.hd_operate_tip`）。**`value` 其它取值语义待抓包确认**。
- 页面 `isTwsOnlineAll()`/`twsDeviceUseCheck()` 检查：TWS 未全部在线时可能禁用（细节待真机核对）。

## 7. 触控设置

| 功能 | 命令 | 编号 | 请求 payload | 响应/说明 | 状态 |
|---|---|---|---|---|---|
| 手势/按键功能查询 | `tap_query` | 240 | `[combineIndex]`（`getControlSettingCommand(combineIndex)`） | 回包 payload `[group, class1, class2?]`：group=combineIndex，class1=顶层动作值（01..09），class2=多选子项位图（仅降噪模式有，其余为 0 或缺省）；官方 `ControlSettingViewModel.updateGroupSelected` 解析 | 已验证（真机抓帧） |
| 手势/按键功能设置 | `tap_set` | 241 | 顶层 `[combineIndex, childValue]`；降噪子项 `[combineIndex, 0x07, mask]`（`setControlSettingCommand(combineIndex, parentValues, childValue, desc)`） | 顶层普通动作回包 2 字节 `[group, class1]`；降噪模式回包 3 字节 `[group, 07, mask]` 并伴随设备 `240` 上报 | 已验证（真机抓帧） |
| 触控灵敏度查询 | `tap_sensitivity_query` | 253 | 空（`getTapSetting`） | 响应：`payload[0]=funIndex`、`payload[1]=funValue`、`payload[2]`（可选）=`sport`（`TapSensitivityViewModel.notifyFromCmd` `ev_41c6b161…c891`） | 已验证 |
| 触控灵敏度设置 | `tap_sensitivity_set` | 254 | `[index, value]` 或 `[index, value, byteSport]`（`setTapSetting(index, value, byteSport, desc)`） | 设备回 `254` 后 ViewModel 自动再查 `253`（`notifyFromCmd`） | 已验证 |

灵敏度 `funIndex → funValue` 合法范围（`TapSensitivityViewModel.generateTapSensitivityBean` `ev_9d31e361…dde1`）：

| funIndex | 范围 |
|---|---|
| 1 | 0..31 |
| 2 | 0..15 |
| 3 | 0..2 |
| 4 | 0..15 |
| 5 | 1..10 |

> 备注：具体某个 `funIndex` 对应「左/右耳单击、双击、长按、滑动」等哪项手势，以及各手势的功能枚举（播放/暂停、切歌、音量、ANC 切换…），由设备侧能力/映射数据决定（官方 `TapSettingAc`、`TapSettingViewModel.getDescByD8`、`D8Bean`），**待抓包与能力样本确认**（任务 10.1/10.2 前必须确认）。

## 8. 其它相关命令（同一链路上可能出现）

| 命令 | 编号 | 说明 |
|---|---|---|
| D8 回复后触发的状态刷新 | 216 → 242/208/192/251 等 | `ConnectManager.dispatchReceivedCommand`：收到 216 时清 F2 缓存并 `setD8Bean` |
| 配对/连接类（`connect_bluetooth_by_mac` 174、`disconnect_bluetooth_by_mac` 175 等） | — | v1 范围外，除非双设备/查找需要 |

## 9. 待 1.3 抓包/后续展开清单

1. 响应布局：208 / 242 / 192 / 251 / 204 / 92 / 187 / 240 / 67 / 145 选项枚举 / `D8Bean` 字段。
2. 5 档降噪 → 具体命令与字节值（193 的 `ancIndex/ancValue/ancProgress` 或 131 的 `[mode]`）。
3. LDAC/LHDC 在 Lolli Pro 3i 上实际走 145/146 还是 72/73/55/56，以及 146 的 `index/value/value2` 取值。
4. `setEq`/`EqCalibrationBean` 字节布局、自定义 EQ 命令（68/69/70/71）与音效设置（187/188）取值。
5. 触控 `funIndex` 与手势名称/功能项的完整映射（设备返回数据优先）。
6. 双设备 `value` 取值语义与 TWS 在线前提。

## 10. 真机实测结果（2026-12-27，Lolli Pro 3i / 官方 App 8.5.7 / SPP 通道明文帧）

> 证据：官方 App logcat `BTConnect ----` 的 `spp 发送数据/收到数据 rawData`，以及 `docs/captures/` 中归档的抓包/日志文件；复现步骤见 `docs/verification-1.3.md`。所有帧均为 `AA EC …` / `BB EC …`，校验=和低 8 位（已逐条核算）。

### 信封与握手确认
- 连接建立后先发 D8 查询：`AA EC D8 00 00 6E` → 收到 `BB EC D8 00 1B C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02 0A`（payload 27 字节，与 1.4 探针实测回包逐字节一致）。官方流程以此验证 D8 成功（`按MAC重建SPP并验证D8成功`）。
- 版本查询 `version_query`(198/0xC6)：`AA EC C6 00 00 5C` → `BB EC C6 00 03 01 01 01 73`（固件 1.1.1）。
- 状态查询 `device_state_query`(242/0xF2)：`AA EC F2 00 00 88` → `BB EC F2 00 06 03 64 64 00 03 11 7E`。解析：`payload[1]=0x64` 左耳 100%，`payload[2]=0x64` 右耳 100%（后续一次为 99%），`payload[3]=0x00` 充电盒离线；`payload[0]=0x03`、`payload[4]=0x03`、`payload[5]=0x11` 语义待确认。
- `a2dp_query`(195/0xC3)：`AA EC C3 00 00 59` → `BB EC C3 00 01 03 6E`（payload [03]，语义待确认）。
- `game_state_query`(8)：`AA EC 08 00 00 9E` → `BB EC 08 00 02 00 06 B7`（payload [00, 06]）。
- 「深度降噪」在未佩戴时被设备拒绝：发送 `AA EC C1 00 02 22 01 7C` → 收到 `BB EC 16 00 01 06 C4`（命令 0x16=22 `device_exception`，payload `06`），App 弹「请将耳机的左右耳放入您的双耳」。此异常仅在未佩戴时设置深度降噪(0x01)时出现，其余档位正常。

### 降噪 5 档（命令 193/0xC1 + payload `[0x22, mode]`；状态上报/查询 204/0xCC payload `[0x22, mode]`）
| 档位 | mode | 实测 TX（整帧） | 实测应答/状态 |
|---|---|---|---|
| 深度降噪 | 0x01 | `AA EC C1 00 02 22 01 7C` | 未佩戴：`BB EC 16 00 01 06 C4`（exception 06） |
| 舒适降噪 | 0x02 | `AA EC C1 00 02 22 02 7D` | `BB EC C1 00 02 22 02 8E` → `BB EC CC 00 02 22 02 99` |
| 防风噪 | 0x03 | `AA EC C1 00 02 22 03 7E` | `BB EC C1 00 02 22 03 8F` → `BB EC CC 00 02 22 03 9A` |
| 环境声 | 0x04 | `AA EC C1 00 02 22 04 7F` | `BB EC C1 00 02 22 04 90` → `BB EC CC 00 02 22 04 9B` |
| 降噪关 | 0x05 | `AA EC C1 00 02 22 05 80` | `BB EC C1 00 02 22 05 91` → `BB EC CC 00 02 22 05 9C` |
- 查询降噪状态 `AA EC CC 00 00 62` → `BB EC CC 00 02 22 04 9B`（当前 0x04=环境声）。重连后由设备重新上报，**以设备上报为准**。
- 结论：Lolli Pro 3i 走 `anc_set`(193) 两字节 `[0x22, mode]`，未使用 `denoise_mode_set`(131)。

### 音效 / EQ
- 切到「低音增强」：`AA EC C4 00 01 01 5C` → `BB EC C4 00 01 01 6D`，随后 App 自动 `AA EC D5 00 00 6B`（eq_query 213）→ `BB EC D5 00 01 01 7E`（当前 EQ 索引=1）。
- 切到「经典」：`AA EC C4 00 01 00 5B` → `BB EC C4 00 01 01 6D`，再查 `BB EC D5 00 01 00 7D`（当前索引=0）。
- 结论：`eq_set`(196) payload=`[eqIndex]`（实测 0=经典、1=低音增强；2=清晰人声、3=高音增强 推断未逐一验证）；应答 payload 固定 `[01]`（不回显索引）；设置后设备 push `eq_query` 由 App 回查确认当前索引。未观察到 188/187、67–71、190/191 的调用（Lolli Pro 3i 首页只暴露 4 个预设音效）。

### 解码（LDAC）
- 查询 `AA EC 91 00 00 27`（145/0x91）→ `BB EC 91 00 02 0C 00 46`（初始 `[0C, 00]`，关闭 LDAC，系统 A2DP 为 SBC）。
- 选「44.1/48kHz采样率」并保存（UI 提示「产品即将重连APP」→ 确定）：`AA EC 92 00 02 0C 01 37` → `BB EC 92 00 02 0C 01 48`；App 重连后系统 A2DP `mCodecConfig` 变为 `LDAC / 48000Hz / 32bit`，再次查询 145 返回 `BB EC 91 00 02 0C 01 47`。
- 选「关闭LDAC」并保存：`AA EC 92 00 02 0C 00 36` → `BB EC 92 00 02 0C 00 47`；重连后系统 A2DP 回到 `SBC / 44100Hz`。
- 结论：Lolli Pro 3i 的 146/0x92 payload=`[0x0C, value]`，value：`00`=关闭 LDAC（SBC）、`01`=LDAC 44.1/48kHz（手机实际协商 48kHz/32bit）；`02`=96kHz（按 UI 第三项推断，未验证）。保存后耳机/App 重连（A2DP 以 LDAC 重新协商），需等重连完成后再读状态。**该型号官方页只提供 LDAC 三选项，没有 LHDC 选项**。

### 触控（操控设置）
- 进入页面先发 `AA EC C6 00 00 5C`(198)、`AA EC CC 00 00 62`(204)；查询手势配置用 240/0xF0：`AA EC F0 00 01 01 88`（index=1）→ `BB EC F0 00 03 04 04 00 A2`；`AA EC F0 00 01 04 8B`（index=4）→ `BB EC F0 00 03 09 07 19 C3`（payload 字段含义待进一步确认）。
- 左耳「轻触2下」原为「场景模式」。改为「降噪模式」：`AA EC F1 00 02 01 07 91` → `BB EC F1 00 03 01 07 19 BC`（弹出降噪子项：深度降噪/舒适降噪/防风噪/环境声 可选）；恢复为「场景模式」：`AA EC F1 00 02 01 08 92` → `BB EC F1 00 02 01 08 A3`。
- 结论：`tap_set`(241/0xF1) payload=`[combineIndex, …parentValues, childValue]`；左耳双击组合索引实测 `01`，选项值实测 `07`=降噪模式、`08`=场景模式；可见选项：无功能、播放/暂停、上一曲、下一曲、音量加、音量减、降噪模式、场景模式、唤醒手机语音助手；手势组有 轻触2下 / 轻触3下 / 长按（左/右耳可切换）。带子项的选项（如降噪模式）选中后回传 3 字节应答并展开子选项，子项写入的 parentValues 布局待补测。

### 双设备连接（疑似不支持，待探针确认）
- 官方 App 对 Lolli Pro 3i 的设置页没有「双设备连接」入口；整轮 logcat 中**没有**任何 124/125（0x7C/0x7D）的收发记录。判断：官方能力数据（D8）未向该型号开放双设备连接，或需其他入口触发。1.4 探针与纯耳机 App 实测：124 查询 3 秒内均无任何响应（超时），确认该型号当前固件不支持双设备连接，App 中隐藏入口/开关。

### 其它观察
- 设置页完整列表（Lolli Pro 3i）：用户手册、操控设置、高清音频编解码、佩戴检测、找回耳机、提示音、定时关机、耳机关机、蓝牙设置（断开蓝牙/重新配对）、恢复出厂设置、查验真伪；无 EQ 细化页、无空间音效入口、无双设备入口。
- 首页三页：第 1 页降噪 5 档、第 2 页音效 4 预设（经典/低音增强/清晰人声/高音增强）、第 3 页场景模式（音乐/游戏/空间音效）。

## 11. 触控映射实测（2026-12-28，官方 App「操控设置」抓包）
- 命令 240（查询）/241（设置）payload 首字节为 combineIndex；测量方法：官方 App 逐项点击选项并抓 AA EC F1 帧。
- combineIndex（左/右耳 × 手势）：
  | 手势 | 左耳 | 右耳 |
  |---|---|---|
  | 轻触2下 | 01 | 02 |
  | 轻触3下 | 03 | 04 |
  | 长按 | 08 | 09 |
- 选项值 childValue（241 第二字节，共 9 项）：01=无功能、02=播放/暂停、03=上一曲、04=下一曲、05=音量加、06=音量减、07=降噪模式、08=场景模式、09=唤醒手机语音助手。
- 实测帧示例：左耳双击无功能 AA EC F1 00 02 01 01 8B；左耳双击场景模式 AA EC F1 00 02 01 08 92；左耳长按无功能 AA EC F1 00 02 08 01 92；右耳长按无功能 AA EC F1 00 02 09 01 93。
- 降噪子项（2026-12-28 晚补充抓帧，官方 App 8.5.7 + 真机）：
  - 240 查询回包固定 3 字节 `[group, class1, class2]`：`AA EC F0 00 01 02 89`（index=2）→ `BB EC F0 00 03 02 01 00 9D`（右耳双击=无功能，class2=00）；index=4 → `04 01 00`；index=9 → `09 01 00`。
  - 顶层选降噪模式 241 `[ci, 07]` → 回包 3 字节 `[ci, 07, mask]`；mask 为 5 位位图，bit0..bit4 依次对应 **深度降噪 / 舒适降噪 / 防风噪 / 环境声 / 降噪关**（与官方「操控设置」子项顺序及勾选状态一一对应）。例：`0x13`=深度降噪+舒适降噪+降噪关（3 项）。
  - 子项写入 241 `[ci, 07, newMask]` 实测：取消降噪关 `AA EC F1 00 03 01 07 03 95` → `BB EC F1 00 03 01 07 03 A6` + `BB EC F0 00 03 01 07 03 A5`；勾选降噪关 `... 01 07 13 A5` → `BB EC F1 00 03 01 07 13 B6` + `BB EC F0 00 03 01 07 13 B5`；取消舒适降噪 `... 01 07 11 A3` → 回显 `01 07 11`。
  - 数量约束（官方客户端 `ControlHelper.checkMultiSelected` + CSBean `min/maxSelectCount`）：**只能选择 2~3 项**。点第 4 项或从 2 项继续取消时官方 App 仅弹 Toast「只能选择2~3项」且**不下发** 241（实测无 SPP 帧）。
  - 场景模式（08）无子项：241 `AA EC F1 00 02 02 08 93` → 2 字节回包 `BB EC F1 00 02 02 08 A4`，官方界面不展开子菜单。
  - 还原：右耳双击恢复无功能 `AA EC F1 00 02 02 01 8C` → `BB EC F1 00 02 02 01 9D`；左耳双击恢复 `mask=0x13`。
- 本 App 实现：`TouchModels.kt`（`TouchSetting(action, subMask)`、`AncTouchOption` 5 项位序、`TouchMap` 的 240 反查/位图切换/数量校验/子项黄金帧）+ `LolliCommands.parseTapState` / `tapSetAncSub` + `AppViewModel`（`refreshAll` 查询 6 个 combineIndex 的 240 回填 `_touchValues`；断连/重连清空并重查；`selectTouch` 顶层写入按回包记录；`toggleTouchAncSub` 校验后下发 `[ci,07,mask]` 并以回显更新）+ `TouchEditScreen`（降噪模式展开子项面板、多选 chip、已选 n/5）。
- **限制解除（按用户要求）**：最初按官方客户端规则限制 2~3 项；随后按用户要求解除为 1~5 项均可自由勾选（含全选 `mask=0x1F`，写帧 `AA EC F1 00 03 01 07 1F B1`），仅拦截取消最后一项（提示「至少选择 1 项」）。**固件实测接受并持久化全选 `0x1F`**（2026-12-29 真机：依次勾选至 5/5，杀进程重启后 240 回读仍为 5 项全选；固件本身不限制 3 项，官方 2~3 只是客户端规则；见 `docs/verification-c1-console-ui.md` §10.4）。

## 12. 场景模式与音效联动实测（2026-12-28，官方 App 8.5.7 抓帧 + 真机）

- 静态依据（REA/JADX）：`SceneViewModel.commandBean` 处理命令 8 回包 `[rr, supportIndex]`，调用 `CommandParserHelper.getSceneModeBean(supportIndex, rr)`；`case 6` 返回 3 个场景：`rr=0` 音乐（`setting_cs_music`，`SceneType.MUSIC`）、`rr=1` 游戏（`setting_cs_game`，`SceneType.GAME`）、`rr=2` 空间音效（`setting_cs_spatial_audio_2`，`SceneType.SPACE`）。`device_exception_7` 文案为「当前场景模式已是最佳EQ设置，不建议再自行调整。」。
- 查询：`AA EC 08 00 00 9E` → `BB EC 08 00 02 00 06 B7`（payload `[rr=00, supportIndex=06]` → 音乐）。
- 切到「游戏」：`AA EC 09 00 01 01 A1` → `BB EC 09 00 01 01 B2`；随后官方回查 `AA EC 08 00 00 9E`；音效查询 `AA EC D5 00 00 6B` → `BB EC D5 00 01 FF 7C`（`payload[0]=FF` 表示当前场景无可用预设）。
- 切到「空间音效」：`AA EC 09 00 01 02 A2` → `BB EC 09 00 01 02 B3`；音效查询同样回 `FF`。
- 切回「音乐」：`AA EC 09 00 01 00 A0` → `BB EC 09 00 01 00 B1`；音效查询 `AA EC D5 00 00 6B` → `BB EC D5 00 01 00 7D`（经典，索引 0 恢复）。
- 非音乐场景点音效（游戏场景点低音增强）：`AA EC C4 00 01 01 5C` → `BB EC 16 00 01 07 C5`（异常 07）；官方 App 弹窗显示「提示 / 当前场景模式已是最佳EQ设置，不建议再自行调整。/ 确定」。
- 结论：命令 9 请求 payload 为 **1 字节目标场景 rr**（不是 `[当前rr, 目标rr]`）；回包 payload 为 1 字节新 rr；查询以命令 8 为准。本 App 实现：`LolliCommands.setScene(target)`、`gameStateQuery()`、`parseGameState`（0..2 → `SceneMode`）、`parseSceneRr`、`isEqUnavailable`（单字节 `FF` → 快照 `eq=null`）、`deviceExceptionMessage(0x07)` 返回官方文案；`AppViewModel.selectScene` 发送命令 9 → 回读命令 8 → 成功后再查 213 刷新音效；界面仅「音乐」场景允许点音效，其余已知场景置灰、不显示选中项、提示「当前 不可用」并展示同一官方文案（详见 `docs/verification-c1-console-ui.md` §7）。
