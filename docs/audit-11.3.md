# 范围审计报告（任务 11.3）

- 日期：2026-12-28；设备 OnePlus NE2210 / Android 16；`com.kewen.pureheadphone` debug 包 + `AppShellUiTest`。

## 路由/界面清单
- `HeadphoneSection` 枚举仅 6 个：`CONNECTION`（连接/状态）、`NOISE_CONTROL`（降噪）、`SOUND_EFFECTS`（音效）、`AUDIO_CODEC`（解码）、`MULTIPOINT`（双设备）、`TOUCH`（触控）。
- 无其它 Activity/路由（AndroidManifest 只有 `MainActivity` 一个 exported launcher Activity）；无双设备/社区/商城/账号/AI/OTA/小部件页面。
- 连接后探测到 Lolli Pro 3i 不支持双设备时，`MULTIPOINT` 导航项按规格动态隐藏。

## 自动验证
`AppShellUiTest`（真机 instrumentation）：
- `sixSectionsVisible_andForbiddenEntriesAbsent`：启动时 6 个分区入口均可见（双设备未探测前仍展示），且不存在「社区/商城/登录/注册/漫翻译/漫问漫答/AI/购物/直播/帖子/论坛」任何文本节点；
- `clickingEachSectionShowsItsTitle`：逐一点击分区，标题与 `HeadphoneSection.title` 一致。
- 执行结果：`OK (2 tests)`。
- 说明：MANIFEST/导航无其它入口，已满足「界面与路由仅存在耳机功能入口」。
