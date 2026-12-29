# C1 一屏控制台验证记录（c1-console-ui）

- 日期：2026-12-28
- 真机：OnePlus NE2210 / Android 16（API 36）/ 1080x2412 / 480dpi（360x804dp）
- 耳机：EDIFIER Lolli Pro 3i（SPP protocol v2，充电盒离线）
- 应用：`com.kewen.pureheadphone` debug APK（`app/build/outputs/apk/debug/app-debug.apk`）
- 说明：验证 SPP 连接前强制停止了官方 EDIFIER Connect（同一时间只能一个应用占用 SPP）；验证结束后已将耳机设置还原（降噪 环境声 / 音效 经典 / LDAC 关闭 / 左耳 轻触2下 场景模式），重新打开官方 App，并保持纯耳机 App 已安装。

## 1. 自动化测试结果

| 命令 | 结果 | 明细 |
|---|---|---|
| `gradlew :app:testDebugUnitTest` | 通过 | 10 个测试类、**59 项**，0 失败（既有 52 项 + `SyncedAtTest` 5 项 + 场景单测 2 项：`LolliCommandsTest.sceneModeGoldensAndParsing` 与 `DeviceSnapshotReducerTest.sceneFramesUpdateSceneMode`，另含异常 07 与 eq 0xFF 断言） |
| `gradlew :app:connectedDebugAndroidTest`（NE2210 - 16） | 通过 | **22 项**，0 失败（`AppShellUiTest` 2 项 + `ConsoleScreensTest` 20 项；`Starting 22 tests` → `Finished 22 tests` → `BUILD SUCCESSFUL`） |

`ConsoleScreensTest` 覆盖：C1 首页各区块齐全、选中态唯一、点选回调参数、未读取/未设置占位、busy 禁用、无「保存」按钮、`sync_label` 无点击行为；触控编辑页 3 组 × 9 动作、左右耳切换、回调三元组、busy/未就绪禁用、返回可用；设置页刷新/断开/未连接「连接耳机」入口、双设备开关仅在支持时渲染与回调、busy 禁用、禁区文案为 0；落地页未连接/权限被拒/连接中/D8 校验中/自动重连/失败重试各状态按钮文案与禁用态。

## 2. 真机端到端验证（对照 `specs/device-console-ui/spec.md`）

### 需求：连接落地页与就绪判定

| 场景 | 结果 | 证据 |
|---|---|---|
| 首次打开未连接 | 通过 | 新装后显示「PURE HEADPHONE / Lolli Pro 3i」、未连接卡片、「连接耳机」主按钮、连接前请确认 3 条引导；不出现控制台内容。截图 `01-landing-disconnected.png` |
| 权限被拒 | 通过 | 首次点「连接耳机」时无附近设备权限：落地页切为「需要附近设备权限」+ 说明 + 「授予附近设备权限」主按钮，底部 Snackbar「需要「附近设备」权限才能连接 Lolli Pro 3i」；点授权后系统授予 `BLUETOOTH_CONNECT`（`dumpsys package` 显示 granted=true）并自动发起连接。截图 `02-landing-permission.png` |
| 连接中与校验中 | 通过 | 实际连接流程经过 Connecting / Handshaking 后进入 Ready；按钮文案与禁用态由 `ConsoleScreensTest.landing_progressStates_disablePrimaryButton` 断言（连接中…/校验中（D8）… 均禁用） |
| 连接失败可重试 | 通过 | 官方 App 未停止时首次连接失败：落地页显示「连接失败」+「连接失败: SPP 连接失败: read failed, socket might closed or timeout, read ret: -1」+「重试」按钮；强制停止官方 App 后点「重试」成功进入控制台 |
| 就绪后进入控制台 | 通过 | 重试后进入 C1 一屏控制台。截图 `03-console.png` |
| 断连返回落地页并清空旧值 | 通过 | 关闭蓝牙：立即回到落地页「连接已断开 / 连接已断开，正在自动重连… / 正在自动重连…（禁用+进度）」，不显示任何旧电量（`13-landing-reconnecting.png`）；重新打开蓝牙后自动重连成功回到控制台并重新读到电量 84% / 83% / 离线（`14-console-auto-reconnected.png`）；设置页点「断开」回到「未连接 / 已断开」且不再自动重连（`12-landing-after-disconnect.png`） |

### 需求：一屏控制台信息层次

| 场景 | 结果 | 证据 |
|---|---|---|
| 就绪首页内容齐全 | 通过（含 2026-12-28 场景模式追加） | 自上而下完整呈现：顶栏、电量卡、降噪 5 档、场景模式 3 段（音乐/游戏/空间音效）、音效 4 预设、LDAC 3 段、触控摘要与编辑入口、底部「已同步 HH:mm」。412x915 规格视口内无需横向或纵向滑动即可见；360x804dp 真机因新增场景模式区，底部触控摘要末行需纵向滚动约 80–100dp（规格允许更小屏幕纵向滚动），无横向滚动。截图 `03-console.png`、`16-console-scene-music.png` |
| 电量三列展示 | 通过 | 显示「左耳 86% / 右耳 86% / 充电盒 离线」，离线为灰字 + 虚线轨道，不显示百分比 |
| 顶栏连接状态 | 通过 | 顶栏「已连接」绿点胶囊 + 设置齿轮 |
| 无横向分页 | 通过 | 页面无轮播/分页控件，全部功能组直接可见（`03-console.png`） |

### 需求：控制台选中态与单选项下发

| 场景 | 结果 | 证据 |
|---|---|---|
| 降噪选中态 | 通过 | 连接后设备回报「当前 环境声」，仅「环境声」tile 为墨黑选中态 + 橙色指示条（`03-console.png`） |
| 降噪切换 | 通过 | 点「舒适降噪」：进行中截图 `04-console-anc-progress.png`（顶部橙色进度条、全部控件降透明度禁用）；完成后回读「当前 舒适降噪」，Snackbar「降噪模式：舒适降噪」。切回「环境声」后确认「当前 环境声」+ Snackbar「降噪模式：环境声」 |
| 音效切换 | 通过 | 点「低音增强」：回读「当前 低音增强」+ Snackbar「音效：低音增强」（`04b-console-eq-switched.png`）；点回「经典」确认「当前 经典」+ Snackbar「音效：经典」 |
| LDAC 点选即下发且无保存按钮 | 通过 | 点「96kHz」：进行中截图 `05-console-ldac-progress.png`（进度条 + Snackbar「已提交 96kHz采样率，等待重连…」+ 控件禁用）；重连回读后「当前 96kHz采样率」+ Snackbar「LDAC 已生效：96kHz采样率」（`06-console-ldac-result.png`）；点回「关闭」确认「当前 关闭LDAC」。全页无「保存」按钮（截图 + `ConsoleScreensTest` 断言） |
| 触控摘要只读 | 通过 | 摘要左右两列显示「轻触 2 下 / 轻触 3 下 / 长按」对应动作，无点击语义（`ConsoleScreensTest.console_clickDispatch_correctCallbacks` 断言 `touch_summary` 无 click action），修改只经「编辑」入口 |

### 需求：未读取与进行中状态的占位规则

| 场景 | 结果 | 证据 |
|---|---|---|
| 未读取占位 | 通过 | `ConsoleScreensTest.console_unknownValues_showPlaceholdersAndNoSelection`：电池为 null 显示「—」，降噪/音效/LDAC 区域显示「当前 未读取」且无选中项，触控摘要显示「未设置」 |
| 超时不猜测当前值 | 通过 | LDAC 查询失败/超时场景由 UI 测试覆盖（无选中项 + 未读取）；真机对已生效档位重复点「环境声」时设备不应答，3 秒后保持原档位并 Snackbar「设置降噪超时，已保持原档位」（`15-snackbar-repeat-timeout.png`） |
| 进行中禁用并显示进度 | 通过 | `04-console-anc-progress.png` 与 `05-console-ldac-progress.png` 显示顶部进度条与控件禁用；`ConsoleScreensTest.console_busy_disablesControlsAndBlocksCallbacks` 断言 disabled 且点击不触发回调 |

### 需求：触控编辑页

| 场景 | 结果 | 证据 |
|---|---|---|
| 进入并切换左右耳 | 通过 | 首页点「编辑」进入触控页，默认选中「左耳」（墨黑分段）；右耳切换由 `ConsoleScreensTest.touchEdit_showsNineActionsPerGesture_andSwitchesSide` 断言。截图 `07-touch-edit.png` |
| 动作选项集合 | 通过 | 每组 9 个动作（无功能、播放/暂停、上一曲、下一曲、音量加、音量减、降噪模式、场景模式、唤醒手机语音助手）；真机首组 9 项全部可见，UI 测试断言 3 组 × 9 个节点与文案计数 |
| 修改成功并同步摘要 | 通过 | 左耳轻触2下：未设置 → 选择「播放/暂停」成功（`08-touch-edit-selected.png`，Snackbar「触控：左耳·轻触2下 → 播放/暂停」），返回首页摘要同步为「播放/暂停」（`09-console-touch-summary.png`）；后续改为「场景模式」（还原官方 App 原值）与「上一曲」均成功并同步，最终已还原为「场景模式」 |
| 修改失败保持原值 | **部分验证（见 §5 限制）** | 真机未能诱导 241 拒绝/超时（耳机对全部 9 个有效顶层动作均即时确认，含重复选择；关闭蓝牙耗时晚于命令往返）；行为由代码路径保证：`_touchValues` 仅在 `CommandResult.Success` 时更新，其余分支统一 `setStatus` 走 Snackbar；同一机制在降噪超时场景已真机验证「保持原档位 + Snackbar」；UI 测试覆盖 busy/未就绪禁用 |
| 带子项动作仅下发顶层值 | 通过 | 选择「场景模式」按顶层值下发成功并回读显示；页面底部固定说明「降噪模式 / 场景模式仅切换顶层动作，子项设置首版不提供。」（`07-touch-edit.png`） |

### 需求：设置页与连接管理

| 场景 | 结果 | 证据 |
|---|---|---|
| 打开并返回设置页 | 通过 | 控制台点齿轮进入「设置」（`10-settings.png`），返回箭头回到控制台首页 |
| 刷新状态与断开 | 通过 | 点「刷新状态」：Snackbar「已刷新状态」，同步时间由 13:30 更新为 13:32（`11-settings-refreshed.png`）；点「断开」：回到落地页「未连接 / 已断开」，等待数秒无自动重连（`12-landing-after-disconnect.png`）；再点「连接耳机」重新连接成功回到控制台（已同步 13:33） |
| 不支持双设备时隐藏开关 | 通过 | 设置页无「双设备连接」卡片或文案（`10-settings.png`；`ConsoleScreensTest.settings_connected_actionsWork_andMultipointHiddenWhenUnsupported` 断言无开关节点且「双设备连接」文案 0 次） |
| 支持双设备时展示开关 | 通过（UI 测试） | Lolli Pro 3i 实测 124 不支持，真机不展示；`ConsoleScreensTest.settings_multipointSupported_rendersSwitchAndDispatches` 断言 `multipointSupported=true` 时渲染开关并回调新值 |

### 需求：状态反馈与同步时间

| 场景 | 结果 | 证据 |
|---|---|---|
| 成功提示 | 通过 | 降噪/音效/LDAC/触控/刷新成功均显示 Snackbar 并自动消失（`04b`、`06`、`08`、`11`） |
| 设备异常提示 | 未见真机触发（见 §5） | 真机流程未触发 16/06 未佩戴异常帧；文案映射由既有 `LolliCommandsTest` 覆盖，异常路径与普通失败共用 `StatusEvent` → Snackbar 通道 |
| 同步时间更新 | 通过 | 首次连接 13:28；刷新后 13:30 → 13:32；断开重连 13:33；自动重连 13:35；最终还原后 13:49 |
| 底部同步文案非操作入口 | 通过 | `ConsoleScreensTest.console_readyState_showsAllSectionsOnOneScreen` 断言 `sync_label` 无 click action，点击不触发刷新/断开/导航 |

补充：真机连续两次对已生效档位点「环境声」，两次超时产生**相同文案**「设置降噪超时，已保持原档位」，两次均重新弹出 Snackbar（截图逐像素一致，`15-snackbar-repeat-timeout.png`），验证 `StatusEvent(seq)` 机制有效。

### 需求：入口边界与视觉资源自持

| 场景 | 结果 | 证据 |
|---|---|---|
| 禁区入口不出现 | 通过 | `AppShellUiTest`（社区/商城/登录/注册/漫翻译/漫问漫答/AI/购物/直播/帖子/论坛 计数 0）；`ConsoleScreensTest` 设置页禁区文案 0；源码审计无「社区/商城/音乐/我的/登录/注册/漫翻译/漫问漫答/购物/直播/帖子/论坛/应用内更新」；「场景模式」仅出现在 `TouchModels.kt` 既有动作枚举与触控页说明文案（规范允许） |
| 资源与依赖审计 | 通过 | `app/build.gradle.kts`、`app/src/main/AndroidManifest.xml` 无改动；`app/src/main` 下无 `res/` 目录、无新增 drawable；图标全部为 `ConsoleIcons.kt` 代码绘制 `ImageVector`；无官方 APK 资源 |

## 3. 截图清单（`docs/captures/c1-console-ui/`）

| 文件 | 内容 |
|---|---|
| `01-landing-disconnected.png` | 未连接落地页（主按钮「连接耳机」+ 引导卡） |
| `02-landing-permission.png` | 需要附近设备权限落地页 + Snackbar |
| `03-console.png` | C1 一屏控制台就绪态（86% / 86% / 离线，环境声，经典，关闭LDAC） |
| `04-console-anc-progress.png` | 降噪切换进行中：顶部进度条 + 控件禁用 |
| `04b-console-eq-switched.png` | 音效切换成功：当前 低音增强 + Snackbar |
| `05-console-ldac-progress.png` | LDAC 提交后等待重连：进度条 + 禁用 + Snackbar |
| `06-console-ldac-result.png` | LDAC 生效：当前 96kHz采样率 + Snackbar |
| `07-touch-edit.png` | 触控编辑页（左耳、3 组 × 9 动作、当前 未设置） |
| `08-touch-edit-selected.png` | 触控修改成功：左耳 轻触2下 → 播放/暂停 + Snackbar |
| `09-console-touch-summary.png` | 返回首页后触控摘要同步「播放/暂停」 |
| `10-settings.png` | 设置页（设备信息、已连接并就绪、已同步 13:30、刷新/断开） |
| `11-settings-refreshed.png` | 设置页刷新成功：已同步 13:32 + Snackbar |
| `12-landing-after-disconnect.png` | 主动断开后的落地页（未连接 / 已断开） |
| `13-landing-reconnecting.png` | 蓝牙关闭触发断连：自动重连落地页 |
| `14-console-auto-reconnected.png` | 蓝牙恢复后自动重连成功（含触控摘要 场景模式） |
| `15-snackbar-repeat-timeout.png` | 连续相同超时文案均触发 Snackbar（底部区域裁剪） |
| `16-console-scene-music.png` | 追加场景模式后的控制台首页（场景模式·当前 音乐，音效可点击） |
| `17-console-scene-game-eq-locked.png` | 场景模式=游戏：音效置灰、当前 不可用、显示官方说明文案 + Snackbar「场景模式：游戏」 |
| `18-console-scene-space-eq-locked.png` | 场景模式=空间音效：音效置灰与说明文案 + Snackbar「场景模式：空间音效」 |
| `19-console-scene-music-restored.png` | 切回音乐：音效恢复可点（经典选中）+ Snackbar「场景模式：音乐」 |
| `20-official-app-eq-locked-dialog.png` | 官方 App 在游戏场景点音效时的弹窗（异常 07 提示文案对照） |

## 4. 实施中发现并修复的问题

1. **选中态背景/边框未绘制（真机首轮截图）**：`SelectTile`/`PillOption`/分段项原本在 `.clip().background().border().selectable()` 之后追加 `.alpha(if (enabled) 1f else 0.45f)`，真机渲染出现背景、边框整体丢失（选中 tile 仅剩白字与橙色图标）。修复：移除尾部 `Modifier.alpha`，改为按禁用态直接对背景/边框/图标/文字颜色乘 alpha。
2. **分段控件选中项阴影异常**：`Modifier.shadow(1.dp, shape, clip = false)` 在真机上产生明显灰块并与背景错位。修复：去掉 `shadow`，选中段改为白底 + 1dp `ConsoleTokens.Outline` 细描边（Ink 风格为墨黑底描边）。
3. **未选中分段变黑**：`Color.Transparent.copy(alpha = f)` 把透明色变成不透明黑。修复为 `bg.copy(alpha = bg.alpha * f)`，透明项保持全透明。
4. 以上修复后重新 `assembleDebug`、`connectedDebugAndroidTest`（19/19）并通过真机截图复核（`03-console.png`）。

## 5. 已知限制与观察（非本次回归）

- **触控失败路径未在真机诱导**：241 写入对全部 9 个有效顶层动作均即时确认（含重复选择同一动作），关闭蓝牙的耗时晚于命令往返，未能制造设备拒绝或超时；该分支由代码审查（仅成功时更新 `_touchValues`）+ 共用 Snackbar/保持原值机制（降噪超时真机验证）覆盖。
- **未佩戴异常帧（16/06）未在真机触发**：文案映射沿用既有 `LolliCommandsTest`，Snackbar 通道与其它失败一致。
- **重复选择已生效的降噪档位会 3 秒超时**：耳机对「设置为当前值」不应答（既有设备/ViewModel 行为，非本次引入），界面按规范保持原档位并提示「设置降噪超时，已保持原档位」。
- **自动重连窗口有限**：`scheduleAutoReconnect` 最多 8 次 × 1.8s；若蓝牙关闭时间超过窗口（实测关闭约 15s 后重开），重连耗尽并停在「连接已断开，可点击「连接耳机」重试」，重新打开蓝牙且 3 秒内恢复时可自动重连成功（`13`/`14`）。属既有逻辑，不在本次范围改动。
- **触控编辑页首次进入全部显示「未设置」**：`refreshAll` 未接入 240 查询（design.md Open Questions 已记录，本次不扩大范围）。
- **LDAC 系统层漂移**：多次蓝牙开关与重装后，耳机回报变为「44.1/48kHz采样率」，界面如实按 145 回读显示；验证结束前已通过界面切回「关闭LDAC」。
- **设备还原**：验证完成后耳机设置恢复为官方 App 原始状态（环境声 / 经典 / 关闭LDAC / 左耳轻触2下 场景模式），蓝牙保持开启，官方 EDIFIER Connect 已重新打开至「耳机」首页，纯耳机 App 保留安装（debug）。

## 6. 入口与资源审计（任务 7.3）

- `git status --short` 变更仅包含：`AppShell.kt`、`AppViewModel.kt`、`MainActivity.kt`、`AppShellUiTest.kt`（修改），`ui/`、`SyncedAt.kt`、`SyncedAtTest.kt`、`ConsoleScreensTest.kt`（新增），`docs/captures/c1-console-ui/`、`docs/mockups/`、`openspec/changes/c1-console-ui/`（文档/规划）。另有 `docs/verification-c1-console-ui.md`（本文件）。
- 未修改 `app/build.gradle.kts`、`app/src/main/AndroidManifest.xml`；无新增依赖、无新增权限、无 `res/` 资源目录或 drawable。
- 源码禁用词审计（区分大小写）：`社区/商城/音乐/我的/登录/注册/漫翻译/漫问漫答/购物/直播/帖子/论坛/应用内更新/AI（整词）` 命中 0；`场景模式` 仅命中 `TouchModels.kt:15`（既有触控动作枚举）与 `TouchEditScreen.kt:112`（子项限制说明文案）。
- 审计结论：**零违规**。

## 7. 场景模式与音效联动（2026-12-28 追加验证）

> 背景：用户实测发现控制台缺少场景模式展示/选择，且在非音乐场景点音效时设备返回异常码 07，界面只显示通用「设备拒绝了该操作」。按 `specs/scene-mode/spec.md` 与更新后的 `device-console-ui` / `app-scope` 规范补齐场景模式并实现联动。

### 7.1 协议抓帧（官方 App 8.5.7 + REA 对照）

- 官方 App 在「场景模式」页点「游戏」：`AAEC09000101A1` → `BBEC09000101B2`，随后回查 `AAEC0800009E`；音效查询 `BBECD50001FF7C`（payload `[FF]` = 当前场景无可用预设）；官方再发 `AAECD500006B`。
- 点「空间音效」：`AAEC09000102A2` → `BBEC09000102B3`，音效查询同样 `FF`。
- 点回「音乐」：`AAEC09000100A0` → `BBEC09000100B1`；音效查询 `BBECD50001007D`（索引 00 经典恢复）。
- 游戏场景点音效：`AAECC40001015C` → `BBEC16000107C5`（异常 07）；官方弹窗显示「当前场景模式已是最佳EQ设置，不建议再自行调整。」（`20-official-app-eq-locked-dialog.png`）。
- 结论：命令 9 payload 为 1 字节目标 rr（0=音乐/1=游戏/2=空间音效），命名与官方 `CommandParserHelper.getSceneModeBean(index=6)` 一致；实现与文档已按实测修正（`docs/lolli-pro-3i-commands.md` §4、§12，`design.md` §12）。

### 7.2 真机场景场景对照（`specs/scene-mode/spec.md`）

| 场景 | 结果 | 证据 |
|---|---|---|
| 查询成功 | 通过 | 连接后控制台显示「场景模式 / 当前 音乐」，3 段中「音乐」选中；`16-console-scene-music.png` |
| 切换到游戏 | 通过 | 点「游戏」：Snackbar「场景模式：游戏」；回读确认后「当前 游戏」选中，音效区标题变「当前 不可用」、4 胶囊置灰无选中、下方显示「当前场景模式已是最佳EQ设置，不建议再自行调整。」；`17-console-scene-game-eq-locked.png` |
| 游戏场景锁定音效 | 通过 | 游戏场景下 4 个音效胶囊为禁用置灰态且无选中（`ConsoleScreensTest.console_gameScene_locksEqWithOfficialNotice` 断言点击不触发回调）；真机截图同上 |
| 空间音效场景锁定音效 | 通过 | 点「空间音效」：Snackbar「场景模式：空间音效」，选中「空间音效」，音效区保持置灰与说明文案（`18-console-scene-space-eq-locked.png`；`ConsoleScreensTest.console_spaceScene_locksEqWithOfficialNotice`） |
| 切回音乐恢复音效 | 通过 | 点「音乐」：Snackbar「场景模式：音乐」，选中「音乐」，音效区恢复「当前 经典」与可点胶囊，说明文案消失（`19-console-scene-music-restored.png`）；随后点「低音增强」→ 回读「当前 低音增强」+ Snackbar「音效：低音增强」，点「经典」→ 回读「当前 经典」+ Snackbar「音效：经典」 |
| 设备回报无可用音效预设 | 通过 | 设备在游戏/空间音效下 213 回 `FF`，快照 `eq=null` 且不显示选中项（`DeviceSnapshotReducerTest.eqPushUpdatesEqPreset` 含 0xFF 断言）；切回音乐后回查 213 恢复「经典」 |
| 设备异常码 07 提示 | 通过 | `LolliCommands.deviceExceptionMessage(0x07)` 返回「当前场景模式已是最佳EQ设置，不建议再自行调整。」（`LolliCommandsTest.deviceExceptionMessages`）；真机在游戏场景点音效时官方 App 同文案弹窗（`20-...png`），本 App 由联动置灰前置阻止点击并经 Snackbar 通道兜底 |
| 重复点选已选场景 | 通过 | 音乐场景下再次点「音乐」：未下发命令 9（无超时/切换），再次弹出 Snackbar「场景模式：音乐」，截图与上一步切换成功图逐像素一致（哈希相等） |
| 场景未读取时音效仍可点 | 通过（UI 测试） | `ConsoleScreensTest.console_unknownValues_showPlaceholdersAndNoSelection`：scene=null 时 4 处「当前 未读取」、场景无选中、音效胶囊 `assertIsEnabled` 且无 `eq_lock_notice` |
| 回读不一致/超时/设备拒绝分支 | 通过（实现路径 + 首次调试实测） | 调试命令 9 握手格式阶段实际触发过「场景切换未生效，当前为 音乐」Snackbar 并保持原场景（后按真机抓帧修正 payload 为 1 字节并通过）；超时/异常分支沿用 `selectScene` 的 `setStatus` 路径与既有超时测试模式 |

### 7.3 自动化与审计更新

- `gradlew :app:testDebugUnitTest`：**59 项**全部通过（新增 `LolliCommandsTest.sceneModeGoldensAndParsing`、`DeviceSnapshotReducerTest.sceneFramesUpdateSceneMode`，并补充异常 07、eq 0xFF 断言）。
- `gradlew :app:connectedDebugAndroidTest`（NE2210 - 16）：**22 项**全部通过（新增 `console_gameScene_locksEqWithOfficialNotice`、`console_spaceScene_locksEqWithOfficialNotice`、`console_musicScene_eqEnabledWithoutNotice`；更新未读取占位计数为 4、busy/选中态断言覆盖场景段）。
- 截图新增：`16`–`20`（见 §3）。
- 入口与资源审计更新：依赖/权限/资源仍无变更（`app/build.gradle.kts`、`AndroidManifest.xml`、无 `res/`）；源码保留禁词审计 0 命中；「音乐」仅作为 `SceneMode.MUSIC` 场景选项标签与验证/文档文本出现，控制台不新增官方三页轮播、独立场景模式页或底部导航「音乐/我的」入口。
- 设备还原：验证结束保持 场景模式=音乐、音效=经典、LDAC=关闭、蓝牙开启，纯耳机 App（debug）保持安装（官方 App 已被强制停止以让出 SPP，可随时重新打开）。

## 8. 应用启动图标（2026-12-28 追加，方案 E「墨黑降噪靶心」）

- 候选与选定：产出 5 个候选（`docs/icon-candidates/compare-icons.html`、`icon-a..e.svg/png`），用户选定 **E**：墨黑底 + 橙色同心环 + 居中暖白耳豆 + 橙色中心点。
- 新增资源（全部自绘矢量，无官方 APK 资源，无依赖变更）：
  - `app/src/main/res/values/colors.xml`（`ic_launcher_background = #121417`）
  - `app/src/main/res/drawable/ic_launcher_foreground.xml`（512 视口：外环 r=146 橙色描边 24、内环 r=102 橙色描边 16 α0.45、耳豆椭圆 rx45/ry42 + 圆角耳柄、中心橙点 r=14.5）
  - `app/src/main/res/drawable/ic_launcher_monochrome.xml`（Android 13+ 主题图标单色层，中心点 evenOdd 挖空）
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` 与 `ic_launcher_round.xml`（`<adaptive-icon>` 前景 + 背景色 + monochrome；minSdk 26 无需旧版 PNG）
  - `AndroidManifest.xml` 增加 `android:icon="@mipmap/ic_launcher"`、`android:roundIcon="@mipmap/ic_launcher_round"`（权限零新增，`ManifestPermissionsTest` 通过）
- 验证：`gradlew :app:assembleDebug` 通过；`gradlew :app:testDebugUnitTest` **59 项全部通过**（含 manifest 权限审计）；真机（OnePlus NE2210）安装后桌面应用抽屉中「纯耳机」图标按圆角方形遮罩正确显示墨黑底、橙色双环、暖白耳豆与橙点，无裁切异常。截图 `docs/captures/c1-console-ui/21-launcher-icon-e.png`。
- 审计更新（覆盖 §6 中「无 res/ 目录」的旧表述）：`app/src/main/res/` 现仅包含上述自绘启动图标矢量/颜色资源；`app/build.gradle.kts` 仍未改；`AndroidManifest.xml` 仅新增 icon/roundIcon 属性，权限集合不变。

## 9. 应用名称改为「EDIFIER Lite」（2026-12-28 追加）

- 变更：`AndroidManifest.xml` `<application android:label="EDIFIER Lite">`；`ConsoleScreen`/`LandingScreen` 顶栏 kicker 改为 `EDIFIER LITE`；`LandingScreen`/`SettingsScreen` 页脚改为 `EDIFIER Lite · 离线可用`；包名 `com.kewen.pureheadphone` 与协议/功能不变。
- 自动化：`gradlew :app:testDebugUnitTest` **59 项通过**；`gradlew :app:connectedDebugAndroidTest` **22 项通过**（更新 `AppShellUiTest` / `ConsoleScreensTest` 页脚断言）。
- 真机：桌面应用抽屉图标下方名称显示「EDIFIER Lite」（与官方 EDIFIER Connect 并排显示，`docs/captures/c1-console-ui/22-launcher-edifier-lite.png`）；控制台顶栏 kicker 显示 `EDIFIER LITE`（`docs/captures/c1-console-ui/23-console-edifier-lite.png`）；落地页顶栏 `EDIFIER LITE`、页脚 `EDIFIER Lite · 离线可用`；设置页页脚 `EDIFIER Lite · 离线可用`。应用当前处于已连接控制台状态（17:00 已同步）。

## 10. 触控当前值回读与降噪子项（2026-12-28 追加验证）

### 10.1 协议抓帧（官方 App 8.5.7「操控设置」真机 + REA 对照）

- 240 查询回包固定 3 字节 `[group, class1, class2]`：`AA EC F0 00 01 02 89` → `BB EC F0 00 03 02 01 00 9D`（右耳双击=无功能）、index 4 → `04 01 00`、index 9 → `09 01 00`。
- 降噪模式子项写入 241 `[combineIndex, 0x07, mask]`：
  - 取消降噪关（0x13→0x03）：`AA EC F1 00 03 01 07 03 95` → `BB EC F1 00 03 01 07 03 A6` + `BB EC F0 00 03 01 07 03 A5`
  - 勾选降噪关（0x03→0x13）：`AA EC F1 00 03 01 07 13 A5` → `BB EC F1 00 03 01 07 13 B6` + `BB EC F0 00 03 01 07 13 B5`
  - 取消舒适降噪（0x13→0x11）：`AA EC F1 00 03 01 07 11 A3` → `BB EC F1 00 03 01 07 11 B4` + `BB EC F0 00 03 01 07 11 B3`
- 子项顺序与位序：深度降噪(bit0)、舒适降噪(bit1)、防风噪(bit2)、环境声(bit3)、降噪关(bit4)；官方控件截图 `31-official-anc-sub-panel.png`。
- 数量约束：官方客户端 `ControlHelper.checkMultiSelected` 校验 `minSelectCount=2 / maxSelectCount=3`；点第 4 项或从 2 项继续取消时仅 Toast「只能选择2~3项」且 **不下发 241**（logcat 无新帧）。截图 `32-official-anc-sub-limit-toast.png`。
- 场景模式（08）无子项：241 `AA EC F1 00 02 02 08 93` → 2 字节回包 `BB EC F1 00 02 02 08 A4`，官方界面不展开子菜单；恢复无功能 `AA EC F1 00 02 02 01 8C` → `BB EC F1 00 02 02 01 9D`。
- 抓帧后设备原值保持/恢复为：左耳轻触2下=降噪模式（mask 0x13：深度/舒适/降噪关）、左耳轻触3下=场景模式，其余无功能。

### 10.2 本 App 实现与真机对照

| 验证项 | 结果 | 证据 |
|---|---|---|
| 退出重进后回显当前值（问题 2） | 通过 | 首轮新包连接后首页触控摘要直接显示：左耳轻触2下「降噪模式」、轻触3下「场景模式」、右耳均「无功能」，不再整页「未设置」（`30-console-summary-readback-after-restart.png`）；进入编辑页「当前 降噪模式」并展开降噪子项 已选 3/3、勾选深度降噪/舒适降噪/降噪关（`24-console-anc-sub-options.png`）；再次 `am force-stop` 杀进程重启连接后同样回显（`29-console-touch-readback-after-restart.png`） |
| 降噪子项面板（问题 1） | 通过 | 仅左耳轻触2下（降噪模式）行下展开面板，5 个 chip 按 3+2 排列，选中项带橙色描边/浅橙底/勾；标题「降噪子项」+「已选 3/3」（`24-console-anc-sub-options.png`） |
| 已选 3 项继续勾选被拦截 | 通过 | 点「防风噪」：Snackbar「只能选择 2~3 项」，已选仍 3/3、chip 未选中、无 241 下发（`25-console-anc-sub-max-block.png`） |
| 取消已选子项（3→2） | 通过 | 点「舒适降噪」：设备回显 `[01,07,11]`，界面「已选 2/3」，Snackbar「降噪子项：深度降噪/降噪关」（`26-console-anc-sub-two-selected.png`） |
| 已选 2 项继续取消被拦截 | 通过 | 点「降噪关」：Snackbar「只能选择 2~3 项」，已选仍 2/3（`27-console-anc-sub-min-block.png`） |
| 恢复原状态（2→3） | 通过 | 重新点选「舒适降噪」：设备回显 `[01,07,13]`，界面「已选 3/3」，Snackbar「降噪子项：深度降噪/舒适降噪/降噪关」（`28-console-anc-sub-restored.png`） |
| 场景模式顶层切换（2 字节回包解析） | 通过 | 右耳轻触2下切「场景模式」→ Snackbar「触控：右耳·轻触2下 → 场景模式」、不显示降噪子项；再切回「无功能」→ 恢复；设备值还原 |
| 首页摘要只显示动作名 | 通过 | 按用户确认，摘要卡维持「降噪模式」等动作名，不追加子项小字（`30-console-summary-readback-after-restart.png`） |

### 10.3 自动化与文档更新

- `gradlew :app:testDebugUnitTest`：**66 项**全部通过（新增 `TouchModelsTest` 反查/位序/mask 解码 0x13 与 0x19/2~3 校验/子项黄金帧用例、`LolliCommandsTest.parseTapStateFromCapturedFrames` 与子项黄金帧）。
- `gradlew :app:connectedDebugAndroidTest`（NE2210 - 16）：**25 项**全部通过（新增 `touchEdit_ancAction_showsSubPanelWithDeviceMask`、`touchEdit_ancSubToggle_dispatchesOption`、`touchEdit_ancSubChips_busyDisablesAndBlocksCallback`；更新说明文案与 TouchSetting 类型）。
- 文档：`docs/lolli-pro-3i-commands.md` §7/§11 补充 240 回包布局、241 子项写入黄金帧、5 项位序、2~3 约束与场景无子项；`openspec/changes/c1-console-ui/specs/touch-controls/spec.md` 新增当前值回读/降噪子项需求，`specs/device-console-ui/spec.md` 触控编辑页需求与场景同步；`design.md`/`tasks.md` 追加第 12 组。
- 审计：未新增依赖/权限/资源（本轮仅修改 Kotlin 源码与文档）；源码禁词审计仍 0 命中；新图标 `ConsoleIcons.Check` 为自绘矢量。
- 设备还原：左耳轻触2下=降噪模式（深度/舒适/降噪关 3 项，mask 0x13）、左耳轻触3下=场景模式、其余手势无功能；降噪=环境声、场景=音乐、音效=经典、LDAC=关闭LDAC；蓝牙开启；官方 App 已强制停止以让出 SPP，纯耳机 App（EDIFIER Lite debug）保持安装并停留在控制台。

### 10.4 解除 2~3 项限制并验证全选 5 项（按用户要求，2026-12-29 完成）

- 需求：允许把 5 个降噪档位全部设为触控循环（或任意 1~5 项），不沿用官方客户端 2~3 项上限。
- 代码改动：`TouchMap.ANC_SUB_MIN=1 / ANC_SUB_MAX=5`，`isValidAncMask(newMask)` 校验 1~5 项（全选 `0x1F` 合法；取消最后一项提示「至少选择 1 项」不下发）；`AppViewModel.toggleTouchAncSub` 改用新校验；`TouchEditScreen` 计数改「已选 n/5」、说明改「降噪模式可自由选择 1~5 个档位参与触控循环；场景模式及其他动作直接切换。」。
- 自动化：`gradlew :app:testDebugUnitTest` **66 项通过**（`ancToggleValidationAllowsOneToFive` 覆盖 3→4→5 项、`0x1F` 全选与 `AA EC F1 00 03 01 07 1F B1` 写帧、取消最后一项非法）；`ConsoleScreensTest.touchEdit_ancSubPanel_allFiveSelectedSupported` 覆盖 已选 5/5 全选中；`gradlew :app:connectedDebugAndroidTest`（NE2210 - 16）**26 项全部通过**。
- 真机验证（OnePlus NE2210 + Lolli Pro 3i，2026-12-29 06:46–06:48）：
  - 安装新包连接后就绪：编辑页显示「当前 降噪模式 / 已选 3/5」（设备当时为 深度降噪/舒适降噪/防风噪，mask 0x07；`33-console-anc-sub-3of5-before.png`）。
  - 点「防风噪」取消：设备回显 `[01,07,03]` → 已选 2/5，Snackbar「降噪子项：深度降噪/舒适降噪」（`36-console-anc-sub-2of5-toggle.png`），确认超 3 项不再被拦截且以回显为准。
  - 依次点「防风噪」「环境声」「降噪关」：应用按 241 `[01,07,mask]` 依次下发（掩码 0x07→0x0F→0x1F，校验和分别为 `AA EC F1 00 03 01 07 07 99`、`AA EC F1 00 03 01 07 0F A1`、`AA EC F1 00 03 01 07 1F B1`），设备均接受并回显 → 界面 **已选 5/5**、5 个子项全部选中（`34-console-anc-sub-all5-selected.png`）。
  - 杀进程重启后重新连接：240 回读仍为 5 项全选 → 编辑页保持 **已选 5/5**（`35-console-anc-sub-all5-after-restart.png`），证明耳机固件接受并持久化了 `mask=0x1F`（固件本身不限制 3 项，2~3 项只是官方 App 客户端规则）。
- 结论：**全选 5 项写入成功并持久化**；耳机当前保持在 左耳 轻触2下 = 降噪模式（深度降噪/舒适降噪/防风噪/环境声/降噪关 5 项全选，mask 0x1F）。取消最后 1 项的本地拦截由单测覆盖。
