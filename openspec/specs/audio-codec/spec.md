# audio-codec Specification

## Purpose

让用户查询并切换 Lolli Pro 3i 的高清音频解码（LDAC），并在切换触发 A2DP/SPP 重连后展示设备实际生效的解码状态。

## Requirements

### Requirement: 展示当前解码与 LDAC 选项
应用 SHALL 在耳机已连接后通过命令 145（`query_hd_audio_codec`）读取当前解码状态，并展示 LDAC 的可用选项：关闭 LDAC、44.1/48kHz 采样率、96kHz 采样率。

#### Scenario: 读取解码状态
- **GIVEN** 耳机已连接并处于就绪状态
- **WHEN** 用户进入解码/音质设置
- **THEN** 应用发送 `AA EC 91 00 00 27` 并按回包 `[0x0C, value]` 显示当前选择（00=关闭、01=44.1/48kHz、02=96kHz）

#### Scenario: 查询失败或超时
- **WHEN** 145 查询超时或回包长度不足
- **THEN** 应用显示解码状态不可用并提供重试，不猜测当前解码

### Requirement: 切换 LDAC 并等待生效
用户保存新的 LDAC 选项时，应用 SHALL 发送命令 146（payload `[0x0C, value]`），处理设备/系统因此触发的重连，并在重连就绪后用 145 回读实际解码状态再更新界面。

#### Scenario: 开启 LDAC 44.1/48kHz
- **GIVEN** 当前 LDAC 关闭且耳机已就绪
- **WHEN** 用户选择「44.1/48kHz采样率」并保存
- **THEN** 应用发送 `AA EC 92 00 02 0C 01 37` 并收到对应回包；等待重连完成并重新 D8 校验后，再查询 145 以显示设备实际状态

#### Scenario: 关闭 LDAC
- **GIVEN** 当前 LDAC 已开启
- **WHEN** 用户选择「关闭LDAC」并保存
- **THEN** 应用发送 `AA EC 92 00 02 0C 00 36`，重连后回读 145 并显示为关闭

#### Scenario: 切换后重连失败或超时
- **WHEN** 保存后在约定时间内未重连就绪，或回读的 145 结果与提交值不一致
- **THEN** 应用以回读值为准更新界面，并向用户提示切换未生效/重连超时

#### Scenario: 设备拒绝切换
- **WHEN** 设备返回异常帧或未确认 146 设置
- **THEN** 应用保持/恢复原解码状态并向用户提示切换失败
