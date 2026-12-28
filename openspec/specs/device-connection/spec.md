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
