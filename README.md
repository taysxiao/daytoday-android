# Day to Day · Android（非官方适配版）

[![Android CI](https://github.com/taysxiao/daytoday-android/actions/workflows/android.yml/badge.svg)](https://github.com/taysxiao/daytoday-android/actions/workflows/android.yml)
[![Latest release](https://img.shields.io/github/v/release/taysxiao/daytoday-android?label=release)](https://github.com/taysxiao/daytoday-android/releases)

**仓库：** <https://github.com/taysxiao/daytoday-android>  
**直接下载 APK：** [DayToDay-Android-1.0.1-unofficial.apk](https://github.com/taysxiao/daytoday-android/releases/latest/download/DayToDay-Android-1.0.1-unofficial.apk)

把 iOS 上 **Day to Day: To do, and done 1.0.1** 做成了原生 Android 应用：每天用一句话写下醒来的天气、想做的事和别忘了的事；做完就点掉，句子慢慢落成一小片天空。

> **非官方、个人自用项目**。原 App 为 Muhammad Raufan Yusup 的作品（App Store ID `6843531792`，Bundle `app.daytoday.DayToDay`）。截至 2026-12-18，官网的 Android 还在 waitlist，没有官方安卓包。本仓库是独立的 Android 适配，与原设计者无隶属关系；本仓库不分发 IPA 或 iOS 二进制。v1.0.1-android.3 起，仓库包含从用户提供的 IPA `Assets.car` 中解出的 8 套备选桌面图标，以及由公开站点 `art.js` 重建的 48 个彩色矢量贴纸，仅供这份自用适配版使用。

## 为什么可以直接在 GitHub 里构建

不需要在本机安装 JDK、Gradle、Android Studio 或 Android SDK。把源码推到 GitHub 后，[`.github/workflows/android.yml`](.github/workflows/android.yml) 会：

1. 在 `ubuntu-latest` 上装 Temurin JDK 17 和 Android SDK 35；
2. 运行 JVM 单元测试（`testDebugUnitTest`）；
3. 构建 debug 与可用 debug key 直接安装的 release APK；
4. 把 `app-debug.apk` 和 `app-release.apk` 上传为 workflow artifact；
5. 推送 `v*` 标签时自动创建 GitHub Release 并附上 `DayToDay-Android-1.0.1-unofficial.apk`。

也可以在 Actions 页面点 **Run workflow** 手动触发。另有 [`emulator-smoke.yml`](.github/workflows/emulator-smoke.yml) 会临时启动 Android 14 模拟器、安装 debug APK、用 `seed_demo` 载入示例数据、截十一张真实 Android 截图（Today、内联 Todo 空草稿/输入中/回车提交后、内联随笔、Before、昨天详情、添加面板、设置顶部、设置里滚动到图标区、锁定页）并检查 `FATAL EXCEPTION`。

截至 2026-12-18，`Android CI`（40 个 JVM 单测 + debug/release APK）、`Emulator smoke & screenshots` 和 `v1.0.1-android.4` 的 Release 发布均已在本仓库线上跑通；下面的截图就是模拟器 job 的产物。

## 真实 Android 截图

截图来自 GitHub Actions 的 Android 14（API 34）Pixel 6 模拟器，不是 iOS 宣传图：

| Today（内联加事项 + 随笔区） | Before 小天空日历（分享导出） | 应用锁 |
| --- | --- | --- |
| ![Today](docs/screenshots/today.png) | ![Before](docs/screenshots/before.png) | ![Lock](docs/screenshots/lock.png) |

| 昨天（仍在开放窗口） | 添加事项（三分类 + 彩色贴纸） | 设置顶部（支持者包说明） | 设置里的 App 图标包 |
| --- | --- | --- | --- |
| ![Settled day](docs/screenshots/day-detail.png) | ![Composer](docs/screenshots/composer.png) | ![Settings](docs/screenshots/settings.png) | ![Settings icons](docs/screenshots/settings_icons.png) |

### Inline Flow Editing 真实模拟器截图

| 内联 Todo：空草稿占位 | 输入中（宽度随文字撑开） | 回车提交后连续添加 | 随笔就地透明输入 |
| --- | --- | --- | --- |
| ![Inline todo empty](docs/screenshots/inline_todo_empty.png) | ![Inline todo typing](docs/screenshots/inline_todo_typing.png) | ![Inline todo committed](docs/screenshots/inline_todo_committed.png) | ![Inline note](docs/screenshots/inline_note.png) |

## 功能

| 模块 | Android 版做了什么 |
| --- | --- |
| **Today** | 七种天气、自动拼成的一句话、完成时划过的墨线、每完成一件事天空就升高一点、随时间的暖色天空与细颗粒、底部大号 `+`。句子支持 **想做的事 / 别忘了 / 另外，** 三类（输入“另外，…”会识别成第三类）；内联 **＋一件事 / 再加一件**；分割线下始终是独立随笔区；中文完成统计为“写于 … · N 件中做完 M 件 / 都做完了…”。 |
| **Inline Flow Editing** | Today 页支持 `idle / editing_todo / editing_note` 三态：点底部圆形 `+` 直接在“还来得及：”列表末尾长出一个透明无边框的 `BasicTextField`，宽度按草稿/占位测量值实时伸缩；输入草稿只存在 UI 状态，不进 `todoItems`、不计入完成统计。换行/Enter 提交非空草稿并保持焦点连续添加，空草稿换行退出；`完成` 深色胶囊会提交草稿、失焦并收起键盘。点分割线下方的随笔文本原地变成透明多行输入框，同样自动滚到键盘上方；键盘上方浮着 `InputAccessoryBar`，按状态显示“再写一件，或换行继续。”/“按换行添加。”/“一句就够了。”。 |
| **4 点换日** | 逻辑上的一天从 04:00 开始。昨天未完成的“想做”会留到今天早上，可选 **带到今天 / 做了 / 放下**；再早的日子自动放开，不制造待办堆积。 |
| **自定义时间节点** | 一天开始于（默认 04:00，可改 06:00 等）决定今天何时换日；晚上开始于（默认 17:00，可改 19:00）决定何时出现“最后是什么天气？”；自动外观可分别设置浅色开始和墨黑开始时间。 |
| **安全锁定** | 设置里可开 **用面容 ID 锁定**（Android 上对应面容/指纹/设备锁屏密码）；开启后应用切到后台或重新进入时先显示“你写下的日子已锁定”，点“解锁”验证后才会显示内容。 |
| **Before 日历** | 只排到今天；已写日子变成 OKLab 155° 渐变的小天空，按晨间和晚间天气混合；点开是过去时的句子与落定时间。顶部有 **今天 ↓**、**分享/导出** 和设置入口。 |
| **回望** | 过去不能重写；可以给任意过去的一天补一条带日期的“回望”。昨天在当天内仍可点掉未完成项或长按改错字。 |
| **添加 / 语音** | 点 `+` 进入内联 Todo 编辑；长按 `+` 调起系统语音识别，一句话里说几件事会拆成多条；点次级 `+ 一件事` 或长按句子事项仍打开完整输入面板（三分类、自动图标、可选时间）。 |
| **彩色贴纸 & 图标包** | 47 个彩色事项贴纸直接画在句子里（原先 67 个单色 Reicon 仍作兜底）；设置 → **App 图标** 可从 IPA `Assets.car` 解出的 8 套桌面图标（Original / Sorbet / Storm / Film / Earth / Snow / Rain / Ink）中选一套，直接替换启动器图标，无需付费或账号。 |
| **提醒** | 可选早间/晚间轻声提醒（每天最多两次），晚间的话可以自己写；带时间的事项可设置提前 5 / 10 / 15 / 30 / 60 分钟提醒（例：“早饭 13:40”会识别 13:40）。用 WorkManager 持久化，不请求精确闹钟。 |
| **桌件 / 快捷方式** | 桌面 Widget 显示今天的一句话，能直接点事项完成，也能**不打开 App 直接循环切换“今天/最后”的天气**；长按应用图标有 “Add to today”。 |
| **外观与无障碍** | 自动（日/夜）、浅色、墨黑；可关轻触反馈；跟随系统字体大小；给主要图标与事项提供读屏标签。 |
| **三语** | English / 简体中文 / 日本語，可在设置里覆盖系统语言。 |
| **分享与数据** | 日历右上角可分享今天的一句话，或导出 Markdown / JSON；设置里可导入 Android JSON、全部清空；无账号、无统计、无网络权限；本地 JSON + Android Auto Backup；内置演示数据。 |

## 下载与安装

直接下载：[DayToDay-Android-1.0.1-unofficial.apk](https://github.com/taysxiao/daytoday-android/releases/latest/download/DayToDay-Android-1.0.1-unofficial.apk)；也可以到 **Actions → Android CI → 最新一次运行 → Artifacts** 下载 `daytoday-android-apks`。

```sh
adb install -r DayToDay-Android-1.0.1-unofficial.apk
```

- 包名：`dev.daytoday.android`
- 版本：`1.0.1-android.4`（对应上游 iOS `1.0.1`）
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
| `--ez open_settings true` | 直接打开设置面板 |
| `--ez lock_preview true` | 直接显示锁定页（用于截图/检查） |

> 这些 extra 只用于演示/截图；日常启动不会注入示例内容。

## 逆向依据（没有 IPA，也能把行为讲清楚）

详见 [docs/REVERSE_ENGINEERING.md](docs/REVERSE_ENGINEERING.md)。核心事实：

- 目标确认为 **Day to Day: To do, and done**（1.0.1，iOS 26+，App Store ID `6843531792`），不是同名的 Match 3 或 Journal；官网页明确仍挂着 Android waitlist。
- 首版依据是 App Store 实时元数据/7 张高清截图、官网产品说明，以及公开的站点源码 `muhraufan/daytoday-site@d2a7cec`。随后按你提供的 **DayToDay-1.0.1.ipa** 补查了真实包：`1.0.1 (9)`；`Info.plist` 里的 Face ID/麦克风/本地语音/相册写入说明；`DayToDayWidgets`、`DayToDayMorning` 两个扩展；App Intents 的 `FinishItemIntent`、`SetMorningIntent`、`SetEveningIntent`、`AddToTodayIntent`；以及 457 条 `zh-Hans` 本地化。主二进制是 FairPlay 加密（`cryptid=1`），未脱壳，也没有声称反编译过它。
- 调色板、OKLab 混合、155° 日历渐变、跨词划线、4 点换日、过去时语法、昨天三种处理方式，均已做成可测试的 Kotlin 逻辑；测试在每次 CI 构建前执行。
- 无法从公开来源确定的 iOS 内部结构（SwiftUI 层级、私有存储格式、CloudKit、StoreKit）没有假装还原；Android 侧使用本地 JSON 数据模型，不承诺直接读取 iOS 备份。详见“差异与限制”。

## 与原版的差异

- 这是 Android 原生实现，不是把 iOS 二进制包一层模拟器；界面按截图和公开设计 token 重排，动效用 Compose 近似，不保证逐帧一致。
- Face ID 锁定在 Android 上对应 **BiometricPrompt（面容/指纹）+ 设备锁屏密码兜底**；需要手机本身设置安全锁屏。
- 真实 IPA 里还有这些尚未逐项还原：**iCloud/CloudKit 同步**、天空海报/额外天空配色、付费贴纸组的其余代码绘制图标（本地化里出现 `stickerSet.home/move/play/work`，但 `Assets.car` 里没有这些贴纸的独立位图；当前可用的彩色贴纸是公开站点的 48 个）、锁屏/控制中心小组件、通知内容扩展 `DayToDayMorning`、原版“按住 + 本地连续听写”、原版 JSON/Markdown 导出 schema。主 Mach-O 仍是 FairPlay 加密，详见 [逆向记录](docs/REVERSE_ENGINEERING.md) 的 IPA 核对表与砸壳尝试。
- **iCloud 同步 → Android Auto Backup**；没有账户系统。JSON 是此适配版自己的格式。
- **锁屏 Widget** 在 Android 上并非跨厂商通用能力；这里提供桌面 Widget + 启动器快捷方式。
- 设置顶部按原版展示 **Supporter Pack（US$9.99 一次性买断）** 说明卡片；这个自用适配版不处理付款，海报/额外配色等付费内容没有接入；备选 App 图标已从 IPA 解出并在本机免费启用，点开卡片会说明实际内置的内容。
- 语音识别依赖系统识别服务；没有识别服务时可以直接输入。
- WorkManager 提醒可能受 Doze/厂商省电影响而晚几分钟，不是闹钟级的精确提醒。
- 应用图标中 8 套备选图标来自你提供的 IPA 的 `Assets.car`（`ZZZZPackedAsset` 位图切片），默认启动页仍保留重新画的 `ic_launcher` 作为旧入口兜底；事项贴纸由公开站点 `art.js` 的 `STICKERS` 转成 Android VectorDrawable，其余天气/UI 图标使用 MIT 的 Reicon 路径。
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
    LockScreen.kt              BiometricPrompt/设备锁屏解锁页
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

每次 CI 先运行 40 个 JVM 单测，再在 Android 14 模拟器里做安装、启动、十一屏截图与崩溃日志检查：

- 调色板精确值、OKLab 端点与中点、4×3 网格、日光色调 key、日历渐变 stops/角度；
- 04:00 换日与自定义 06:00 开始、晚上分界、自动昼夜边界、英/中/日文本与时间解析（含“早饭 13:40”）、“凌晨 1:04 / 下午 3:00”格式、图标猜测、语音多条拆分；
- 英文 live 句子精确字符串、三项连接与标点、完成态 check/strike 字段、过去时 tilde、中文短语 token、日文结束提示；
- JSON 往返、Markdown 输出、坏备份拒绝、昨天待决保留、旧日 LET_GO、窗口规则、演示数据完整性。
- Inline Flow 状态机：`idle/editing_todo/editing_note` 转换、草稿不进 `todoItems`/统计、回车/完成提交、空草稿退出、三态微文案、单行清洗与长度上限。

模拟器 smoke 结果（run `50130051352`）：启动、示例数据、Before、昨天详情、添加面板全部正常，`adb logcat` 未出现 `FATAL EXCEPTION` / `Process: dev.daytoday.android`。

## 许可

本适配版代码为 MIT（见 [LICENSE](LICENSE)）。第三方许可见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。原 App 的名称、创意与原始素材归原作者所有。
