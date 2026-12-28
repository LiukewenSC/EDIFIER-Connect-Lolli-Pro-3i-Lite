# 真机验证记录（任务 4.1–4.4、5.1）

- 日期：2026-12-27 晚（Asia/Shanghai）
- 设备：OnePlus NE2210 / Android 16；Lolli Pro 3i（已配对 `EDIFIER Lolli Pro 3i`，同机还配对了 FLY 音箱与 SelfieCom，用于验证目标识别）
- App：`com.kewen.pureheadphone` 0.1.0（纯耳机，debug 包），通过 `adb install` 安装；官方 App 已强停以释放 SPP

## 4.4 运行时权限（Android 12+ 仅「附近设备」）

卸载重装（清空授权）后启动 App：
```
初始界面:      纯耳机 · EDIFIER Lolli Pro 3i | 连接/状态 | 未连接 | 授予附近设备权限
点击授权按钮 → 系统弹窗: 允许“纯耳机”访问附近的设备? (允许后，应用可以通过蓝牙或 WLAN 查找和连接附近的设备) [允许] [不允许]
点「不允许」→  App: 需要「附近设备」权限才能连接耳机，请点击按钮重试授权 | 需要「附近设备」权限才能连接耳机，点击下方按钮可重试授权 | 授予附近设备权限
再次点击授权按钮 → 系统弹窗同上 → 点「允许」→ 自动开始连接
```
- 弹窗仅「附近的设备」（`BLUETOOTH_CONNECT`），无位置、扫描、通知、网络等权限弹窗；manifest 审计单测（4 tests）通过。
- 拒绝后显示可恢复提示与重试入口；重新授权后连接成功。

## 4.1–4.3 SPP 连接 → D8 校验 → 电量 / 刷新 / 断开 / 重连

授权并自动连接后（`uiautomator dump` 读屏）：
```
after allow + connect: 纯耳机 · EDIFIER Lolli Pro 3i | 连接/状态 | 已连接并就绪 | 左耳 76% · 右耳 73% · 充电盒 离线 | 连接耳机 | 刷新状态 | 断开
after refresh:         已连接并就绪 | 左耳 76% · 右耳 73% · 充电盒 离线
after disconnect:      未连接 | 已断开 | 连接耳机            （电量已清空，不显示旧值）
after reconnect:       已连接并就绪 | 左耳 75% · 右耳 73% · 充电盒 离线   （重新走 D8 校验并重新查询 F2）
```
- 设备选择：系统已配对设备中同时有 FLY 音箱 / SelfieCom / EDIFIER Lolli Pro 3i，App 只选中 `EDIFIER Lolli Pro 3i`（`TargetDeviceFinder` 单测 + 真机连接成功）。
- 状态流：`未连接 → 连接中… → 校验中（D8）… → 已连接并就绪`；断开后回到未连接，待处理等待项被清理；重连后重新 D8 校验通过并重新查询电量。
- 电量显示与官方 App 字段一致（`F2` 回包 `03 4C 49 00 03 11` → 左 76% 右 73% 充电盒离线；重连后 `03 4B 49 …` → 75% / 73%），充电盒离线按约定显示「离线」。
- 代码：`transport/TargetDeviceFinder.kt`、`transport/SppTransport.kt`、`session/HeadphoneSession.kt`、`AppViewModel.kt`、`AppShell.kt`；JVM 单测 10 项（`HeadphoneSessionTest` 9 + `TargetDeviceFinderTest` 1）覆盖握手成功/超时/异常/坏包、请求超时/断连清理、分片回包、断连重连、连接失败。

## 5.1 电量解析（单测样本 + 真机）
- 单测：`LolliCommandsTest.parseDeviceStateSamples`（100/100/离线、89/88/离线、100/99/80 充电盒在线；非法长度/数值返回 Err）。
- 真机：见上；充电盒无回包字节=0 时显示「离线」。
