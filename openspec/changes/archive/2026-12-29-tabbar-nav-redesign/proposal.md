# Proposal

## Why

就绪态底部「控制 / 触控」双 Tab 目前沿用 68dp 白条 + 48dp 半屏墨黑块：没有共用轨道、图标只有 17dp、圆角 14dp、左右 18dp 边距与页面 20dp 网格错开 2dp，选中块也没有设计稿中的轻阴影；同时根布局的 `navigationBarsPadding()` 加在白条外层，开启 edge-to-edge 的手势导航真机上白条会停在系统导航区上方，露出一条页面底色。结果就是底栏既比上方内容「小一档」，又像贴在页面底部的按钮而不是 Tab。

经三版视觉稿对比，用户选定**方案 A**（图标在上、文字在下的标准底部导航），并要求把选中背景放大为接近方案 C 的整格胶囊。本次变更把底栏重做为「白底延伸到系统导航区 + 等宽双 Tab + 覆盖整个 Tab 单元的墨黑大胶囊选中态」。

## What Changes

- **底部双 Tab 栏重做（就绪态）**：
  - 满宽白色表面 + 顶部 1dp 分隔线，白色背景延伸至系统导航栏区域底部（手势导航条绘制在白底之上），底部安全区不再由根布局统一裁掉。
  - 两个等宽 Tab 采「图标在上、文字在下」居中排布：图标 22dp、标签 12.5sp 粗体；Tab 单元高 60dp，侧边距 16dp、项间距 8dp（412dp 宽下每项约 186×60dp）。
  - 选中 Tab：整格墨黑全圆角胶囊（高 60dp、圆角 30dp、轻阴影），内部为橙色图标 + 白色标签；未选中 Tab：无背景填充、灰阶图标与文字；同一时刻仅一个选中。
  - 交互语义不变：仍为 `Role.Tab`，保留 `console_tabbar` / `console_tab_control` / `console_tab_touch` 测试 tag、默认选中「控制」、一步切换不重连不下发命令、系统返回优先级不变。
- **系统栏 inset 处理调整**：底部导航栏 inset 从根布局下放到各页面自身——「控制 / 触控」双 Tab 壳层的白条吸收 inset；连接落地页、设置页、底部动作抽屉与 Snackbar 仍按各自底部 inset 保持可点、可见、不被导航条遮挡。
- 触控动作抽屉、Snackbar、页面内容与交互逻辑不变；不新增依赖、权限或官方资源。
- 视觉参考稿：`docs/mockups/tabbar-options/`（方案 A 选中版 + 三方案对比图），实现完成后补充真机 / 模拟器截图与验证记录。

## Capabilities

### New Capabilities

（无）

### Modified Capabilities

- `device-console-ui`：新增「底部双 Tab 视觉与选中态」要求——图标在上文字在下的等宽双 Tab、覆盖整个 Tab 单元的墨黑大胶囊选中态、白色底栏延伸至系统导航栏区域，并保持既有双 Tab 切换、默认 Tab 与返回行为。

## Impact

- 代码（`app/src/main/java/com/kewen/pureheadphone/ui/`）：
  - `components/ConsoleComponents.kt`：重写 `ConsoleTabBar` / `ConsoleTabItem`（等宽双 Tab、图标在上文字在下、整格墨黑胶囊 + 轻阴影、白底吸收底部 inset）。
  - `theme/ConsoleTokens.kt`：调整 `TabBarHeight` / `TabItemHeight` 等底栏 token（新增胶囊高度、圆角、图标尺寸与文字样式常量），清理不再使用的旧 token。
  - `ConsoleApp.kt`：将 `navigationBarsPadding()` 从根 `Box` 下放到落地页 / 设置页 / 抽屉 / Snackbar 等需要的位置；双 Tab 壳层由底栏白底覆盖导航区。
  - `LandingScreen.kt`、`SettingsScreen.kt`、`TouchActionSheet.kt`：仅在需要时补充底部 inset 处理，不改业务逻辑。
- 测试：`app/src/androidTest/.../ConsoleHomeTest.kt` 等双 Tab 用例保持断言通过；按需补充底栏布局 / 选中态断言；JVM 单测预期不变。
- 文档：更新 `README.md` 界面描述与设计资料索引，补充验证记录与截图。
- 非目标：不改协议命令、`AppViewModel`、会话 / 连接状态机；不改控制页 / 触控页内容与信息层次；不做深色主题、横屏 / 平板专用布局；不引入 Material3 默认 `NavigationBar` 或任何新依赖 / 图标库。
