# v1.0.1-android.2 — unofficial Android adaptation

Based on **Day to Day: To do, and done 1.0.1 (build 9)** (iOS 26+). This release incorporates the walkthrough features and findings from inspecting the user-supplied App Store IPA (metadata, extensions, App Intents and 457 localized strings; main binary remained FairPlay-encrypted).

## Highlights

- **Today sentence**: seven weathers, three item categories — Hoping to / Don’t forget / **Also,** (“另外，”) — inline **+ a thing / + one more**, check-off with a travelling ink strike, and a sky that rises as intentions are done.
- **Notes area** is always available below the dotted rule, independent of the evening weather; completion meta is localized (e.g. “写于 凌晨 1:04 · 2 件中做完 1 件”).
- **App lock**: Settings → “Lock with Face ID” on Android uses face/fingerprint via BiometricPrompt with device-credential fallback. Returning from background shows “你的日子已锁定 / Your days are locked” with an Unlock button.
- **Custom time boundaries**: Day starts at (default 04:00; set 06:00), Evening starts at (default 17:00; set 19:00), and Auto appearance has separate Light and Ink-dark start times.
- **Before calendar**: newest-first small-sky months, “Today ↓”, top-right Share & Export (share today’s sentence, Markdown, JSON), and Settings.
- **Timed reminders**: optional task reminders 5 / 10 / 15 / 30 / 60 minutes before an HH:mm found in the item text (“早饭 13:40” works); optional morning/evening nudges with custom evening line.
- **Widget**: tap items to finish and new weather chips cycle Today/Ended weather without opening the app (mirrors the IPA’s `FinishItemIntent`, `SetMorningIntent`, `SetEveningIntent`).
- **Settings**: Supporter Pack reference card, Auto light/dark times, Day & light boundaries, app lock, nudge words, task reminder lead, language, export/import, sample data, clear all.
- English, 简体中文 and 日本語 UI. No account, analytics or network permission; local JSON + Android Auto Backup.

## Install

Download `DayToDay-Android-1.0.1-unofficial.apk` from the release or `app-release.apk` from the workflow artifact, then:

```sh
adb install -r DayToDay-Android-1.0.1-unofficial.apk
```

This is an **unofficial, clean-room adaptation**, not affiliated with the original designer. It is not the original iOS binary and does not include original app icons, sticker art or paid Supporter Pack extras. CI signs the release with the standard Android debug key for sideloading; use a private keystore for store distribution.

## Verified

- 34 JVM unit tests and both debug/release APK builds passed in GitHub Actions.
- An API 34 Pixel 6 emulator smoke run launched Today, Before, yesterday detail, the composer, Settings and the lock screen, and found no app crash in logcat. Six screenshots are committed in `docs/screenshots/`.

## Known gaps (from IPA reconciliation)

- iCloud/CloudKit sync → Android local JSON + Auto Backup.
- StoreKit Supporter Pack and its extras: sky posters/printing/wallpapers, extra sky palettes, sticker sets and seven alternate app icons. The Settings card explains the original US$9.99 one-time offer but this port does not process payments or unlock those extras.
- Full sticker library/search UI, lock-screen/Control Center widgets, the custom notification content extension, and binary-level parity requiring a decrypted executable.
- Reminders use WorkManager (Doze can delay them); speech uses the system recognizer rather than the original inline on-device hold-to-talk extension.
