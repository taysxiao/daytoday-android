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

This is a **clean-room, black-box adaptation**. No decrypted IPA, Apple ID, signing certificate, private API, or proprietary iOS binary was used. A modern App Store IPA is FairPlay-encrypted and obtaining it requires an Apple ID with the app entitlement; the repository deliberately does not ship or fetch one.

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

Runtime behavior was preferred over comments; for example, the live site writes some English verbs as “Woke up / I want to” while the live 1.0.1 App Store screenshots show “Today feels … / Hoping to …”. The Android live page follows the screenshot convention; settled history follows the site's documented past-tense grammar.

## 3. Recovered product rules

| Rule | Recovered behavior | Android implementation |
| --- | --- | --- |
| One sentence | Seven weathers, then intentions and things not to forget; commas, “and”, and times are inserted automatically. | `SentenceBuilder` produces word tokens (EN) or phrase tokens (ZH/JA), with automatic joins and punctuation. |
| Seven weathers | `sunny`, `clear`, `cloudy`, `hazy`, `snowy`, `rainy`, `stormy`; each has an icon, a short meaning, and an OKLab gradient palette. | `Weather`, `WeatherWords`, `SkyMath`; exact 24-bit palette values are unit-tested. |
| Live sky | A 4 × 3 drifting mesh at the bottom of the page, transparent toward the top, with fine grain and a 4 AM→evening tone cycle. Each completed intention raises the sky. | Compose `SkyBackground` draws a layered OKLab-derived gradient, drifting glows, static grain and a destination-in fade. Reach = 0.42 + 0.10 per done intention (+0.04 after an evening weather). It is a Canvas re-creation, not a GLSL byte-for-byte copy. |
| Calendar swatches | 155° gradients; morning-only vs. morning→evening blend through OKLab; first/last colours from the published recipe. | `SkyMath.swatch` and `Modifier.skySwatch`; angle and positions follow CSS. |
| Time travel / today | One logical day changes at **04:00**, not midnight. Calendar stops at today; skipped days stay blank. | `DayLogic.activeDate`; `DayStateRules.normalize`; calendar never generates future cells. |
| Past tense | Settled days read “Woke up … / Wanted to … / Remembered … / Ended …”. Unfinished intentions are gently muted with a tilde, not failure marks. | `SentenceBuilder.past`; `DayToken.tilde`; no red badges or streaks anywhere. |
| Yesterday window | Until the current logical day ends, yesterday can be edited: fix a typo, tick something off after all, carry it into today, or let it go. | Yesterday's unresolved intentions appear in a three-choice sheet; older unresolved items quietly become `LET_GO`. |
| No backlog | Only today can be written. No tomorrow list, no rollover of unrequested backlog. | Day mutations are allowed on any date internally for yesterday edits, but only Today exposes the add button; past detail exposes only yesterday edits and look-backs. |
| Look-back | Past days are read-only except a dated marginal note. | `LookBack` entries with their own date, kept separate from the original sentence. |
| Export | Everything as Markdown or JSON whenever wanted. | `DataCodec.exportMarkdown`, `exportJson`, and an Android-JSON import path. |
| Local first | No account, no analytics, nothing collected; data belongs to the person. | SharedPreferences JSON + Android Auto Backup; no network permission is declared at all. Speech is handed to the system recognizer activity. |
| Widget | Today's sentence on the Home Screen and Lock Screen; things can be finished in the widget. | Classic Android home-screen `AppWidgetProvider` with a tap target per item. Lock-screen widgets are not a standard cross-launcher Android surface in 2026, so the home-screen widget + app shortcut are the supported equivalents. |
| Add / speak | Tap + to type; hold + to speak; several spoken things become separate items; reminders for things with a time. | Tap opens `ComposerSheet`; long press launches system `RecognizerIntent`; WorkManager schedules a 15-minute-before reminder for a timed item. |
| Mood colour | Weather sets a warm-to-cool palette; dark mode is “ink-dark by night”. | `DayLightPalette` / `DayDarkPalette`, plus Auto by local clock (19:00–05:59 dark). |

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

If an exact binary-level port is later requested, the missing input is either a decrypted `.ipa` of `app.daytoday.DayToDay` 1.0.1 obtained from the user's own App Store account and device, or the right to access the original project. With that input the remaining checks would be Swift type/property names, CloudKit container IDs, StoreKit supporter-pack identifiers (not implemented here since this port is intentionally free/local), and exact asset catalogs. This repository is complete and buildable without them; the clean-room gap is stated plainly rather than hidden.

## 7. Runtime verification of this adaptation

The adaptation was compiled and tested on GitHub-hosted infrastructure, not on the authoring machine: Android CI ran 28 JVM tests and assembled both APKs; the Emulator smoke & screenshots workflow installed the debug APK on an API 34 Pixel 6 emulator, seeded the deterministic demo data, captured Today, Before, yesterday's settled detail, and the add sheet, and found no `FATAL EXCEPTION` or app process crash in logcat. Those four Android screenshots are committed under `docs/screenshots/`.
