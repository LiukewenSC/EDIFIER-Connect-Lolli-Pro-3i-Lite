# 真机验证记录（任务 5.2–5.3、6.x、7.x、8.1、8.3、9.x）

日期：2026-12-27 晚；设备 OnePlus NE2210 / Android 16 + Lolli Pro 3i；App `com.kewen.pureheadphone` 通过 adb 安装；raw 输出见 `docs/captures/app_5-9_verify.txt`。

## 5.2 / 5.3 状态更新与归约
- 连接/断开/重连时状态面板与电量随 `ConnectionState` 更新（断开即清空电量：`未连接 | 已断开`；重连后 `已连接并就绪 | 左耳 72% · 右耳 69% · 充电盒 离线`）。
- `DeviceSnapshotReducer` 把主动上报/推送帧归约为界面状态（`CC [22 v]` → 降噪档位；`D5 [idx]` → 音效；`F2` → 电量；`91` → 解码；断开清空电量），`DeviceSnapshotReducerTest` 6 项单测通过；`docs/lolli-pro-3i-commands.md` §10 电量/状态字段说明与本实现一致。

## 6.x 降噪 5 档
```
anc initial => 当前档位：环境声 | 深度降噪 | 舒适降噪 | 防风噪 | 环境声 | 降噪关
anc -> off => 降噪模式：降噪关 | 当前档位：降噪关
anc -> ambient => 降噪模式：环境声 | 当前档位：环境声
```
- 切换成功（193 下发 → 204 回读确认，界面档位随之更新）；设备侧主动回报 `CC [22 v]` 由 reducer 处理。
- 未佩戴时设备异常 `16 06` 场景：点击「舒适降噪」收到异常帧后显示「请将耳机的左右耳放入您的双耳」，档位保持原值（环境声），符合 6.2 回滚要求。
- 单测覆盖：`LolliCommandsTest`（5 档请求字节 + `22 xx` 解析 + 非法值）、`DeviceSnapshotReducerTest`（主动回报更新档位）。

## 7.x 音效（4 预设）
```
eq initial => 当前音效：经典 | 经典 | 低音增强 | 清晰人声 | 高音增强
eq -> bass => 音效：低音增强 | 当前音效：低音增强
eq -> classic => 音效：经典 | 当前音效：经典
```
- 196 `[index]` 下发 → 213 回读确认后更新；失败/超时保持原预设。
- 7.3：`SoundEffectUiModel` 单测断言只有 4 个预设、`supportsCustomEq=false`、自定义 EQ 入口隐藏（官方 Lolli Pro 3i 无自定义 EQ）。
- 7.4：`docs/lolli-pro-3i-commands.md` §10 EQ 段落（索引 0=经典、1=低音增强；2/3 推断）与实现一致。

## 8.1 / 8.3 解码（LDAC）
```
codec initial => 当前解码：关闭LDAC | 关闭LDAC | 44.1/48kHz采样率 | 96kHz采样率
codec -> 44.1/48 (after 13s) => LDAC 已生效：44.1/48kHz采样率 | 当前解码：44.1/48kHz采样率
```
- 145 查询/展示 3 个选项已验证；选择 44.1/48 → 146 `[0C 01]` → 等待设备/系统重连（重新 D8）→ 145 回读 `0C 01` → 界面更新并刷新其他状态。
- **未通过项（8.2 保持未勾选）**：切到 44.1/48 生效后，设备在随后 A2DP 重协商期间再次断开 SPP，App 当前未自动重连，界面停在「未连接」；随后点击「关闭LDAC」无效（按钮禁用）。需要在 `AppViewModel.selectLdac`/连接管理里补“重连后校验仍在线，断线则再重连并继续回读”的健壮性；因此「开→关→开」在本 App 中尚只验证了「开」，8.2 待修复后重测。
- 8.3 序列文档：`docs/a2dp-codec-flow.md`。

## 9.x 双设备连接
- 连接后探测 124：1 秒超时 → 标记不支持 → 导航中「双设备」入口自动消失（连接后界面只剩 降噪/音效/解码/触控；`connect => ... | 降噪 | 音效 | 解码 | 触控`），与官方 App 该型号无入口一致。
- 单测：`DeviceSnapshotReducerTest.oneToTwoSupportParsing`（1/2 字节回包规则 + 125 请求帧 `AA EC 7D 00 01 01 15`）；`HeadphoneSessionTest.customRequestTimeoutShorterThanCommandTimeout` 验证短超时（1s 探测）与超时后 pending 清理。
- 9.2 支持分支的 125 开关代码已实现（`setMultipoint`），当前型号真机不触发（入口隐藏）。
- 9.3 `docs/lolli-pro-3i-commands.md` §10 双设备段已更新为「124 无响应，确认不支持」。

## 8.2 复测（LDAC 切换 + 自动重连）
- 修复：selectLdac 的 Timeout 分支改为等待重连(ensureReadySession 8 次)并回读 145；自动重连由 5x1.5s 调整为 8x1.8s；恢复会话前先关闭旧 socket。
- 真机输出（docs/captures/app_5-9_verify.txt 追加）：connect 已连接并就绪 63/62/离线 → 初始 当前解码：关闭LDAC → 切 44.1/48kHz 后最终 连接/状态页显示 已连接并就绪 | 左耳 63% · 右耳 60% · 充电盒 离线，状态文本 LDAC 已生效：44.1/48kHz采样率；期间一次掉线由自动重连恢复（已自动重连并就绪 | 当前解码：关闭LDAC）。
- 结论：LDAC 开关下发→重连(重新 D8)→145 回读→界面更新 与 自动重连 均验证通过。

## 10.x 触控设置真机验证
- 官方 App 抓包得到 6 组 combineIndex：左耳 轻触2下=01/轻触3下=03/长按=08；右耳 轻触2下=02/轻触3下=04/长按=09；选项值 01–09 见 commands doc §11。
- 本 App：左耳双击设为「播放/暂停」→ 状态与当前值更新；再恢复为「场景模式」成功（docs/captures/app_5-9_verify.txt 追加）。
- 单测 TouchModelsTest 3 项；总单测 52 项全绿。
- 注意：抓包过程中官方 App 实测点击把左/右耳其余手势改写过（多处变为无功能/音量等）；仅左耳双击已恢复为场景模式，其余手势请在 App 或官方 App 中按需重设。
