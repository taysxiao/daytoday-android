# Day to Day · Android（非官方适配版）

[![Android CI](https://github.com/taysxiao/daytoday-android/actions/workflows/android.yml/badge.svg)](https://github.com/taysxiao/daytoday-android/actions/workflows/android.yml)
[![Latest release](https://img.shields.io/github/v/release/taysxiao/daytoday-android?label=release)](https://github.com/taysxiao/daytoday-android/releases)

**仓库：** <https://github.com/taysxiao/daytoday-android>  
**直接下载 APK：** [DayToDay-Android-1.0.1-unofficial.apk](https://github.com/taysxiao/daytoday-android/releases/latest/download/DayToDay-Android-1.0.1-unofficial.apk)

把 iOS 上 **Day to Day: To do, and done 1.0.1** 做成了原生 Android 应用：每天用一句话写下醒来的天气、想做的事和别忘了的事；做完就点掉，句子慢慢落成一小片天空。

> **非官方项目**。原 App 为 Muhammad Raufan Yusup 的作品（App Store ID `6843531792`，Bundle `app.daytoday.DayToDay`）。截至 2026-12-18，官网的 Android 还在 waitlist，没有官方安卓包。本仓库是独立、净室式的 Android 适配，与原设计者无隶属关系，也不包含 iOS 二进制、原始图标或专有素材。

## 为什么可以直接在 GitHub 里构建

不需要在本机安装 JDK、Gradle、Android Studio 或 Android SDK。把源码推到 GitHub 后，[`.github/workflows/android.yml`](.github/workflows/android.yml) 会：

1. 在 `ubuntu-latest` 上装 Temurin JDK 17 和 Android SDK 35；
2. 运行 JVM 单元测试（`testDebugUnitTest`）；
3. 构建 debug 与可用 debug key 直接安装的 release APK；
4. 把 `app-debug.apk` 和 `app-release.apk` 上传为 workflow artifact；
5. 推送 `v*` 标签时自动创建 GitHub Release 并附上 `DayToDay-Android-1.0.1-unofficial.apk`。

也可以在 Actions 页面点 **Run workflow** 手动触发。另有 [`emulator-smoke.yml`](.github/workflows/emulator-smoke.yml) 会临时启动 Android 14 模拟器、安装 debug APK、用 `seed_demo` 载入示例数据、截四张真实 Android 截图并检查 `FATAL EXCEPTION`。

截至 2026-12-18，`Android CI`（28 个 JVM 单测 + debug/release APK）、`Emulator smoke & screenshots` 和 `v1.0.1-android.1` 的 Release 发布均已在本仓库线上跑通；下面的截图就是模拟器 job 的产物。

## 真实 Android 截图

截图来自 GitHub Actions 的 Android 14（API 34）Pixel 6 模拟器，不是 iOS 宣传图：

| Today | Before 小天空日历 | 昨天（仍在开放窗口） | 添加事项 |
| --- | --- | --- | --- |
| ![Today](docs/screenshots/today.png) | ![Before](docs/screenshots/before.png) | ![Settled day](docs/screenshots/day-detail.png) | ![Composer](docs/screenshots/composer.png) |

## 功能

| 模块 | Android 版做了什么 |
| --- | --- |
| **Today** | 七种天气、自动拼成的一句话、完成时划过的墨线、每完成一件事天空就升高一点、随时间的暖色天空与细颗粒、底部大号 `+`。 |
| **4 点换日** | 逻辑上的一天从 04:00 开始。昨天未完成的“想做”会留到今天早上，可选 **带到今天 / 做了 / 放下**；再早的日子自动放开，不制造待办堆积。 |
| **Before 日历** | 只排到今天；已写日子变成 OKLab 155° 渐变的小天空，按晨间和晚间天气混合；点开是过去时的句子与落定时间。 |
| **回望** | 过去不能重写；可以给任意过去的一天补一条带日期的“回望”。昨天在当天内仍可点掉未完成项或长按改错字。 |
| **添加 / 语音** | 点 `+` 打开输入面板：想做/别忘了、自动图标、可选时间；长按 `+` 调起系统语音识别，一句话里说几件事会拆成多条。 |
| **提醒** | 可选早间/晚间轻声提醒（每天最多两次），晚间的话可以自己写；带时间的事项默认提前 15 分钟提醒。用 WorkManager 持久化，不请求精确闹钟。 |
| **桌件 / 快捷方式** | 桌面 Widget 显示今天的一句话，能直接点事项完成；长按应用图标有 “Add to today”。 |
| **外观与无障碍** | 自动（日/夜）、浅色、墨黑；可关轻触反馈；跟随系统字体大小；给主要图标与事项提供读屏标签。 |
| **三语** | English / 简体中文 / 日本語，可在设置里覆盖系统语言。 |
| **数据** | 无账号、无统计、无网络权限；本地 JSON + Android Auto Backup；可导出 Markdown、导出/导入 Android JSON 备份；内置演示数据。 |

## 下载与安装

直接下载：[DayToDay-Android-1.0.1-unofficial.apk](https://github.com/taysxiao/daytoday-android/releases/latest/download/DayToDay-Android-1.0.1-unofficial.apk)；也可以到 **Actions → Android CI → 最新一次运行 → Artifacts** 下载 `daytoday-android-apks`。

```sh
adb install -r DayToDay-Android-1.0.1-unofficial.apk
```

- 包名：`dev.daytoday.android`
- 版本：`1.0.1-android.1`（对应上游 iOS `1.0.1`）
- 最低 Android：8.0（API 26），targetSdk 35
- CI 的 release APK 用标准 Android debug key 签名，只用于直接安装；如需上架请换自己的私有 keystore。

## 截图 / 快速预览

本地或模拟器可以显式载入演示数据（不会在正常首次启动时自动填充）：

```sh
adb shell am force-stop dev.daytoday.android
adb shell am start -n dev.daytoday.android/.MainActivity --ez seed_demo true
```

截图脚本用的可选 extra：

| Extra | 作用 |
| --- | --- |
| `--ez seed_demo true` | 仅在本地还没有任何日子时载入一组示例，含示例 Today |
| `--ez open_before true` | 直接打开 Before 日历 |
| `--ei open_day_offset 2` | 打开 2 天前的已落定详情 |
| `--ez open_composer true` | 打开添加事项面板 |

> 这些 extra 只用于演示/截图；日常启动不会注入示例内容。

## 逆向依据（没有 IPA，也能把行为讲清楚）

详见 [docs/REVERSE_ENGINEERING.md](docs/REVERSE_ENGINEERING.md)。核心事实：

- 目标确认为 **Day to Day: To do, and done**（1.0.1，iOS 26+，App Store ID `6843531792`），不是同名的 Match 3 或 Journal；官网页明确仍挂着 Android waitlist。
- 没有拿到、也没有声称分析过加密的 App Store IPA。实际依据是 App Store 实时元数据/7 张高清截图、官网产品说明，以及公开的站点源码 `muhraufan/daytoday-site@d2a7cec`。站点脚本自己注明它把 App 的 `Sky.swift` 调色、OKLab、`Grammar.swift` 句法、`Daylight.tone` 与 4×3 天空网格移植到了网页，因此这些规则有公开、可核对的一手来源。
- 调色板、OKLab 混合、155° 日历渐变、跨词划线、4 点换日、过去时语法、昨天三种处理方式，均已做成可测试的 Kotlin 逻辑；测试在每次 CI 构建前执行。
- 无法从公开来源确定的 iOS 内部结构（SwiftUI 层级、私有存储格式、CloudKit、StoreKit）没有假装还原；Android 侧使用本地 JSON 数据模型，不承诺直接读取 iOS 备份。详见“差异与限制”。

## 与原版的差异

- 这是 Android 原生实现，不是把 iOS 二进制包一层模拟器；界面按截图和公开设计 token 重排，动效用 Compose 近似，不保证逐帧一致。
- **iCloud 同步 → Android Auto Backup**；没有账户系统。JSON 是此适配版自己的格式。
- **锁屏 Widget** 在 Android 上并非跨厂商通用能力；这里提供桌面 Widget + 启动器快捷方式。
- 原版提到的 Supporter Pack / 付费墙/购买不在此适配版里：没有付费，也没有任何应用内购买。
- 语音识别依赖系统识别服务；没有识别服务时可以直接输入。
- WorkManager 提醒可能受 Doze/厂商省电影响而晚几分钟，不是闹钟级的精确提醒。
- 图标是重新画的非官方图标（见 `assets-src/icon-preview.png`），不是原 App 图标；天气/事项小图标使用 MIT 的 Reicon 路径，来自公开站点 `art.js`。
- App 里关于页的“Source & issues”链接指向本仓库：<https://github.com/taysxiao/daytoday-android>（由 `gradle.properties` 的 `projectUrl` 写入 `BuildConfig`）。

## 隐私

- 没有 `INTERNET` 权限；应用自身不发网络请求、不接统计/崩溃 SDK、不登录。
- 全部内容在本机 `SharedPreferences` 的一个 JSON 文档里；JSON/Markdown 导出只在用户主动选择保存位置时写出。
- 语音由系统 `RecognizerIntent` 界面处理，应用只接收识别后的文字；是否存在网络识别由系统设置决定。
- Android Auto Backup 是否上传到用户自己的 Google 备份由系统与用户设置决定；可在系统里关闭。

## 工程结构

```text
app/src/main/java/dev/daytoday/android/
  MainActivity.kt              入口、edge-to-edge、快捷方式/截图 extra
  DayViewModel.kt              状态、30s tick、提醒副作用
  engine/
    SkyMath.kt                 调色板、OKLab、网格、日光色调、日历渐变
    DayLogic.kt                4 点换日、文本/语音解析、时间、图标猜测
    SentenceBuilder.kt         两时态三语言句子与逐词 token
    DayStateRules.kt           昨日未决、落定、旧日放开
  data/
    DataCodec.kt               JSON schema、校验、Markdown 导出
    DayStore.kt                SharedPreferences 封装
    DayRepository.kt           本地唯一数据源
    DemoData.kt                确定性示例数据
  ui/
    Theme.kt, UiStrings.kt     设计 token、三语
    Components.kt              Reicon 绘制、天空 Canvas、句子 FlowRow、徽章
    TodayScreen.kt             今日页
    BeforeScreen.kt            小天空日历
    DayDetailScreen.kt         已落定的一天
    Sheets.kt                  天气/添加/总结/昨日/设置/对话框
    DayToDayApp.kt             根组合、导出导入、语音、导航
  work/                        WorkManager 提醒
  widget/                      RemoteViews 桌面 Widget
app/src/test/...               纯 JVM 单测（色值、句法、规则、数据）
docs/                          逆向记录、架构、发布说明、真实模拟器截图
.github/workflows/android.yml  GitHub 云端测试、APK 构建与 tag Release
.github/workflows/emulator-smoke.yml  Android 14 模拟器运行与截图
```

架构细节见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 构建（可选）

CI 是主要构建方式。如果之后想在本地跑：

```sh
./gradlew testDebugUnitTest assembleDebug
```

需要 JDK 17、Android SDK 35；仓库带有 Gradle 8.9 wrapper。`gradle.properties` 的 `projectUrl` 会写进 About 链接。

## 测试

每次 CI 先运行 28 个 JVM 单测，再在 Android 14 模拟器里做安装、启动、四屏截图与崩溃日志检查：

- 调色板精确值、OKLab 端点与中点、4×3 网格、日光色调 key、日历渐变 stops/角度；
- 04:00 换日、英/中/日文本与时间解析、图标猜测、语音多条拆分；
- 英文 live 句子精确字符串、三项连接与标点、完成态 check/strike 字段、过去时 tilde、中文短语 token、日文结束提示；
- JSON 往返、Markdown 输出、坏备份拒绝、昨天待决保留、旧日 LET_GO、窗口规则、演示数据完整性。

模拟器 smoke 结果（run `50130051352`）：启动、示例数据、Before、昨天详情、添加面板全部正常，`adb logcat` 未出现 `FATAL EXCEPTION` / `Process: dev.daytoday.android`。

## 许可

本适配版代码为 MIT（见 [LICENSE](LICENSE)）。第三方许可见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。原 App 的名称、创意与原始素材归原作者所有。
