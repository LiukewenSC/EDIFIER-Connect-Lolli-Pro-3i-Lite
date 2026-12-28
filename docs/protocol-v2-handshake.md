# Protocol v2 握手与帧格式规格（EDIFIER Connect 8.5.7 → Lolli Pro 3i）

> 来源：`EDIFIER Connect_8.5.7.apk`（sha256 `fac77091…3779`）静态反编译（REA/JADX）。未执行 APK，未验签。
> 目标设备记录来自随包产品库 `assets/products_release.json`（AES 解密后）：`Lolli Pro 3i`，`protocol-version=2`、`encryption-method=0`、TWS。
> 每条结论后标注证据（Evidence ID 或类/方法名）。标注「待真机确认」的条目由任务 1.3 抓包核对。

## 1. 设备侧常量

| 项 | 值 | 来源 |
|---|---|---|
| 产品名 | `Lolli Pro 3i` | 产品库 `id=467` |
| 扫描 UUID | `00003401-0000-1000-8000-00805f9b34fb` → uuid16 `0x3401` → 字节 `[0x34, 0x01]` | 产品库 + `AesManager.m4571startAuthorization$lambda11`（正则 `0000([0-9a-f]{4})-0000-1000-8000-00805f9b34fb` 取 group 1 解析为 16-bit，高字节在前）`ev_a2effd66…e9c` |
| GATT 服务 | `48093401-1a48-11e9-ab14-d663bd873d93` | 产品库 `ProductServiceUuid` |
| 读/通知特征 | `48090001-1a48-11e9-ab14-d663bd873d93` | 产品库 `ProductReadUuid` |
| 写特征 | `48090002-1a48-11e9-ab14-d663bd873d93` | 产品库 `ProductWriteUuid` |
| 协议版本 / 加密方式 | `2` / `0`（不走旧 XOR `Encryption10/31`） | 产品库 `Note` → `BLEManager.switchConnectMethod` 写入 `CommandManager.bleVersion/encryption` |
| 128-bit 保留字 `RESERVED_WORD` | hex `ED 20 15 04 16 16 39 88 20 17 06 27 13 14 99 ED` | `AesCrypto.<clinit>` `fill-array-data`（`-0x13,0x20,0x15,0x04,0x16,0x16,0x39,-0x78,0x20,0x17,0x06,0x27,0x13,0x14,-0x67,-0x13`） |

`AesConfig`（`AesManager.startAuthorization` `ev_...`，经 `new AesConfig(id, 10000L, 3000L, 65519)`）：
- `authorizationTimeoutMs = 10000`
- `writeTimeoutMs = 3000`
- `maxPlainBytes = 65519`

## 2. 帧封装

`AesManager.packFrame(prefix, payload)`（`ev_...`，方法 `packFrame`/`checksum`）：

```
frame = prefix ‖ u16be(len(payload)) ‖ payload ‖ checksum8
checksum8 = (sum of all preceding bytes) & 0xFF
```

- **App → 设备（握手帧）**：`prefix = AA ED 24`（`handshakeFrame`：`packFrame(new byte[]{-86,-19,36}, payload)`）。即 `AA ED 24 HL LL <payload…> CS`。
- **App → 设备（业务帧，握手完成前构建的原始帧）**：`CommandBean.<init>`（bleVersion>1，`ev_7136174e…6cdf`）：
  ```
  AA  appCode  commandIndex  HL  LL  payload…  CS
  ```
  `header=0xAA`；`len = payload.length`；`checksum = addCRC()` = 全部字节累加低 8 位（`CommandManager.addCRC`，`ev_550817cb…d337`）。
- **设备 → App**：`AesManager.receive`（`ev_0dcbae6c…8df6`）在字节流中按 `0xBB` 或 `0xCC` 起始标记逐字节同步：
  - 帧总长 = `6 + u16be(frame[3..4])`（3 字节前缀 + 2 字节长度 + payload + 1 字节校验）；
  - 校验 = 前面所有字节累加低 8 位；校验不过的帧丢弃（`frame_dropped reason=invalid_crc`）；
  - 握手帧格式：`BB ED 24 00 21 02 <32 字节密文> CS`（总长 39，`receive` 判定 `length==39 && frame[5]==2`）；即设备侧回包头部为 `0xBB`，`appCode=0xED`、`commandIndex=0x24` 与握手前缀对应。
  - 业务回包：`BB` 或 `CC` 开头，后接 `appCode`、`commandIndex`、长度、密文 payload、校验和。`0xBB`/`0xCC` 的精确语义差异**待真机确认**（代码中两者都被接受，仅 `0xBB` 在未就绪时允许握手帧通过）。

## 3. 会话密钥/IV 派生（AesCrypto）

`AesCrypto.<init>(nameBytes, searchIdBytes, random16)` + `hashParts`（`AesCrypto.hashParts` 反编译；`<init>` 反编译）：

```
H(x)               = SHA-1(x)
hashParts(x1..xn)  = H( H(x1) ‖ H(x2) ‖ … ‖ H(xn) )        // n=2 或 3

name  = UTF-8("Lolli Pro 3i")     // 1..64 字节，且必须能 UTF-8 往返
sid   = [0x34, 0x01]              // uuid16 高字节在前
rnd   = 16 字节 SecureRandom      // 每次握手新生成

T0 = hashParts(name, sid, RESERVED_WORD)     // 20 字节
A  = T0[0..16)                               // 16 字节
B  = T0[16..20)                              // 4 字节
T1 = hashParts(A, rnd)                       // 20 字节
C  = T1[16..20)                              // 4 字节
T2 = hashParts(B, C)                         // 20 字节

key = T1[0..16)     // AES-128 密钥
iv  = T2[0..16)     // CBC IV
```

`AesCrypto.transform`：`Cipher.getInstance("AES/CBC/PKCS5Padding")`，`SecretKeySpec(key,"AES")`，`IvParameterSpec(iv)`。

## 4. 握手状态机（AesClient）

状态：`NEW → PREPARING → AUTHORIZING → SENDING_RESULT → READY`（失败进入 `FAILED/CLOSED`）。证据：`AesClient.start/finishStart/handleEncryptedRandom/verifyEncryptedRandom/sendConfirmation/finishConfirmation/waitForRandomResponse`。

```
App                                              Device
 |  (ready 后) new AesConfig(id,10000,3000,65519)  |
 |-- EDFAesSDK 等价初始化（新 App 不需要包名白名单，独立实现）--|
 |  AesClient.start(): state=PREPARING, 启动 authorizationTimer(10s)
 |  writer.onStartRequested -> AesManager 构造 (name, sid=[0x34,0x01])
 |  finishStart(name, sid):
 |     rnd = 16 random; crypto = AesCrypto(name, sid, rnd)
 |     state=AUTHORIZING; writer.writeRandomNumber(rnd)
 |-- 握手帧 AA ED 24 00 11 01 <rnd:16> <sum> -------------->|
 |                                                         | 计算相同 key/iv
 |<-- 握手帧 BB ED 24 00 21 02 <AES-CBC(rnd):32> <sum> ----|
 |  receive: handleEncryptedRandom(32B 密文)
 |     decrypt -> 16B == rnd ? verified=true : false
 |     state=SENDING_RESULT; sendConfirmation()
 |-- 握手帧 AA ED 24 00 02 03 <verified:01> <sum> -------->|
 |     write 回调成功且 verified==true -> state=READY
 |     -> AesListener.onReady -> ConnectManager.onAesReady + ConnectSuccess
```

要点：
- 步骤 1 的 payload = `[0x01] ‖ rnd16`（`AesManager$startAuthorization$1$writer$1.writeRandomNumber`：`sendHandshake(id, transport, [1]+randomNumber, ...)`）。
- 步骤 2 由 `AesManager.receive` 路由：`frame[0]==0xBB && frame[1]==0xED && frame[2]==0x24` 且未就绪时，要求总长 39、`frame[5]==2`，把 `frame[6 .. len-1)` 的 32 字节密文交给 `AesClient.handleEncryptedRandom`。
- 步骤 3 payload = `[0x03, verified?0x01:0x00]`（`AesManager…writeConfirmation`）；`completion.complete(z && verified)`，`finishConfirmation` 再要求 `z == (authorizationFailure==null)`，否则 `CONFIRMATION_MISMATCH` 失败。
- 失败路径（`AesError.Code`）：`BUSY/TERMINATED/NOT_READY/INVALID_ARGUMENT/INVALID_HANDSHAKE_PARAMETERS/CRYPTO_FAILED/WRITE_TIMEOUT/AUTHENTICATION_FAILED/CONFIRMATION_MISMATCH/WRITE_FAILED`；超时：authorization 10s、random 响应 `RANDOM_RESPONSE_TIMEOUT_NANOS`（常量值待查）、write 3s。
- **BLE GATT 就绪门控**：`AesManager.prepareAuthorization`（`ev_...`）对 BLE 设置 `pendingBleAuthorization` 并 `postDelayed(3000ms)` 调 `onBleGattReady(transport,false,id)`；若在此之前通知就绪回调 `onBleGattReady(transport,true,id)` 则 `startAuthorization(id, transport, BLE, protocol)`，其中 `protocol != 2` 直接失败（`startAuthorization`：`if (protocol != 2 || appContext == null) failAesConnection`）。超时未就绪记 `authorization_failed reason=gatt_notification_failed`。
- 握手成功回调：`AesListener.onReady` → `AesManager$startAuthorization$1$listener$1.m4572onReady$lambda1`（`ev_...`）→ `ConnectManager.getOnAesReady()?.invoke()` + `deviceStatusChangeListener(ConnectionStatusCode.ConnectSuccess, type)`。
- `AesManager` 还调用 `transport.setEncryptionByte(EncryptionCode.Aes.getKey())`（transport 侧标记，含义见 `CommandManager` 枚举）。

## 5. 会话建立后的业务帧加密

- **发送**：`ConnectManager.sendData2Device(CommandBean)`（`ev_825f2b0f…b135`）要求 `aesManager.canSend(baseManager)` 且 `aesManager.prepareSend(command) != null`，否则**不发送**；`prepareSend` → `processFrame(raw, true)` → `transformFrame(client, frame, encrypt=true)`（`AesManager.transformFrame`，`ev_...`）：
  - 取 `payload = frame[5 .. len-1)`（去掉校验字节），`AES-CBC(encrypt)`：`ciphertext = AES_CBC_PKCS5(payload)`；
  - `packFrame(frame[0..3) /* AA appCode cmdIdx */, ciphertext)` → `AA appCode cmdIdx ct_len_hi ct_len_lo ct… CS`。
- **接收**：`AesManager.receive` 收齐帧后（就绪状态）：若 `isHandshake(frame)`（`frame[1]==0xED && frame[2]==0x24`）进入握手分支；否则 `canReceive()` 时 `transformFrame(client, frame, encrypt=false)` 解密 payload，再 `parseBusinessFrame(decrypted)`（`ev_...`）：
  - `header=frame[0]`、`appCode=frame[1]`、`commandIndex=frame[2]`、`length=u16be(frame[3..4])`、`payload=frame[5..last)`、`crc=last`。
- 明文长度上限 `maxPlainBytes=65519`；解密端要求密文长度为 16 的倍数且 ≤ `((65519/16)+1)*16 = 65520`（`AesClient.decrypt`）。
- `frame_dropped`、`handshake_frame_dropped` 日志用于排障。

## 6. 待真机确认（任务 1.3/1.4）

1. 设备握手应答的 `0xBB` 头部、`appCode=0xED`、`commandIndex=0x24` 是否与代码推断一致，步骤 3 之后设备是否有额外确认帧（当前代码写入成功即 `READY`，未等待设备确认）。
2. 业务回包头部 `0xBB` 与 `0xCC` 的用途区分（应答 vs 主动上报）以及 `appCode` 是否回显 `0x00`。
3. 业务请求在严格 `canSend` 约束下的实际发包时序（是否每条都等待回包，还是并发队列）。
4. BLE 侧单帧分包/MTU、通知分包与粘包行为（`BLEManager.submitCommand`/`subPackageOfNew`）。

## 7. 真机实测结果（2026-12-27，OnePlus NE2210 / Android 16 / 官方 App 8.5.7）

> 证据：官方 App 的 `logcat`（`BTConnect ----` 标签打印了每条 SPP 收发的 `rawData`）与 18:12–18:22 期间的 HCI snoop/bugreport（见 `docs/captures/`）。以下为与上文静态推断不一致或新增的事实：

1. **实际传输是 SPP（经典蓝牙 RFCOMM），不是 BLE GATT**。日志：`transport_connecting transport=SPP`、`spp_record_protocol source=product_note encryption=0x0 aesHistoryChecked=false`、`transport_connected transport=SPP protocol=2 encryption=0x0 aes=false ready=true`；Porch 流程走「历史成功路径优先回连 type=SPP」，RFCOMM UUID = `edf00000-edfe-dfed-fedf-edfedfedfedf`（即产品库的 `ProductSPPUuid`）。连接建立前 App 只做了一次 BLE 扫描（`startScan`/`stopScan`）用于识别设备 MAC，之后未建立 BLE GATT 连接。
2. **Lolli Pro 3i 在 SPP 上不发生 AES 握手**：`aes=false`，业务帧明文收发（见 `docs/lolli-pro-3i-commands.md` 实测样本）。第 3–5 节的 AES/CBC 握手与加密帧属于 BLE/`protocol==2` 的 AES 路径，在本机这条 SPP 路径上**未被使用**；"握手"体现为连接后立即发 D8 查询并校验回包（`按MAC重建SPP并验证D8成功`）。
3. **请求 `appCode` 实测为 `0xEC`（236），不是 0**：所有 Lolli Pro 3i 请求帧为 `AA EC <cmdIdx> <lenHi> <lenLo> <payload…> <sum>`，如 D8 查询 `AA EC D8 00 00 6E`。此前按 `CommandBean` 构造参数推断为 0 是误读（6 参构造的第 4 参并非最终 appCode，官方在发送前设置为 0xEC）。
4. **设备回包**统一为 `BB EC <cmdIdx> <len…> <payload…> <sum>`（实测全部 `BB` 开头，`appCode=0xEC`）；`0xCC` 头部在本轮未观察到（`receive` 仍接受两种）。
5. **校验**= 前面所有字节累加取低 8 位（`AA+EC+D8=0x16E → 0x6E`、回包 `BB+EC+D8+00+1B+…=…0A` 均吻合）。
6. **连接时序（实测）**：
   ```
   App 启动/回连: BLE 扫描识别 -> Porch:
     SDK_INIT -> PRODUCT_DETECTION(catalogId=467) -> PERMISSION
     -> BLE_MATCHING: "历史成功路径优先回连 type=SPP" -> RFCOMM connect (UUID edf00000-…)
     -> 立即 TX: AA EC D8 00 00 6E ; RX: BB EC D8 00 1B <27B payload> 0A
     -> PRODUCT_CONNECTION -> DEVICE_INFORMATION
     -> version_query(0xC6) / game_state_query(0x08) / device_state_query(0xF2) / eq_query(0xD5)
        / anc_query(0xCC) / a2dp_query(0xC3) 等状态查询
   ```
7. **Android 16 / OxygenOS 的 HCI snoop**：开发者选项里「启用蓝牙 HCI 信息收集日志」需选「已启用」（Full）；`sSnoopLogSettingAtEnable = FULL`。adb 无法直接设置该开关（`settings put` 不被采纳、user build 不能 `setprop persist.bluetooth.btsnooplogmode`），必须 UI 手动切换后重启蓝牙。bugreport 内未见 `btsnoop_hci.log`（详见 `docs/captures/` 的归档说明与 `docs/verification-1.3.md`）。
