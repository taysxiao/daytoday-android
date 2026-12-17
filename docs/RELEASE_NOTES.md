# v1.0.1-android.1 — unofficial Android adaptation

Based on **Day to Day: To do, and done 1.0.1** (iOS 26+).

## Highlights

- A live Today page: seven weathers, one growing sentence, check-off items with a travelling ink strike, and a sky that rises as things get done.
- The 4 AM rollover and the one-morning window for yesterday: bring an open intention into today, tick it off after all, or let it go.
- **Before**: a calendar made of small OKLab sky swatches; settled days open in the past tense with quotations and dated look-backs.
- Add or edit items with automatic time/icon guessing, a picture picker, and system speech recognition on long-press of +.
- Optional morning/evening nudges, a custom evening line, timed-item reminders 15 minutes ahead, quiet haptics, Auto/Light/Ink-dark appearance.
- Home-screen widget with tap-to-complete, plus an “Add to today” launcher shortcut.
- English, 简体中文 and 日本語 UI.
- Export Markdown or JSON, import Android JSON backups, load a demo set for a quick look, clear all days.
- No account, no analytics, no network permission. Data is a single local JSON document included in Android Auto Backup.

## Install

Download `DayToDay-Android-1.0.1-unofficial.apk` from this release or `app-release.apk` from the workflow artifact, then:

```sh
adb install -r DayToDay-Android-1.0.1-unofficial.apk
```

This is an **unofficial, clean-room adaptation**, not affiliated with the original designer. It is not the original iOS binary and does not include original app icons or sticker assets. The CI-signed release uses the standard Android debug key; do not upload it to a store as an official build.

## Notes

- The official Android app has not been released; the upstream landing page still has an Android waitlist as of 18 December 2026.
- Reminders are WorkManager jobs, so Doze/OEM battery management can delay them; they are gentle nudges, not exact alarms.
- Speech recognition is provided by the device's system recognizer and availability varies by device and language.
- iCloud sync and StoreKit supporter purchases are not part of this port. Android Auto Backup covers device restore; JSON export/import is the portable backup.
