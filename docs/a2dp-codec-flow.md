# LDAC 切换 / A2DP 重连真机时序（任务 8.3）

来源：2026-12-27 官方 App 8.5.7 + Lolli Pro 3i 真机实测（`docs/lolli-pro-3i-commands.md` §10、`docs/verification-1.3.md`）。

## 官方 App 实测步骤（可复现）

前置：耳机已连接（A2DP 为 SBC / 44100Hz），`145` 查询返回 `0C 00`。

1. 进入「高清音频编解码」，选择「44.1/48kHz采样率」→ 点「保存」→ 弹「产品即将重连APP」→ 确定。
2. App 发送 `AA EC 92 00 02 0C 01 37`（`set_hd_audio_codec`，`[0C, 01]`），收到回包 `BB EC 92 00 02 0C 01 48`。
3. 设备/系统断开并重连：SPP 重新连接（重新走 D8 校验 + 状态查询），A2DP 以 LDAC 重新协商（`dumpsys bluetooth_manager` 的 `mCodecConfig` 变为 `LDAC / 48000Hz / 32bit`）。
4. App 重连后重新查询 `145` → `BB EC 91 00 02 0C 01 47`。
5. 选「关闭LDAC」并保存：`AA EC 92 00 02 0C 00 36` → `BB EC 92 00 02 0C 00 47` → 重连后系统 A2DP 回到 `SBC / 44100Hz`，145 返回 `0C 00`。

## 本 App（纯耳机）实现步骤（`AppViewModel.selectLdac`）

1. 就绪状态下发送 `146`（`AA EC 92 00 02 0C <v> <sum>`）；超时/异常帧/未就绪则提示并保持原值。
2. 收到 ack 后进入等待循环（最多约 10 秒，每 700ms 一次）：
   - 若当前 `HeadphoneSession` 不在 `Ready`（设备重连导致 SPP 断开），重建 `BluetoothSppTransport` + `HeadphoneSession` 并执行 `connect()`（含 D8 校验）；
   - 就绪后发送 `145` 查询，解析 `[0C, v]`；`v == 目标值` 则提前结束。
3. 结束后刷新电量/降噪/音效/解码/双设备探测，并以最后一次 `145` 回读值更新界面；若回读值≠提交值提示「切换未生效，当前为 …」，未读到则提示「切换后未能读取解码状态」。

注意：A2DP 侧（LDAC 采样率协商）由系统与耳机完成，本 App 只依赖 145 回读确认；不直接调用隐藏的 A2DP codec API。
