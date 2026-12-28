# 离线端到端验证（任务 11.1）

- 日期：2026-12-28；OnePlus NE2210 / Android 16；`com.kewen.pureheadphone` debug 包；官方 App 已强停；原始输出 `docs/captures/app_11.1_verify.txt`。
- 条件：开启飞行模式（`settings get global airplane_mode_on` = **1**，Wi-Fi/移动网络关闭），手动重新打开蓝牙（`state: ON`）；未登录任何账号。

## 结果（全部离线通过）
```
offline connect   => 已连接并就绪 | 左耳 100% · 右耳 100% · 充电盒 离线 | ... | 降噪 | 音效 | 解码 | 触控
anc -> off        => 降噪模式：降噪关 | 当前档位：降噪关
anc -> ambient    => 降噪模式：环境声 | 当前档位：环境声
eq -> bass        => 音效：低音增强 | 当前音效：低音增强
eq -> classic     => 音效：经典 | 当前音效：经典
codec initial     => 当前解码：44.1/48kHz采样率
codec toggled     => 已自动重连并就绪 | 当前解码：关闭LDAC     （146 → 设备重连 → D8 → 145 回读，全程离线）
touch initial     => 左耳 | 右耳 | 轻触2下：未设置 | 无功能 | 播放/暂停 | ...
touch -> play     => 触控：左耳·轻触2下 → 播放/暂停 | 轻触2下：播放/暂停
restore touch     => 触控：左耳·轻触2下 → 场景模式 | 轻触2下：场景模式
```
- 双设备连接：连接后导航仅 降噪/音效/解码/触控（124 探测无响应 → 入口隐藏，离线同样成立）。
- 全程无 `INTERNET` 权限、无账号、无登录；验证完成后已关闭飞行模式（`airplane_mode_on=0`）。
- 当前耳机状态：降噪=环境声、音效=经典、LDAC=关闭（SBC）、左耳双击=场景模式；充电盒离线、电量 100%/100%。
