# device-connection Specification

## Purpose

发现已配对的 EDIFIER Lolli Pro 3i，通过经典蓝牙 SPP（RFCOMM）建立连接并用 D8 校验就绪，之后以 protocol v2 明文帧读写耳机功能。

## Requirements

### Requirement: 选择已配对的目标耳机
应用 SHALL 只把已配对的 Lolli Pro 3i（设备名含 `Lolli Pro 3i`，或用户在已配对列表中明确选择的目标）作为可连接设备；若系统蓝牙中不存在已配对的 Lolli Pro 3i，应用 MUST 提示用户先在系统蓝牙中完成配对与连接，且不自行发起扫描/配对。

#### Scenario: 找到已配对的目标耳机
- **WHEN** 应用启动或用户触发连接，且系统已配对设备中存在 Lolli Pro 3i
- **THEN** 应用展示该已配对设备并允许用户发起连接

#### Scenario: 没有已配对的目标耳机
- **WHEN** 系统已配对设备中没有 Lolli Pro 3i
- **THEN** 应用提示「请先在系统蓝牙中配对并连接 Lolli Pro 3i」，不尝试扫描或配对

### Requirement: 通过 SPP 建立连接
应用 SHALL 使用 RFCOMM 服务 UUID `edf00000-edfe-dfed-fedf-edfedfedfedf` 连接到所选已配对耳机的 SPP 通道，并在 10 秒内完成或报告失败。

#### Scenario: SPP 连接成功
- **GIVEN** 蓝牙已开启、已获得蓝牙连接权限，且 Lolli Pro 3i 已在系统层配对
- **WHEN** 用户触发连接
- **THEN** 应用建立到 `edf00000-edfe-dfed-fedf-edfedfedfedf` 的 RFCOMM 连接并进入 D8 校验阶段

#### Scenario: 连接失败或超时
- **WHEN** RFCOMM 连接被拒绝、失败或 10 秒超时
- **THEN** 应用进入「连接失败」状态，向用户说明原因并提供重试入口

### Requirement: D8 校验作为就绪门控
连接建立后，应用 SHALL 发送 D8 查询（`AA EC D8 00 00 6E`）并校验收到 27 字节的 `BB EC D8` 回包后才进入「就绪」状态；未就绪前 MUST NOT 发送任何业务命令。

#### Scenario: D8 校验成功
- **GIVEN** SPP 连接已建立
- **WHEN** 应用发送 D8 查询并收到合法的 `BB EC D8` 回包
- **THEN** 应用将连接状态置为就绪，允许发送业务命令

#### Scenario: D8 校验失败或超时
- **WHEN** 3 秒内未收到合法 D8 回包，或回包长度/校验/命令号不符
- **THEN** 应用关闭连接、报告「与耳机握手失败」并允许重试

### Requirement: protocol v2 明文帧编解码
应用 SHALL 按 protocol v2 明文帧与耳机通信：请求帧为 `AA EC cmd lenHi lenLo payload… sum`，回包为 `BB EC cmd lenHi lenLo payload… sum`，校验为所有前置字节累加的低 8 位；校验失败或长度不完整的帧 MUST 被丢弃。

#### Scenario: 发送请求并解析回包
- **GIVEN** 会话已就绪
- **WHEN** 应用发送请求帧并收到校验正确的 `BB EC` 回包帧
- **THEN** 应用按命令号匹配请求，并把 payload 交给对应功能解析

#### Scenario: 收到损坏帧
- **WHEN** 收到的帧校验和不匹配或长度不足
- **THEN** 应用丢弃该帧，不将其当作有效响应

### Requirement: 请求超时与设备异常
应用 SHALL 为每条业务命令等待按命令号匹配的回包（默认 3 秒超时），并识别设备异常回包（命令号 `0x16` `device_exception`）。

#### Scenario: 设备异常回包
- **WHEN** 设备返回 `BB EC 16 00 01 06 C4` 这类异常帧
- **THEN** 应用结束对应命令的等待，向用户显示可读提示（如「请将耳机放入双耳」），并保持该功能原状态

#### Scenario: 命令超时
- **WHEN** 3 秒内没有收到匹配命令号的回包
- **THEN** 应用按该功能约定回滚/提示失败，且不影响后续命令发送

### Requirement: 断连与重连
应用 SHALL 在 SPP 连接断开时清理会话与未完成请求，标记设备为未连接，并支持重新连接；重连后 MUST 重新执行 D8 校验。

#### Scenario: 连接意外断开
- **GIVEN** 应用处于就绪状态
- **WHEN** SPP 连接断开
- **THEN** 应用清理会话、停止等待中的命令，并提示已断开连接

#### Scenario: 重新连接
- **WHEN** 用户在断开后触发重连
- **THEN** 应用重新建立 SPP 连接并重新完成 D8 校验后才恢复业务命令

### Requirement: 应用进入时自动连接
应用进入（冷启动打开、尚无会话）时 SHALL 自动对已配对的 Lolli Pro 3i 发起一次 SPP 连接并完成 D8 校验；该自动尝试 MUST 仅在进入时执行一次，从后台回到前台 MUST NOT 重复触发；自动连接未成功时 SHALL 保持未就绪状态并交由连接落地页提供手动重试入口，且 MUST NOT 自行循环重试或调用扫描 / 配对 API。

#### Scenario: 进入时自动连接成功
- **GIVEN** 应用已获蓝牙连接权限，系统蓝牙已开启且已配对 Lolli Pro 3i
- **WHEN** 应用冷启动进入
- **THEN** 应用不等待用户操作即建立 RFCOMM 连接并完成 D8 校验进入就绪态，随后刷新设备状态

#### Scenario: 进入时自动连接失败不循环重试
- **GIVEN** 已配对目标存在，但 RFCOMM 连接被拒绝、失败、超时或 D8 校验失败
- **WHEN** 应用进入时自动尝试连接
- **THEN** 应用只尝试一次并进入未连接或失败状态，不再自动循环重试，由连接落地页的「重试」入口再次发起

#### Scenario: 缺少前置条件不发起 SPP
- **GIVEN** 无蓝牙连接权限，或蓝牙未开启，或系统已配对设备中没有 Lolli Pro 3i
- **WHEN** 应用进入时触发自动连接
- **THEN** 应用不建立 SPP 连接，保持未就绪状态并提示对应原因，不调用任何扫描或配对 API

#### Scenario: 后台回到前台不重复自动连接
- **GIVEN** 应用未被主动退出（进程仍存活）
- **WHEN** 用户按 Home、切换其他 App 或锁屏后回到应用
- **THEN** 应用不因回到前台重复发起入口自动连接，保持原有会话、自动重连与界面状态

### Requirement: 主动退出时释放会话
用户确认退出应用时，应用 SHALL 主动断开当前 SPP 会话、关闭底层 socket（包括正在建立的 RFCOMM socket）、停止未完成请求并取消进行中的连接、自动重连与刷新任务，使退出后不再保持或尝试恢复任何耳机连接；按 Home、切换其他 App、锁屏进入后台时 MUST NOT 触发该清理，既有连接与断连自动重连行为保持不变。

#### Scenario: 确认退出释放连接
- **GIVEN** 会话处于就绪态或正在自动重连
- **WHEN** 用户确认退出应用
- **THEN** 应用关闭 SPP socket、停止读循环、取消等待中的命令与重连任务并结束会话；再次进入应用时以新会话重新连接并重新完成 D8 校验

#### Scenario: 连接过程中退出
- **GIVEN** 应用正在建立 RFCOMM 连接或进行 D8 校验
- **WHEN** 用户确认退出应用
- **THEN** 应用取消连接尝试并关闭正在建立或已建立的 socket，不等待其自然超时，也不在后台继续连接

#### Scenario: 进入后台不释放连接
- **GIVEN** 会话处于就绪态或自动重连中
- **WHEN** 用户按 Home、切换到其他 App 或锁屏
- **THEN** 应用保持现有连接与自动重连行为，不主动断开或清理会话
