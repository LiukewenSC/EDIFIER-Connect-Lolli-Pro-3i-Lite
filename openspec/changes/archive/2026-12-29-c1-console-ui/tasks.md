# Tasks

## 1. 设计 token、图标与基础组件

- [x] 1.1 新增 `ui/theme/ConsoleTokens.kt`：落地 C1 颜色、字号、尺寸与圆角 token（design.md §4 表格）及浅色 `MaterialTheme` 包装，固定浅色不跟随系统深色。验证：`gradlew :app:compileDebugKotlin` 通过，token 取值与 design.md 表格逐项一致。
- [x] 1.2 新增 `ui/icons/ConsoleIcons.kt`：以 `ImageVector.Builder` 自绘降噪 5 图标（`AncDeep`/`AncComfort`/`AncWind`/`AncAmbient`/`AncOff`）与 `Gear`/`ArrowBack`/`ChevronRight`/`Refresh`/`Power`/`Warning`/`Earbuds`，路径对照 `docs/mockups/c1-console.html` 的 SVG，不引入 `material-icons-extended`。验证：编译通过；`@Preview` 或真机渲染目视核对图标形状与示意稿一致；`git status` 确认无新增 drawable 资源文件。
- [x] 1.3 新增 `ui/components/ConsoleComponents.kt`：实现 `StatusPill`、`SelectTile`、`PillOption`、`SegmentedControl`、`SectionHeader`、`ConsoleCard`、`PrimaryButton` 等无状态组件，选中组统一 `selectableGroup()` + `selectable(role = Role.RadioButton)`，触控热区不小于 48dp，并支持统一 `testTag`。验证：`gradlew :app:compileDebugKotlin` 通过；组件在后续 Compose UI 测试中被断言选中态与点击回调。

## 2. ViewModel 界面状态补充

- [x] 2.1 在 `AppViewModel` 中新增 `StatusEvent(seq, text)` 与 `statusEvent: StateFlow<StatusEvent?>`，把现有 `_status.value = ...` 全部收敛到私有 `setStatus(text)`（保留 `_status` 供落地页内联展示），保证连续两次相同文案也发射新事件。验证：`gradlew :app:testDebugUnitTest` 既有单测通过；真机连续两次选择同一降噪档位时 Snackbar 每次都提示。
- [x] 2.2 在 `AppViewModel` 中新增 `syncedAt: StateFlow<Long?>`（`refreshAll` 成功后更新，`connect()` 开始与 `disconnect()` 时清空）与 `reconnecting: StateFlow<Boolean>`（`scheduleAutoReconnect` 循环期间为 true，成功/耗尽/用户断开时为 false），并新增纯函数 `formatSyncedAt(epochMillis): String` 输出 `HH:mm`；不修改任何现有公共方法签名与协议逻辑。验证：新增 `formatSyncedAt` 的 JVM 单测（含跨时区/零点取整用例）与既有 52 项单测全部通过。

## 3. 连接落地页与根壳层

- [x] 3.1 实现 `ui/LandingScreen.kt`（无状态 `LandingScreen(state, onPrimary, onRequestPermission, onOpenSettings)`）：按 design.md §7 映射未连接/无权限/自动重连/连接中/D8 校验中/失败的按钮文案、禁用态、进度指示与说明，沿用 C1 token，提供 `landing_root`、`landing_primary`、`landing_status` tag。验证：`ConsoleScreensTest` 的落地页用例断言各状态主按钮文案与禁用态以及「请先在系统蓝牙中配对」等说明可见。
- [x] 3.2 实现 `ui/ConsoleApp.kt` 根分流（`ready` 为 true 进入控制台壳层，否则落地页）、`SnackbarHost` 收集 `statusEvent`（新事件先 dismiss 当前再展示最新）并接入路由 `ConsoleRoute`（`Console`/`TouchEdit`/`Settings`，`BackHandler` 返回首页，断连自动回落地页）；`MainActivity` 开启 `enableEdgeToEdge()` 并应用状态栏/导航栏 insets；将 `AppShell.kt` 改为委托 `ConsoleApp` 并删除 `HeadphoneSection` 与旧六个 Panel。验证：`gradlew :app:assembleDebug` 通过；`AppShellUiTest` 重写后通过。
- [x] 3.3 重写 `AppShellUiTest.kt`：断言启动后落地页可见（`landing_root`、`landing_primary` 存在且含「Lolli Pro 3i」），不再引用 `HeadphoneSection` 与 `nav_*`，并继续断言禁区文案（社区、商城、登录、注册、漫翻译、漫问漫答、AI、购物、直播、帖子、论坛）出现 0 次。验证：`gradlew :app:connectedDebugAndroidTest`（OnePlus NE2210）通过。

## 4. C1 一屏控制台

- [x] 4.1 实现 `ui/ConsoleScreen.kt` 顶栏（kicker「PURE HEADPHONE」、设备名、`StatusPill` 已连接、设置齿轮 `settings_entry`）与电量卡（三列：左耳/右耳/充电盒，离线为灰字+虚线轨道，`battery == null` 显示「—」）。验证：`ConsoleScreensTest` 断言 `console_status_pill`、`battery_card` 在示例数据下显示「左耳 100%」「右耳 100%」「充电盒 离线」，空电量显示占位。
- [x] 4.2 实现降噪区（5 个 `SelectTile`、标题右侧「当前 <档位>」/「未读取」、点选回调、busy 禁用）与音效区（4 个 `PillOption`、选中态、未读取占位、回调）。验证：`ConsoleScreensTest` 断言同一时间仅一个 tile/胶囊选中、点选触发对应 `AncMode`/`EqPreset` 回调、值为 null 时显示「未读取」且无选中、`busy = true` 时点击不触发回调。
- [x] 4.3 实现 LDAC 区（3 段 `SegmentedControl`：关闭 / 44.1/48kHz / 96kHz，点选即回调，无「保存」按钮）与触控摘要卡（左右两列各 3 行、未知值显示「未设置」、`touch_edit_entry` 触发编辑回调）及底部「已同步 HH:mm」纯文本（`sync_label`，无点击行为）。验证：`ConsoleScreensTest` 断言页面不存在「保存」文本节点、点选触发对应 `LdacOption` 回调、点击摘要行不触发修改回调、`sync_label` 文案正确且无 click action。
- [x] 4.4 在 `ConsoleApp` 组装 `ConsoleUiState`，接入 `viewModel.selectAnc/selectEq/selectLdac` 与编辑/设置路由；在 412x915 与 360dp 宽视口核对一屏布局与换行。验证：`ConsoleScreensTest` 全量通过；真机或模拟器截图与 `docs/mockups/c1-console.png` 对照，六项功能与电量在就绪首页一屏内无需横滑可见；真机完成降噪/音效/LDAC 切换且选中态以回读为准。

## 5. 触控编辑页

- [x] 5.1 实现 `ui/TouchEditScreen.kt`：顶栏返回+标题「触控」、左耳/右耳分段（默认左耳）、「轻触2下 / 轻触3下 / 长按」三组各 9 个动作的单选列表（右侧单选圈、选中加粗）、缺失值显示「未设置」、底部说明「降噪模式 / 场景模式子项首版不提供」，并接入 `viewModel.selectTouch`；`busy` 或未就绪时选项禁用、返回始终可用。验证：`ConsoleScreensTest` 断言每组 9 个选项文案齐全、切换右耳生效、点选触发 `(EarSide, TouchGesture, TouchAction)` 回调、busy 时不触发回调。
- [x] 5.2 接入首页触控摘要与编辑页联动：真机修改左耳「轻触2下」为「播放/暂停」，返回首页确认摘要同步更新；再触发一次设备拒绝或超时场景，确认选中项保持原值且底部出现 Snackbar。验证：真机回归结果与截图记入验证文档（见 7.2）。

## 6. 设置页与双设备入口

- [x] 6.1 实现 `ui/SettingsScreen.kt`：顶栏返回+标题「设置」、设备信息卡（设备名、「已连接并就绪」等状态文案、已同步时间/「尚未同步」）、「刷新状态」与「断开」操作、未连接时的「连接耳机」入口、页脚「纯耳机 · 离线可用」；不出现网络/更新/账号/商城类入口。验证：`ConsoleScreensTest` 断言 `settings_refresh`/`settings_disconnect` 回调触发、不可用时禁用、页面无禁区文案。
- [x] 6.2 接入双设备卡片：仅 `multipointSupported == true` 时渲染开关并调用 `viewModel.setMultipoint(!on)`，`false`/`null` 时整卡不组合、不显示不支持文案。验证：`ConsoleScreensTest` 断言 `multipointSupported = false/null` 时无 `multipoint_toggle` 节点，`true` 时节点存在且切换触发回调。
- [x] 6.3 在控制台顶栏与落地页均接入设置入口与本地路由，并把 `refresh()`、`disconnect()`、`connect()` 回调接到 `SettingsScreen`/`LandingScreen`。验证：`ConsoleScreensTest` 路由相关用例通过；真机验证设置页「刷新状态」更新同步时间、「断开」回到落地页且不再自动重连、「连接耳机」重新连接后回到控制台首页。

## 7. 集成回归与审计

- [x] 7.1 运行 `gradlew :app:testDebugUnitTest`（既有 52 项 + 新增单测）与 `gradlew :app:connectedDebugAndroidTest`（OnePlus NE2210），确认全部通过且无既有功能回归。验证：命令输出与通过计数记入验证文档。
- [x] 7.2 真机端到端回归：飞行模式下打开应用 -> 授权附近设备权限 -> 连接并 D8 校验 -> 一屏控制台 -> 降噪 5 档与未佩戴异常提示 -> 音效 4 档 -> LDAC 切换（重连回读）-> 触控编辑 -> 设置刷新/断开/重连 -> 断连自动重连落地页；按 `specs/device-console-ui/spec.md` 场景逐项记录到 `docs/verification-c1-console-ui.md`，附控制台、触控编辑、设置页、落地页截图。验证：文档中每个场景均有通过记录与证据。
- [x] 7.3 入口与资源审计：检查 `git status`/依赖树/manifest 与变更前一致（无新增依赖、权限与资源文件）、无官方 APK 资源，并逐页确认不存在社区、商城、音乐、我的、登录/注册、漫翻译、漫问漫答、AI、独立场景模式页/入口、应用内更新（触控动作选项「场景模式」除外）；结果记入 `docs/verification-c1-console-ui.md`。验证：审计结论为零违规。

## 8. 场景模式与音效联动（2026-12-28 追加）

- [x] 8.1 协议层：`ProtocolConstants` 新增 `CMD_GAME_STATE_QUERY = 0x08`、`CMD_GAME_STATE_SET = 0x09`；`LolliCommands` 新增 `SceneMode`（0=音乐/1=游戏/2=空间音效）、`gameStateQuery()`、`setScene(target)`（payload `[目标rr]`）、`parseGameState(payload)`、`parseSceneRr(payload)`、`isEqUnavailable(payload)`，`deviceExceptionMessage` 增加异常码 `07` →「当前场景模式已是最佳EQ设置，不建议再自行调整。」；`DeviceSnapshot` 增加 `scene` 并归约处理命令 8/9 帧与 213=`0xFF`（eq 置空）。验证：`LolliCommandsTest` 增加场景查询/设置黄金帧（`AA EC 09 00 01 01 A1` 等）、解析与异常 07 单测，`DeviceSnapshotReducerTest` 增加场景归约与 eq 0xFF 单测，`gradlew :app:testDebugUnitTest` 全部通过。
- [x] 8.2 ViewModel：新增 `scene: StateFlow<SceneMode?>` 并纳入 `snapshot()/applySnapshot`；`refreshAll` 增加 `queryScene`；`onEvent` 处理命令 8/9 帧并回查音效 213；新增 `selectScene(target)`（同值不重复下发仅提示；命令 9 → 回读 8 → 成功再回读 213；失败/超时/回读不一致保持原场景并提示）。验证：编译与 JVM 单测通过；行为由 9.1 真机复核。
- [x] 8.3 UI：`ConsoleUiState` 增加 `scene`；`ConsoleScreen` 在降噪与音效之间新增「场景模式」3 段选择（`scene_MUSIC`/`scene_GAME`/`scene_SPACE`、`onScene` 回调）；音效区联动：已知非音乐场景时 4 个音效胶囊禁用置灰并显示 `eq_lock_notice`「当前场景模式已是最佳EQ设置，不建议再自行调整。」，音乐或未读取时保持可点；`ConsoleApp` 接线 `viewModel.scene` 与 `selectScene`。验证：`ConsoleScreensTest` 更新未读取计数并新增场景选中/回调、游戏与空间音效置灰与提示、切回音乐恢复、未读取仍可点、busy 禁用等用例，`gradlew :app:connectedDebugAndroidTest` 全部通过。
- [x] 8.4 文档：更新 `docs/lolli-pro-3i-commands.md` 增加场景模式（命令 8/9）请求/回包表、黄金帧、scene rr 映射与异常码 07 说明。验证：文档帧样例与单测/真机实测一致。

## 9. 场景模式真机验证

- [x] 9.1 真机验证场景模式链路：连接后读取当前场景（音乐）；依次切换 游戏 → 空间音效 → 音乐，确认命中命令 9 `[当前rr, 目标rr]` 与命令 8 回读结果，记录界面选中态/Snackbar/截图；同时验证游戏/空间音效下音效 4 胶囊置灰且显示说明文案、点击不触发命令，切回音乐后恢复可点并可正常切换音效。
- [x] 9.2 真机验证边角分支：重复点选当前已选场景不发送命令 9 仅提示；切换场景后音效值回读显示为设备实际值；断连/重连后场景与音效状态显示正确；如设备可触发异常 07 记录提示文案。验证：真机记录与截图。
- [x] 9.3 重新运行 `gradlew :app:testDebugUnitTest`（含新增单测）与 `gradlew :app:connectedDebugAndroidTest`（含新增 UI 用例）并全部通过；在 `docs/verification-c1-console-ui.md` 追加「场景模式与音效联动」验证章节与截图；更新入口边界审计说明（「音乐」仅作为场景选项出现）。验证：文档记录与新测试计数一致，审计零违规。

## 10. 应用启动图标（2026-12-28 追加，方案 E）

- [x] 10.1 按用户选定的 E 方案（墨黑底 + 橙色同心环 + 居中耳豆）创建自适应图标资源：`res/values/colors.xml`、`res/drawable/ic_launcher_foreground.xml`、`res/drawable/ic_launcher_monochrome.xml`、`res/mipmap-anydpi-v26/ic_launcher.xml`、`res/mipmap-anydpi-v26/ic_launcher_round.xml`，并在 `AndroidManifest.xml` 的 `<application>` 声明 `android:icon` 与 `android:roundIcon`。验证：`gradlew :app:assembleDebug` 与 `gradlew :app:testDebugUnitTest`（含 `ManifestPermissionsTest`，59 项）通过；resources 仅新增上述自绘矢量文件。
- [x] 10.2 真机安装并在桌面核对图标渲染，归档截图 `docs/captures/c1-console-ui/21-launcher-icon-e.png`，在 `docs/verification-c1-console-ui.md` 追加应用图标验证章节并更新审计说明。验证：桌面圆角方形遮罩下墨黑底 / 橙色双环 / 暖白耳豆 / 橙点显示正确，无新增权限或依赖。

## 11. 应用名称改为 EDIFIER Lite（2026-12-28 追加）

- [x] 11.1 `AndroidManifest.xml` 的 `android:label` 改为 `EDIFIER Lite`；应用内品牌文案同步：`ConsoleScreen`/`LandingScreen` 顶栏 kicker 改为 `EDIFIER LITE`，`LandingScreen`/`SettingsScreen` 页脚改为 `EDIFIER Lite · 离线可用`；更新 `AppShellUiTest` 与 `ConsoleScreensTest` 的页脚断言。验证：`gradlew :app:testDebugUnitTest`（59 项）与 `gradlew :app:connectedDebugAndroidTest`（22 项）全部通过。
- [x] 11.2 真机安装并核对：桌面图标名称显示「EDIFIER Lite」、应用内顶栏/页脚显示新文案；截图归档 `docs/captures/c1-console-ui/22-launcher-edifier-lite.png` 与 `23-console-edifier-lite.png`，并在 `docs/verification-c1-console-ui.md` 追加应用名称验证章节。验证：截图与文档记录一致。

## 12. 触控当前值回读与降噪子项（2026-12-28 追加）

- [x] 12.1 真机抓帧确认协议（只读观察官方 App `BTConnect` logcat + 界面截图）：240 回包 `[group, class1, class2?]`（`02 01 00`/`04 01 00`/`09 01 00`）；降噪模式 241 顶层 `[ci, 07]` 回 3 字节 `[ci, 07, mask]`；子项写入 `[ci, 07, mask]` 黄金帧（`AA EC F1 00 03 01 07 03 95` / `... 07 11 A3` / `... 07 13 A5`）；5 项位序（深度/舒适/防风/环境/关）；官方限制「只能选择2~3项」且越界不下发；场景模式无子项（2 字节回包 `[02, 08]`）。验证：抓帧记录写入 `docs/lolli-pro-3i-commands.md` §7/§11，官方子项 UI 与限制 Toast 截图归档 `31-official-anc-sub-panel.png`/`32-official-anc-sub-limit-toast.png`；结束后将设备恢复原值（左耳轻触2下=降噪模式 mask 0x13，其余无功能）。
- [x] 12.2 协议与模型：`TouchModels.kt` 增加 `TouchSetting`、`AncTouchOption`（bit0..4 ↔ `AncMode`）、`TouchMap.sideGestureOf/key/setAncSubFrame/ancSelected/ancSelectedCount/ancLabels/toggleAncMask/isValidAncMaskChange` 与 `ANC_SUB_MIN=2/ANC_SUB_MAX=3`；`LolliCommands` 增加 `tapSetAncSub` 与 `parseTapState`（含 `TapState`）。验证：`TouchModelsTest` 新增反查/位序/mask 解码/2~3 校验/子项黄金帧用例，`LolliCommandsTest` 新增真机回包与子项黄金帧/非法回包用例；`gradlew :app:testDebugUnitTest` 全部通过（66 项）。
- [x] 12.3 ViewModel：`_touchValues` 改为 `Map<String, TouchSetting>`；`refreshAll` 增加 `queryTouch`（6 个 combineIndex 依次 240、1.2s 超时、失败静默跳过、聚合替换）；`connect/disconnect/Disconnected` 清空旧值；`onEvent` 处理 240/241 帧；`selectTouch` 按回包记录；新增 `toggleTouchAncSub`（2~3 本地拦截 + 241 子项写入 + 按回显更新 + 失败保持原值）。验证：编译通过；真机连接后首页触控摘要直接显示设备真实配置（左耳 轻触2下=降噪模式、轻触3下=场景模式、右耳=无功能）。
- [x] 12.4 UI：`TouchEditScreen` 支持 `Map<String, TouchSetting>` 与 `onToggleAncSub`，当前动作=降噪模式时在选项下方展开 `AncSubPanel`（5 子项 chip、已选 n/3、48dp、Checkbox 语义、busy 禁用），说明文案更新；`ConsoleScreen` 摘要只显示动作名；`ConsoleApp` 接线 `toggleTouchAncSub`。验证：`ConsoleScreensTest` 新增/更新用例（子项面板显示 3/5 选中、切右耳隐藏、点击回调、busy 禁用不触发）共 25 项仪器测试全部通过；真机截图 `24-console-anc-sub-options.png`。
- [x] 12.5 真机端到端验证：退出重进后重新连接，首页触控摘要与编辑页直接回显设备当前值（`30-console-summary-readback-after-restart.png`、`29-console-touch-readback-after-restart.png`）；3 项时点防风噪被拦截并提示「只能选择 2~3 项」不改变状态（`25-console-anc-sub-max-block.png`）；取消舒适降噪成功变为 2/3（`26-console-anc-sub-two-selected.png`）；2 项时点降噪关被拦截（`27-console-anc-sub-min-block.png`）；补选舒适降噪恢复 3/3（`28-console-anc-sub-restored.png`）；右耳轻触2下切换场景模式再恢复无功能成功且不显示子项。验证：`docs/verification-c1-console-ui.md` §12 记录与截图。
- [x] 12.6 规范与文档：更新 `specs/device-console-ui/spec.md` 触控编辑页需求/场景、新增 `specs/touch-controls/spec.md`（当前值回读 + 降噪子项 5 选 2~3）、`design.md` 追加决策、`docs/lolli-pro-3i-commands.md` §7/§11、`docs/verification-c1-console-ui.md` §12、`README.md` 触控说明。验证：`openspec validate c1-console-ui --strict` 通过；文档帧样例与抓帧一致。

## 13. 解除降噪子项 2~3 项限制（2026-12-28 追加，用户要求 5 项全可选）

- [x] 13.1 解除本地限制：`TouchMap.ANC_SUB_MIN=1 / ANC_SUB_MAX=5`，`isValidAncMask(newMask)` 允许 1~5 项（含全选 0x1F），仅拦截取消最后一项（提示「至少选择 1 项」）；`AppViewModel.toggleTouchAncSub` 改用新校验；`TouchEditScreen` 计数文案改「已选 n/5」、说明改「降噪模式可自由选择 1~5 个档位参与触控循环；场景模式及其他动作直接切换。」。验证：`TouchModelsTest.ancToggleValidationAllowsOneToFive`（含 0x1F 全选与 `AA EC F1 00 03 01 07 1F B1` 黄金帧）、`ConsoleScreensTest.touchEdit_ancSubPanel_allFiveSelectedSupported`（已选 5/5 全选中）通过。
- [x] 13.2 自动化：`gradlew :app:testDebugUnitTest` 66 项通过、`assembleDebug` 与 `compileDebugAndroidTestKotlin` 通过。
- [x] 13.3 真机验证固件是否接受全选 mask=0x1F：手机 adb 连接后安装新包 → 连接 → 编辑页依次勾选「防风噪」「环境声」到 已选 5/5（下发 `AA EC F1 00 03 01 07 17 ...`、`... 1F B1`）→ 观察设备回包/是否报异常/回显是否保持 0x1F；杀进程重启重连后由 240 回读确认持久化；若固件拒绝或钳制则记录实际回显并据实调整（可能回退上限）。验证：真机截图与 `docs/verification-c1-console-ui.md` §10.4 记录。
- [x] 13.4 真机验证通过后：更新 `docs/lolli-pro-3i-commands.md` §11、`design.md`、验证文档 §10.4 与 `ConsoleScreensTest` 计数，重跑 `connectedDebugAndroidTest`。验证：文档与测试记录一致、`openspec validate --strict` 通过。

## Workflow follow-up

- 评审与真机回归通过后运行 `openspec archive c1-console-ui` 归档本变更并同步 `device-console-ui` 主规范。
- 确认 `docs/mockups/` 草稿（`c1-console.html/png`、`c2-dark-deck.html/png`、`c3-bento.html/png`、`compare.html`）保留作设计参照或清理。
