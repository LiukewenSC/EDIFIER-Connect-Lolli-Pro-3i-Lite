# 真机回归检查表（任务 11.4）

- 日期：2026-12-28；设备 OnePlus NE2210 / Android 16；App `com.kewen.pureheadphone` 0.1.0；官方 App 8.5.7 作为对照基线。
- 证据汇总：`docs/verification-1.3.md`、`verification-4.x.md`、`verification-5-9.md`、`verification-11.1.md`、`docs/captures/*`、JVM 单测 52 项、`AppShellUiTest`（本次复跑 `OK (2 tests)`）。

| 能力（specs/） | 检查项 | 结果 | 证据 |
|---|---|---|---|
| device-connection | 已配对 Lolli Pro 3i 选定（忽略其它已配对设备） | 通过 | 4.1 / TargetDeviceFinderTest |
| device-connection | SPP 连接 → D8 校验（27B）→ 就绪；坏包/超时/异常→失败 | 通过 | 4.2/4.3；LolliSessionStateMachineTest 7 项、HeadphoneSessionTest 10 项 |
| device-connection | 断连清理、手动重连重新 D8 | 通过 | verification-4.x（断开→连接→重连读电量） |
| device-connection | 非主动掉线自动重连（LDAC 重协商场景） | 通过 | verification-5-9（已自动重连并就绪） |
| device-status | 电量 L/R/充电盒（0=离线），断开清空 | 通过 | 5.1；verification-4.x / 11.1（100/100/离线、67/62/离线等） |
| device-status | 状态推送归约（CC/D5/F2/91） | 通过 | DeviceSnapshotReducerTest 6 项 |
| noise-control | 5 档查询/切换/回读；未佩戴 `16 06` 提示且回滚 | 通过 | verification-5-9（降噪关/环境声成功；舒适降噪在未佩戴时提示「请将耳机的左右耳放入您的双耳」且保持原档位） |
| noise-control | 设备侧主动回报更新（reducer） | 通过 | DeviceSnapshotReducerTest |
| sound-effects | 4 预设展示/切换/回读（196→213）；无自定义 EQ 入口 | 通过 | verification-5-9（低音增强↔经典）；SoundEffectUiModel 单测 |
| audio-codec | 145 查询 3 选项；146 切换（开/关）；重连后回读 145；超时分支重连确认 | 通过 | verification-5-9 + app_5-9_verify（44.1/48kHz ↔ 关闭LDAC，最终保持已连接） |
| audio-codec | A2DP 协同时序文档 | 通过 | docs/a2dp-codec-flow.md |
| multipoint-connection | 124 探测无响应 → 不支持 → 导航隐藏入口 | 通过 | verification-5-9（导航无「双设备」）；app_5-9_verify |
| multipoint-connection | 支持时 125 开关与失败回滚（代码/单测） | 通过（当前型号不触发） | DeviceSnapshotReducerTest.oneToTwoSupportParsing；setMultipoint |
| touch-controls | 左/右耳 × 3 手势 × 9 选项齐全；顶层设置成功回写/显示 | 通过 | commands §11；verification-5-9 10.x（播放/暂停→恢复场景模式） |
| touch-controls | 选项来自实测映射（combineIndex 01/03/08 与 02/04/09，值 01–09） | 通过 | TouchModelsTest 3 项；真实抓帧 |
| app-scope | 首次授权只弹「附近的设备」；拒绝有提示可重试；授权后连接 | 通过 | verification-4.x |
| app-scope | 权限/依赖审计零违规 | 通过 | docs/audit-11.2.md |
| app-scope | 界面/路由仅 6 耳机分区，无社区/商城/账号/AI 等 | 通过 | docs/audit-11.3.md；AppShellUiTest 复跑 OK (2 tests) |
| app-scope | 离线（飞行模式）无账号完成全部功能 | 通过 | docs/verification-11.1.md |

## 异常/边界路径汇总
- D8 超时/损坏/设备异常：JVM 单测覆盖；真机异常帧 `16 06`（未佩戴）提示正确。
- 命令超时（含自定义短超时 124 1s 探测）、断连清理等待项、分片回包拼帧：HeadphoneSessionTest / PendingCommandsTest 覆盖。
- LDAC 切换期间 SPP 掉线：真机触发并有自动重连恢复记录。
- 权限拒绝→重试授权→连接：真机验证。

结论：`specs/` 全部能力回归通过，可进入评审与归档。
