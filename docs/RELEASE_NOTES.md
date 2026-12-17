# v1.0.1-android.4 — unofficial Android adaptation

Based on **Day to Day: To do, and done 1.0.1 (build 9)** (iOS 26+). This release incorporates the walkthrough features and findings from inspecting the user-supplied App Store IPA (metadata, extensions, App Intents and 457 localized strings; main binary remained FairPlay-encrypted).

`.3` adds the locally recovered personal extras: **8 alternate launcher icons extracted from `Assets.car`** (selectable in Settings → App icon) and **48 colour item stickers** converted from the public `art.js` map into Android vector drawables. No payment, licence check or account is involved.

`.4` adds **Inline Flow Editing** on the Today page: a three-mode `idle / editing_todo / editing_note` state machine, the draft kept out of the persisted todo list and stats, an auto-sizing transparent inline Todo field, an in-place transparent note field, and a keyboard-anchored `InputAccessoryBar` with dynamic microcopy and a dark Done capsule.

## Highlights

- **Today sentence**: seven weathers, three item categories — Hoping to / Don’t forget / **Also,** (“另外，”) — inline **+ a thing / + one more**, check-off with a travelling ink strike, and a sky that rises as intentions are done.
- **Inline Flow Editing**: tap the round `+` to append a live draft at the end of “Still time for/还来得及：”; tap the note to edit it in place. `InlineTodoItem { id, text, completed, group }` and `InlineFlowState { mode, draftTodo, noteText }` keep structure; drafts never enter `todoItems` until Enter/Done commits them. Return with text commits and keeps focus (proven by the emulator screenshot showing “1 of 4 done” plus the new item and empty continuation draft); Return on empty exits; Done commits, clears focus and hides the keyboard. The inline input has no border/background/padding, matches the sentence's Jakarta SemiBold 29sp/37sp typography, and its width is measured from the draft or placeholder. The note editor is borderless/transparent and scrolls above the bar. The accessory bar shows “Add another, or press Return to keep going.” / “Press Return to add.” / “One sentence is enough.” (and Chinese/Japanese equivalents) directly above the IME.
- **Notes area** is always available below the dotted rule, independent of the evening weather; completion meta is localized (e.g. “写于 凌晨 1:04 · 2 件中做完 1 件”).
- **App lock**: Settings → “Lock with Face ID” on Android uses face/fingerprint via BiometricPrompt with device-credential fallback. Returning from background shows “你的日子已锁定 / Your days are locked” with an Unlock button.
- **Custom time boundaries**: Day starts at (default 04:00; set 06:00), Evening starts at (default 17:00; set 19:00), and Auto appearance has separate Light and Ink-dark start times.
- **Before calendar**: newest-first small-sky months, “Today ↓”, top-right Share & Export (share today’s sentence, Markdown, JSON), and Settings.
- **Timed reminders**: optional task reminders 5 / 10 / 15 / 30 / 60 minutes before an HH:mm found in the item text (“早饭 13:40” works); optional morning/evening nudges with custom evening line.
- **Widget**: tap items to finish and new weather chips cycle Today/Ended weather without opening the app (mirrors the IPA’s `FinishItemIntent`, `SetMorningIntent`, `SetEveningIntent`).
- **Settings**: Supporter Pack reference card, Auto light/dark times, Day & light boundaries, app lock, nudge words, task reminder lead, language, export/import, sample data, clear all.
- **App icon pack**: Original, Sorbet, Storm, Film, Earth, Snow, Rain and Ink launcher aliases; choosing one updates this phone's home-screen icon immediately.
- **Colour stickers**: 47 selectable item stickers (of 48 total including the check mark) now render in full colour in the sentence, picker and sheets; monochrome Reicon glyphs remain as fallback.
- English, 简体中文 and 日本語 UI. No account, analytics or network permission; local JSON + Android Auto Backup.

## Install

Download `DayToDay-Android-1.0.1-unofficial.apk` from the release or `app-release.apk` from the workflow artifact, then:

```sh
adb install -r DayToDay-Android-1.0.1-unofficial.apk
```

This is an **unofficial, clean-room adaptation**, not affiliated with the original designer. It is not the original iOS binary and does not include original app icons, sticker art or paid Supporter Pack extras. CI signs the release with the standard Android debug key for sideloading; use a private keystore for store distribution.

## Verified

- 40 JVM unit tests and both debug/release APK builds passed in GitHub Actions (including six inline-flow state/microcopy tests).
- An API 34 Pixel 6 emulator smoke run launched Today, inline Todo empty/typing/committed states, inline note editing, Before, yesterday detail, the composer, Settings (top and scrolled to the app-icon pack) and the lock screen, and found no app crash in logcat. Eleven screenshots are committed in `docs/screenshots/`.

## Known gaps (from IPA reconciliation)

- iCloud/CloudKit sync → Android local JSON + Auto Backup.
- StoreKit Supporter Pack content not present as usable assets: sky posters/printing/wallpapers, extra sky palettes, and the remaining paid sticker sets `home/move/play/work` (their labels are in the IPA localization, but `Assets.car` contains no sticker bitmaps; only the 48 public-site stickers are bundled). The Settings card explains the original US$9.99 offer but this port does not process payments.
- FairPlay shell: all three Mach-Os (main app, Widgets extension, Morning notification extension) still have `cryptid=1` in the input IPA. The open-source offline decryptor needs a 16-byte account credential from a jailbroken device; the connected iPhone is an iPhone 12 (`iPhone13,2`) on iOS 27.2.1 with no public jailbreak, so this Windows build could not mint it. The no-jailbreak FairPlayed route needs macOS + Xcode signing on a developer account and was not available here. No decrypted binary was obtained.
- Full sticker library/search UI, lock-screen/Control Center widgets, the custom notification content extension, and binary-level parity requiring a decrypted executable.
- Reminders use WorkManager (Doze can delay them); speech uses the system recognizer rather than the original inline on-device hold-to-talk extension.
