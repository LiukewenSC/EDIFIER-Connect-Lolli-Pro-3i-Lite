# 依赖审查（任务 2.3）

结论：`debugRuntimeClasspath` 共解析出 108 个唯一 `group:artifact` 模块，全部属于 AndroidX / Jetpack Compose / Kotlin / Kotlin 协程 / Guava / jspecify 等基础运行时；**不含任何被禁止的业务 SDK**。

## 允许清单（白名单）

| 用途 | 依赖 |
|---|---|
| 语言与协程 | `org.jetbrains.kotlin:kotlin-stdlib:2.2.0`、`org.jetbrains.kotlinx:kotlinx-coroutines-*:1.10.2` |
| Compose UI / Material3 | `androidx.compose:compose-bom:2026.06.01`、`androidx.compose.ui:*`（1.11.4）、`androidx.compose.material3:material3:1.4.0`、`androidx.compose.foundation/runtime/animation` |
| Activity / Lifecycle / Core | `androidx.activity:activity-compose:1.11.0`、`androidx.lifecycle:lifecycle-runtime-ktx:2.9.4`、`androidx.core:core-ktx:1.17.0` |
| 测试（仅 test/androidTest 配置） | `junit:junit:4.13.2`、`androidx.compose.ui:ui-test-junit4`、`androidx.test.ext:junit:1.3.0`、`androidx.test:runner:1.7.0` |
| 传递依赖 | 上述库的传递依赖（AndroidX savedstate/annotation/collection/arch/window/tracing/profileinstaller/startup/emoji2/graphics/autofill/concurrent/loader/legacy/print/documentfile/localbroadcastmanager/interpolator/dynamicanimation/customview/transition/versionedparcelable/print 等，`com.google.guava`、`org.jspecify`） |

## 禁止清单（deny-list）

- 官方 App 里的第三方业务/广告/推送/定位/支付/社交/AI SDK 一律禁止：DCloud/uni-app（`com.jbangit.unimini`、`io.dcloud.*`）、Umeng（`com.umeng.*`）、高德（`com.amap.*`）、微信/QQ/微博/支付宝 SDK、华为 HMS/AGC、小米/OPPO/vivo/魅族推送与广告、Google Ads/AD_ID、Firebase Analytics/Crashlytics、腾讯 Bugly、讯飞/百度语音、任何 AI 翻译/大模型 SDK。
- 网络库（OkHttp/Retrofit/WebView 远程内容）不在允许范围：本应用无 `INTERNET` 权限、不联网。
- 蓝牙第三方封装库（FastBle/nRF 等）：不在允许范围，只用系统 `android.bluetooth.*`。

## 验证方法（可复现）

```powershell
./gradlew.bat :app:dependencies --configuration debugRuntimeClasspath --console=plain
```

2026-12-27 执行结果（摘要）：
- 顶层依赖：`kotlin-stdlib:2.2.0`、`compose-bom:2026.06.01`（`ui-tooling 1.11.4`、`ui 1.11.4`、`ui-tooling-preview 1.11.4`、`ui-test-manifest 1.11.4`、`material3 1.4.0`）、`activity-compose:1.11.0`、`lifecycle-runtime-ktx:2.9.4`、`core-ktx:1.17.0`、`kotlinx-coroutines-android:1.10.2`。
- 按 `group:artifact` 去重 108 个；按 `group` 统计最大为 `androidx.compose.*` 系列、`androidx.lifecycle`、`androidx.core`、`org.jetbrains.kotlinx`、`com.google.guava` 等。
- 关键词检索 `dcloud|umeng|amap|alipay|tencent|weibo|huawei|xiaomi|firebase|ads|pangle|bytedance|uni` 命中 0 个业务 SDK（仅命中 Compose 自身的 `androidx.compose.ui:ui-unit`）。
- 运行时权限/属性与 `app-scope` 规格对齐：无 `INTERNET` 权限、无任何第三方 SDK 初始化逻辑。
