# 发布前权限与依赖审计报告（任务 11.2）

- 日期：2026-12-28；产物：`app/build/outputs/apk/debug/app-debug.apk`（debug 包，release 使用同一 manifest/依赖）。

## 权限（`aapt2 dump permissions` 原文）
```
package: com.kewen.pureheadphone
uses-permission: name='android.permission.BLUETOOTH_CONNECT'
uses-permission: name='android.permission.BLUETOOTH' maxSdkVersion='30'
permission: com.kewen.pureheadphone.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
uses-permission: name='com.kewen.pureheadphone.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
```
- 除 AndroidX 自动生成的应用自有 signature 级 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` 外，只有 `BLUETOOTH_CONNECT` 与 `BLUETOOTH(maxSdk=30)`；无 INTERNET / 位置 / 扫描 / 通知 / 存储 / 相机 / 麦克风 / 电话状态 / AD_ID / 安装应用等。
- 单测 `ManifestPermissionsTest`（4 项）对合并 manifest 做同样断言并通过。

## 依赖（`./gradlew :app:dependencies --configuration debugRuntimeClasspath`）
- 解析模块 108 个（AndroidX/Compose/Kotlin/协程/Guava/jspecify 等基础库；见 `docs/dependencies.md`）。
- 关键词检索 `dcloud|umeng|amap|alipay|wechat|tencent|weibo|huawei|xiaomi|firebase|pangle|bytedance|ads|uni-app|okhttp|retrofit`：**0 命中**。
- 结论：零违规。
