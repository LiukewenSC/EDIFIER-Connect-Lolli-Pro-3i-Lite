# Proposal

## Why

PureHeadphone 已经完成 Lolli Pro 3i 的协议、连接与六项耳机功能移植，但当前界面仍是「6 个底部文字 tab + Material FilterChip/Button」的调试式布局，信息分散、缺乏层次，离可日常使用的产品化界面还有距离。

官方 EDIFIER Connect 首页是「大图 hero + 横向三页轮播 + 设置二级页」，其中场景模式、AI 入口（漫翻译/漫问漫答）和社区/商城/音乐/我的底栏均超出本项目 `app-scope` 且无对应协议能力，逐像素复刻既缺图片资产（规范禁止引用官方 APK 资源）也会产生死入口。经对比三个原创概念稿（C1 一屏控制台 / C2 深色仪表盘 / C3 卡片面板），选定 **C1 一屏控制台**：暖白浅底、细边框白卡、墨黑选中态与信号橙点缀，六项功能与电量全部在一屏内可见、无需横向滑动，完全由 Compose 原生组件与自绘矢量图标实现。

## What Changes

- **BREAKING**（界面导航）：移除现有底部 6 个 tab 导航（`HeadphoneSection`）与 `AppShell.kt` 的调试式面板布局，改为「连接落地页 + C1 一屏控制台 + 两个二级页（触控编辑、设置）」的界面结构。
- 新增 **连接落地页**：未连接 / 连接中 / D8 校验中 / 失败 / 权限被拒 / 自动重连时，以同一视觉语言展示设备名、状态说明、主操作按钮（连接耳机 / 授予附近设备权限 / 重试）与配对、官方 App 占用提示。
- 新增 **C1 一屏控制台**（就绪态首页）：顶栏（设备名、连接状态胶囊、设置齿轮）、三列电量卡、降噪 5 档 tile、**场景模式 3 段选择（音乐 / 游戏 / 空间音效）**、音效 4 个胶囊、LDAC 3 段分段控件、触控左/右耳摘要卡与编辑入口；就绪但某项未读取时显示占位而不编造数值。
- 新增 **场景模式能力与音效联动**：查询/切换场景模式（命令 8/9，回读确认），切换后回读音效；仅「音乐」场景允许调整音效，其余已知场景将音效选项置灰不可点并展示「当前场景模式已是最佳EQ设置，不建议再自行调整。」；设备异常码 07 映射为该官方提示文案；场景未读取时音效保持可点并由设备兜底。
- 新增 **触控编辑页**：左耳/右耳分段切换 +「轻触2下 / 轻触3下 / 长按」分组单选列表，提交逻辑沿用现有 `selectTouch`。
- 新增 **设置页**：设备信息、刷新状态、断开/重新连接（原 `ConnectionPanel` 的连接管理职责迁入此页）；`multipointSupported == true` 时保留双设备连接开关入口，否则不显示（Lolli Pro 3i 实测为不支持）。
- 状态与错误反馈统一为底部 Snackbar；控制操作进行中禁用相关控件并展示进度；底部仅展示「已同步 HH:mm」。
- 建立 C1 设计 token（颜色、字号、圆角、间距）与自绘矢量图标集；不引入官方 APK 资源、不新增任何依赖或权限。
- 新增**应用启动图标**（用户选定方案 E「墨黑降噪靶心」）：Android 自适应图标（墨黑背景色 + 自绘矢量前景「橙色同心环 + 暖白耳豆 + 橙色中心点」+ Android 13 单色主题图标层），在 `AndroidManifest.xml` 声明 `android:icon` / `android:roundIcon`。
- LDAC 维持「点选即下发」语义（不复刻官方「保存」按钮）；协议、命令与会话层行为不变。
- 更新 UI 自动化测试：不再断言 6 个底部 tab，改为覆盖连接落地页、控制台各状态、触控编辑页与设置页，并继续验证禁区入口（社区、商城、登录、AI 等）不出现。

## Capabilities

### New Capabilities

- `device-console-ui`: 纯耳机 App 的界面外壳与设备控制台——连接落地页、C1 一屏控制台（含场景模式选择区）、触控编辑页、设置页、状态与反馈、占位与禁用规则、入口边界（不含社区/商城/登录/AI/独立场景模式页）。
- `scene-mode`: Lolli Pro 3i 场景模式（音乐 / 游戏 / 空间音效）的查询、切换、回读与音效联动规则（非音乐场景锁定音效并提示）。

### Modified Capabilities

- `app-scope`: 「应用仅包含耳机功能入口」补充场景模式（音乐 / 游戏 / 空间音效）为允许的耳机功能入口。

## Impact

- 代码：`app/src/main/java/com/kewen/pureheadphone/AppShell.kt` 重写；新增界面组件、主题与图标文件（`ui/` 包）；`protocol/FrameCodec.kt`、`protocol/LolliCommands.kt`、`protocol/DeviceSnapshot.kt` 增加场景模式命令/解析/归约；`AppViewModel.kt` 增加场景模式状态与 `selectScene`，并做 UI 状态补充（`syncedAt`、`reconnecting`、场景联动所需状态）；`MainActivity.kt` 配合 edge-to-edge 展示。
- 测试：`app/src/androidTest/java/com/kewen/pureheadphone/AppShellUiTest.kt` 重写，新增由状态驱动的 Compose UI 测试（含场景模式与音效置灰联动）；`app/src/test` 新增场景命令/归约/异常码单测，既有单测保持通过。
- 依赖与权限：不变（仅 AndroidX/Compose/Kotlin 协程；仅 `BLUETOOTH_CONNECT` 及低版本限定的 `BLUETOOTH`）。
- 设计参考：`docs/mockups/c1-console.html` / `c1-console.png` / `compare.html`（未跟踪草稿，实现时按需保留或清理）。
- 不涉及：其它协议帧、连接状态机、LDAC 重连协同、触控写入选项集合、双设备能力探测。
