# Reverse-engineering notes — iOS 1.0.1 → Android

## 1. The exact target

| Field | Value |
| --- | --- |
| App name | **Day to Day: To do, and done** |
| Developer | Muhammad Raufan Yusup |
| App Store ID | `6843531792` |
| Bundle ID | `app.daytoday.DayToDay` |
| Version examined | **1.0.1** |
| Version 1.0.1 release date | 2026-12-13 |
| Minimum iOS | 26.0 |
| Official site | <https://daytoday.muhraufan.com/> |
| Official site repository | <https://github.com/muhraufan/daytoday-site>, commit `d2a7cec` |

This is **not** the similarly named *Day to Day Match 3* (also at version 1.0.1, App Store ID `6805128623`) or the unrelated *Day to Day Journal*. The target here is the one-sentence journal that reads “Today feels …, Hoping to …, Don’t forget …”, settles into a small sky, and whose official site shows an **Android waitlist** rather than an Android download as of 2026-12-18.

No official Android package was found. The official page says, in its own words, “Day to Day is coming to Android” and asks visitors to join a waitlist. This project is therefore an **unofficial, independent Android adaptation**, not a copy of an existing Android release.

## 2. Evidence and method

This began as a **clean-room, black-box adaptation** from public evidence. After the first build, the user supplied an App Store `DayToDay-1.0.1.ipa` (`1.0.1`, build `9`, 68,012,647 bytes, SHA-256 `fb97e405…f3aaaf7`). It was unpacked for unencrypted metadata, plists, extensions, App Intents manifests and 457 `zh-Hans` localization entries. The main Mach-O is still FairPlay-encrypted (`cryptid = 1`), so no binary decompilation or decryption is claimed, and the IPA itself is not redistributed in this repository.

Evidence used, in the order it was trusted:

1. **Live App Store metadata** from Apple's lookup API and the US App Store listing: name, version, bundle, release notes, description, and seven 1206 × 2622 marketing screenshots.
2. **Live official website** and its public source at `d2a7cec`. Its JavaScript explicitly documents which pieces are ports of the iOS app:
   - `js/color.js` — “the app's palettes (Sky.swift), OKLab mixing and the daylight tone, ported so the web skies match the app's.”
   - `js/sky.js` — “the app's live sky (SkyView: a 4 × 3 mesh gradient … fine grain)”.
   - `js/sentence.js` — “a small port of the app's grammar (Grammar.swift)”, the feeling pill, the two tenses, strike and settle timings.
   - `assets/art.js` — generated from `Glyph.swift` and `Sticker.swift`; Reicon glyphs under MIT.
   - `styles.css` — exact paper/ink/lead/meta/ghost/rule tokens and measured layout (28 px side inset, 30 px sentence, 38 px line height, 56 px add button, 44 px header buttons).
   - `js/lang/en.js` — the copy for the sentence engine and demo days.
3. **English, Chinese and Japanese** page copy, including the official site's i18n resources, used to keep the three UI languages coherent.
4. **Feature description in App Store metadata** for behavior not visible in the marketing screenshots: 4 AM rollover, yesterday's open items, look-backs, widgets, speech, reminders, export, and appearance.
5. **User-supplied IPA** (not redistributed), inspected read-only: `Info.plist`, `PlugIns/DayToDayWidgets.appex/Info.plist`, `PlugIns/DayToDayMorning.appex/Info.plist`, `Metadata.appintents/extract.actionsdata`, `en/ja/zh-Hans.lproj/Localizable.strings`, `Localizable.stringsdict`, `PrivacyInfo.xcprivacy`, `iTunesMetadata.plist`, and Mach-O encryption/load commands.

Runtime behavior was preferred over comments; for example, the live site writes some English verbs as “Woke up / I want to” while the live 1.0.1 App Store screenshots show “Today feels … / Hoping to …”. The Android live page follows the screenshot convention; settled history follows the site's documented past-tense grammar.

## 3. Recovered product rules

| Rule | Recovered behavior | Android implementation |
| --- | --- | --- |
| One sentence | Seven weathers, then intentions and things not to forget; commas, “and”, and times are inserted automatically. | `SentenceBuilder` produces word tokens (EN) or phrase tokens (ZH/JA), with automatic joins and punctuation. |
| Seven weathers | `sunny`, `clear`, `cloudy`, `hazy`, `snowy`, `rainy`, `stormy`; each has an icon, a short meaning, and an OKLab gradient palette. | `Weather`, `WeatherWords`, `SkyMath`; exact 24-bit palette values are unit-tested. |
| Live sky | A 4 × 3 drifting mesh at the bottom of the page, transparent toward the top, with fine grain and a 4 AM→evening tone cycle. Each completed intention raises the sky. | Compose `SkyBackground` draws a layered OKLab-derived gradient, drifting glows, static grain and a destination-in fade. Reach = 0.42 + 0.10 per done intention (+0.04 after an evening weather). It is a Canvas re-creation, not a GLSL byte-for-byte copy. |
| Calendar swatches | 155° gradients; morning-only vs. morning→evening blend through OKLab; first/last colours from the published recipe. | `SkyMath.swatch` and `Modifier.skySwatch`; angle and positions follow CSS. |
| Time travel / today | One logical day changes at a configurable boundary (original default **04:00**, video uses 06:00); evening summary starts at a separate configurable boundary. Calendar stops at today; skipped days stay blank. | `DayLogic.activeDate(now, dayStartTime)`, `isEvening`, `DayStateRules.normalize`; settings for day/evening/auto-light/auto-dark boundaries. |
| Past tense | Settled days read “Woke up … / Wanted to … / Remembered … / Ended …”. Unfinished intentions are gently muted with a tilde, not failure marks. | `SentenceBuilder.past`; `DayToken.tilde`; no red badges or streaks anywhere. |
| Yesterday window | Until the current logical day ends, yesterday can be edited: fix a typo, tick something off after all, carry it into today, or let it go. | Yesterday's unresolved intentions appear in a three-choice sheet; older unresolved items quietly become `LET_GO`. |
| No backlog | Only today can be written. No tomorrow list, no rollover of unrequested backlog. | Day mutations are allowed on any date internally for yesterday edits, but only Today exposes the add button; past detail exposes only yesterday edits and look-backs. |
| Look-back | Past days are read-only except a dated marginal note. | `LookBack` entries with their own date, kept separate from the original sentence. |
| Export | Everything as Markdown or JSON whenever wanted. | `DataCodec.exportMarkdown`, `exportJson`, and an Android-JSON import path. |
| Local first | No account, no analytics, nothing collected; data belongs to the person. | SharedPreferences JSON + Android Auto Backup; no network permission is declared at all. Speech is handed to the system recognizer activity. |
| Widget | Today's sentence on Home/Lock Screen; things can be finished and morning/evening weather chosen in the widget. | Classic Android home-screen `AppWidgetProvider` with tappable item rows, plus two weather chips that cycle Today/Ended weather without opening the app. Lock-screen widgets remain an OEM-specific gap. |
| Add / speak | Tap + to type; hold + to speak; several spoken things become separate items; reminders for things with a time. | Tap opens `ComposerSheet` (three categories: Hoping to / Don’t forget / Also,); long press launches system `RecognizerIntent`; WorkManager schedules reminders with configurable 5/10/15/30/60-minute lead. |
| Mood colour | Weather sets a warm-to-cool palette; dark mode is “ink-dark by night”; Auto can follow user-configured light/dark boundaries. | `DayLightPalette` / `DayDarkPalette`, plus Auto light/dark times (defaults 06:00 / 19:00). |

## 4. Colour and timing facts worth preserving

- Base OKLab matrices and gamut mapping are directly visible in the public `js/color.js`; the Kotlin port is `SkyMath.kt` and is covered by JVM tests.
- Palettes (hex, in order `from,to,left,leftDeep,right,rightDeep,glow`; canonical list in `SkyMath.kt`):
  - sunny `FFD766 FFAE7A FFAE7A FF9E6E FFD766 FFC94D FFE596`
  - clear `BFE2F6 BCEBD4 BFE2F6 9FD8F5 BCEBD4 A2E6C6 DDF3F5`
  - cloudy `D9DAE2 CBC2E4 D9DAE2 C9CBD6 CBC2E4 BDB0E0 ECEAF1`
  - hazy `EEDFCB DDB1AD DDB1AD D9A6A4 EEDFCB E8D3B8 F5EBDD`
  - snowy `E4EEFA C6D2F2 D3E3F6 ADC7EC DCE2F7 B7C2EC F3F7FD`
  - rainy `2F7A82 53719C 3A848C 2A727B 5A78A2 4C6B98 9CC2CA`
  - stormy `3B3A8F 7A4BE0 46449C 36348A 7D52DE 6A45D0 9F97E4`
  - rainy and stormy are the two dark skies; the remaining five use ink text.
- Light tokens: paper `#FBF7F0`, ink `#1F1B16`, meta at 66% ink, lead at 52%, ghost at 32%, rule at 20%, pill at 7%.
- Dark tokens in this port: background `#171513`, ink `#F4EFE8`, card `#211E1B`; these are the Android adaptation's ink-dark values, not claimed as recovered iOS values.
- Sentence: `SemiBold` (600), 29–30 px design size, 37–38 px line height, −0.0133 em tracking; the strike is a 2.15 dp ink rule travelling left to right. Word boxes FLIP/spring CSS prototype is visible in `sentence.js`. Android uses FlowRow word boxes, animated line-through and a 280 ms colour fade.
- Rollover label is **04:00**, evidenced by all three language copies of the official page and the site's demo clock.

## 5. What was inferred rather than read from source

- The actual iOS executable, SwiftUI view hierarchy, on-device database format, and iCloud implementation are not available without the IPA and therefore were **not** decompiled. The storage schema here is an Android-native design and is not binary-compatible with the iOS app.
- Exact iOS animation curves are inferred from the public site port of the app: settle 0.42 s / bounce 0.12, 600–650 ms sky colour fade, 800 ms sky reach, 520 ms newly added words. The Android version keeps the same feel with Compose animation APIs but is not frame-identical.
- The iOS share sheet for Markdown/JSON was simplified to Android's Storage Access Framework; JSON is this port's documented interchange schema, not a promise of importing an iOS database file.
- The Android Before calendar lists months newest-first and uses a compact app heading so recent skies sit above the fold; the public site's long scrolling introduction is kept only as reference copy, not as in-app layout.
- The official brand icon, stickers and screenshots are not redistributed. The Android adaptive icon in `assets-src/icon-preview.png` is an original mark; interface glyphs are from Reicon (MIT) via the public `art.js`.
- The exact notification wording on iOS is not exposed; Android uses localized equivalents and honours the user's custom evening line.

## 6. What would be needed for binary-level parity

The encrypted App Store IPA is now available, but its main Mach-O remains FairPlay-encrypted. For an exact binary-level port the missing input is a **decrypted / dumped** build of `app.daytoday.DayToDay` 1.0.1 (for example from a jailbroken/TrollStore-capable device running the app), or the original project. With that input the remaining checks would be Swift type/property names, CloudKit container IDs, StoreKit supporter-pack product identifiers, the complete icon/sticker drawing catalog, and exact animation curves. This repository is complete and buildable without them; gaps are stated plainly.

## 7. Runtime verification of this adaptation

The adaptation was compiled and tested on GitHub-hosted infrastructure, not on the authoring machine: Android CI ran the 40 JVM tests (including six Inline Flow state-machine/microcopy/mapping tests) and assembled both APKs; the Emulator smoke & screenshots workflow installed the debug APK on an API 34 Pixel 6 emulator, seeded the deterministic demo data, captured Today, inline Todo empty/typing/after-Enter-commit, inline note editing, Before, yesterday's settled detail, the add sheet, Settings (top and scrolled to App icon), and the lock screen, and found no `FATAL EXCEPTION` or app process crash in logcat. Those eleven Android screenshots are committed under `docs/screenshots/`. Run `50171407472` is the `.4` smoke pass; its Enter-commit screenshot shows the new item and `1 of 4 done` with an empty, still-focused draft.

## 8. IPA reconciliation (real 1.0.1 build 9)

The user-supplied archive is the genuine App Store package: `Payload/DayToDay.app/Info.plist` reports `app.daytoday.DayToDay`, `1.0.1`, build `9`, minimum iOS 26.0, built with SDK 27.1, portrait-only iPhone. The main binary is `4,182,160` bytes with `LC_ENCRYPTION_INFO_64.cryptid = 1`; no decrypted source or binary was extracted.

### Directly observed in unencrypted files

| Source | Finding | Android handling |
| --- | --- | --- |
| `Info.plist` | `NSFaceIDUsageDescription` ("Face ID keeps your days private when the lock is on."), microphone + speech-recognition usage strings (on-device hold-to-talk), `NSPhotoLibraryAddUsageDescription` (poster saving), `UIBackgroundModes = remote-notification` | App lock implemented with Android `BiometricPrompt` + device-credential fallback; speech uses the system recognizer; poster saving is not implemented because the Supporter Pack is absent. |
| `PlugIns/DayToDayWidgets.appex` | WidgetKit extension (`app.daytoday.DayToDay.Widgets`) | Home-screen `AppWidgetProvider` with tappable items and new weather-cycle chips. |
| `PlugIns/DayToDayMorning.appex` | Notification content extension, category `morning`, interactive notification content (`MorningViewController`) | Notifications are native Android notifications; the custom interactive notification content extension is not replicated. |
| `Metadata.appintents/extract.actionsdata` | Public `AddToTodayIntent`; widget-internal `FinishItemIntent(itemID)`, `SetMorningIntent(weather)`, `SetEveningIntent(weather)`, `ShowWholeDayIntent` | Add-to-today launcher shortcut; widget item completion and new widget morning/evening cycling. "Show whole day" and Siri/App Intents parity are not exposed. |
| `Info.plist` alternate icons + `Assets.car` | Seven alternates: Sorbet, Ink, Storm, Film, Earth, Snow, Rain, plus the cream original look. `Assets.car` stores them as eight `ZZZZPackedAsset` 366×184 LZFSE/KCBC bitmap strips, two tiles per strip, with light/dark packs. | **Extracted with a patched `car-unpacker-py`** (in-process `liblzfse` + compressionType 4 KCBC decoder). Eight light/applicable tiles are bundled as `mipmap-xxxhdpi/ic_alt_*.png` and exposed through eight launcher activity-aliases in Settings → App icon. The tile-to-marketing-name mapping is a visual palette match because the packed slices do not carry individual names. |
| `zh-Hans.lproj/Localizable.strings` | 457 keys; sentence has third clause "另外，" ("Also,"), auto-note suggestion ("这句更适合放在“另外”。"), 150+ named icons and sticker sets `home/move/play/work`, timed reminder choices including "准时 / 提前 1 分钟 / 提前 1 小时 / 不提醒", delete-one-day confirmation, editable look-back typo, carry-all/let-all, time-of-day greetings, full Supporter Pack purchase/restore strings | **Implemented now:** Also category (composer chip + speaker/typed prefix detection + sentence rendering), configurable lead minutes, share/export sheet, three-way time boundaries, app lock, inline add, note area. **Not yet included:** full sticker library search/sets, single-day deletion, editing already-saved look-backs, interactive notifications, full purchase/restore content. |
| `creator-sticker@3x.png`, `Assets.car`, `default.metallib` | Creator sticker illustration, compiled asset catalog, Metal sky shader | Original artwork is not copied. The Android icon is original; sky uses Compose Canvas, not the Metal shader. |

### Remaining gaps after IPA inspection

- iCloud/CloudKit sync (Android local JSON + Auto Backup instead).
- StoreKit Supporter Pack items not available as bundled assets: sky posters/printing/wallpapers, extra sky palettes, and the paid sticker sets `home/move/play/work`. Those sets are named in localization, but `Assets.car` has no sticker bitmaps and the public `art.js` only carries 48 stickers, so the remaining paid drawings live in encrypted code or remote StoreKit content. Settings shows the original US$9.99 card for transparency; this personal port does not process payment.
- Full icon catalog/search UI, lock-screen/Control Center widget surfaces, interactive notification extension, exact export file schemas, and binary-level logic/asset parity requiring a decrypted executable.

## 9. Second pass: FairPlay attempts and local extras

### Shell status

- All three executables in the supplied IPA are encrypted: main `DayToDay` 4,182,160 bytes (`cryptid=1`, encrypted `__TEXT` 3,506,176 bytes), `DayToDayWidgets` 1,064,672 bytes (`cryptid=1`, 868,352 encrypted), `DayToDayMorning` 667,600 bytes (`cryptid=1`, 524,288 encrypted). There were no unencrypted slice or extension shortcuts.
- The only directly usable local assets were the already-readable `Info.plist`, `Localizable.strings`, App Intents JSON, SVG/vector layers and icon bitmap strips in `Assets.car`; these were extracted without decrypting any code.
- Open-source offline route inspected: [`EthanArbuckle/fairplay-decrypt`](https://github.com/EthanArbuckle/fairplay-decrypt) and Windows port [`xr0ni/fairplay-decrypt-windows`](https://github.com/xr0ni/fairplay-decrypt-windows). They derive FairPlay page keys from each IPA's SINF/SUPF records but require a 16-byte account credential previously minted from a jailbroken iOS device over USB SSH. The source and Windows helper were downloaded to `_reference/tools`, but no credential exists in the workspace, so the decryption was not run against the IPA.
- Connected hardware was inspected read-only with `libimobiledevice`: device name `koko的iPhone`, `iPhone13,2` (iPhone 12), iOS `27.2.1`, build `24B156`, arm64e, pairing valid. It is a stock device; no public jailbreak for this hardware/iOS combination is known from the research, and no SSH/credential source is exposed.
- No-jailbreak research route inspected: [`morzelowski/FairPlayed`](https://github.com/morzelowski/FairPlayed) uses `mremap_encrypted(cryptid=2)` from a development-signed helper app on a stock iPhone (researcher tested iOS 27.0.1; requires the device signed into the Apple ID that owns the app). It has no prebuilt releases, embeds the target IPA at build time, and needs macOS + Xcode + Apple Account signing + Developer Mode. This Windows host has no Xcode/macOS and no developer signing setup, so that route was not run. [`Re13orn/IPA-Decrypt`](https://github.com/Re13orn/IPA-Decrypt) is also Apple-Silicon-only for local recovery.
- Public search did not surface an already-decrypted copy of this niche app. The input IPA remains untouched and encrypted; no claim of a decrypted binary is made.

### Paid-pack asset audit

| Extra | Present in IPA as readable asset? | What this build uses |
| --- | --- | --- |
| 7 alternate app icons + primary look | **Yes** — eight packed `Assets.car` strips (light/dark pairs), decoded to PNG | All eight useful tiles bundled as launcher options (personal build). |
| 48 colour stickers (`check`, `phone`, `dumbbell`, … `calendar`) | **Yes** — public `art.js` map and identical visuals in the web build | Converted 48 SVG path sets to `res/drawable/sticker_*.xml`; 47 appear in the item picker, while `check` stays bundled but the hand-drawn `StickerCheck` continues to mark finished items. |
| Paid sticker sets `home`, `move`, `play`, `work` (the extra ~80 names such as balloons, bathtub, basketball, campfire, robot vacuum, treadmill) | **No** separate image resources found in the IPA bundle/public art map; names exist only as localization keys | Not available until the encrypted Swift/code or StoreKit payload is decrypted; no fake substitutes are silently passed off as original art. |
| Sky posters/printing/wallpapers, extra sky palettes | No separate poster/palette asset files or StoreKit configuration extracted | Existing palette renderer remains; poster/premium palettes not implemented. |
