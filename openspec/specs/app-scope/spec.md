# app-scope Specification

## Purpose

约束这个纯耳机 App 的产品与权限边界：只提供 Lolli Pro 3i 的耳机功能，不引入账号、社区、商城、AI 等无关模块，并把系统权限压到 BLE 控制所需的最小集合。

## Requirements

### Requirement: 应用仅包含耳机功能入口
应用 SHALL 只提供耳机连接/状态、降噪与环境声、音效、场景模式（音乐/游戏/空间音效）、解码、双设备连接、触控设置这些功能入口；MUST NOT 包含社区、商城、uni-app/网页容器、账号登录注册、AI 翻译/问答、运动健康、会议记录、桌面小部件、应用内更新等模块。

#### Scenario: 查看主导航
- **WHEN** 用户打开应用
- **THEN** 应用只展示耳机功能相关的界面与入口，不出现社区、商城、登录或 AI 功能入口（控制台场景模式选择区的「音乐」为场景选项，不属于底部导航或音乐内容模块）

### Requirement: 无需账号且离线可用
应用 SHALL 在未登录任何账号、无网络连接的情况下完成设备发现、连接、握手与全部已声明耳机功能的操作。

#### Scenario: 无网络首次使用
- **GIVEN** 设备处于飞行模式或完全没有网络
- **WHEN** 用户打开应用并连接 Lolli Pro 3i
- **THEN** 应用不要求登录或联网，仍可完成连接、握手与已声明功能的读写

### Requirement: 最小权限集合
应用 MUST NOT 申请位置、存储、相机、麦克风、通讯录、电话状态、广告标识符、安装其他应用、悬浮窗、通知、前台服务或网络等与 SPP 耳机控制无关的权限；在 Android 12 及以上 SHALL 只申请 `BLUETOOTH_CONNECT`（不申请 `BLUETOOTH_SCAN`），Android 11 及以下使用旧 `BLUETOOTH` 并在 manifest 中以 `maxSdkVersion=30` 限定。

#### Scenario: 首次启动申请权限
- **WHEN** 用户在 Android 12 及以上设备上首次启动应用
- **THEN** 应用只申请蓝牙连接权限（系统的附近设备权限），不申请位置、附近设备扫描、通知或网络权限

#### Scenario: 拒绝非必需权限
- **WHEN** 审计应用 manifest 声明的权限
- **THEN** manifest 中只有 `BLUETOOTH_CONNECT`、低版本限定（`maxSdkVersion=30`）的 `BLUETOOTH` 以及 AndroidX 自动生成的应用自有 signature 级 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，不存在位置、存储、相机、麦克风、电话状态、AD_ID、INTERNET、REQUEST_INSTALL_PACKAGES、POST_NOTIFICATIONS 等权限

#### Scenario: 不触发扫描权限
- **WHEN** 应用查找目标耳机或建立 SPP 连接
- **THEN** 应用不调用需要 `BLUETOOTH_SCAN` 的 API（如 `cancelDiscovery`、`startDiscovery`、BLE 扫描）

### Requirement: 不捆绑第三方业务 SDK
应用 SHALL 只依赖标准 Android/蓝牙 API 与自行实现的协议逻辑；MUST NOT 集成 DCloud/uni-app、微信/QQ/微博/支付宝登录支付、Umeng 推送统计、高德定位、广告或 AI 翻译等第三方业务 SDK。

#### Scenario: 构建依赖审计
- **WHEN** 审查应用的依赖与打包清单
- **THEN** 不存在上述第三方业务 SDK 及其随附组件或权限
