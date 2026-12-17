# Architecture

## Stack

- **Kotlin 2.0.21**, **Jetpack Compose** (BOM 2024.12.01), **Material 3**
- **AndroidX WorkManager 2.10.0** for local nudges and timed-item reminders
- **kotlinx.serialization JSON 1.7.3** for a versioned single-document store and exports
- **minSdk 26**, **target/compileSdk 35**, JDK 17
- No network permission, no analytics SDK, no login SDK, no image-loading stack

## Runtime shape

```text
MainActivity
  └─ DayViewModel (AndroidViewModel)
       ├─ DayRepository ── DayStore ── SharedPreferences("daytoday_store_v1")
       │                    └─ DataCodec (JSON schema v1, Markdown export)
       ├─ ReminderScheduler ── WorkManager ── ReminderWorker
       └─ DayWidgetProvider.updateAll

DayToDayRoot (Compose)
  ├─ DayTheme / DayPalette / UiStrings (en, zh, ja)
  ├─ TodayScreen ── SkyBackground, SentenceFlow, WeatherPill, FAB
  ├─ BeforeScreen ── MonthSection ── CalendarCell (OKLab swatch)
  ├─ DayDetailScreen ── settled SentenceFlow, look-backs
  └─ Sheets: WeatherPicker, Composer, Reflection, CarryOver, Settings,
             LookBackDialog, ConfirmDialog, SnackbarHost
```

## Data model

`DayState` is a map of ISO local date → `DayEntry`, plus `AppSettings`.

`BeforeScreen` groups written days by month and renders months in **newest-first** order so recent skies are immediately visible on a phone; within a month the grid still runs in calendar order and ends at today. The compact header leaves the calendar above the fold. This is a deliberate mobile adaptation of the public site's long-form reading order.

```text
DayEntry
  date: "2026-12-06"
  morning: SUNNY?
  ending: CLOUDY?
  items: [ DayItem(id, text, glyph, kind, time?, done, resolution?) ]
  reflection: String
  writtenAt: "08:30"?
  settledAt: "04:00"?
  lookBacks: [ LookBack(id, date, text) ]
```

- `glyph` is the Reicon name chosen by `DayLogic.guessGlyph` (or the user).
- `kind` is `INTENTION` (“Hoping to”), `REMEMBER` (“Don’t forget”) or `ALSO` (“Also,” / “另外，”), the third clause recovered from the IPA's localized strings.
- `resolution` records what happened to an intention left open when yesterday closed: `CARRIED`, `LET_GO`, or `TICKED`. Only yesterday can still be in the unresolved state.
- `StoreEnvelope` adds `schema`, `app`, `upstreamVersion`, `exportedAt`, and optional `settings`; it is used for both the preferences document and exports. Decoding validates schema, dates, duplicate days, item counts/lengths and HH:mm strings before accepting a backup.

## The 4 AM logical day

`DayLogic.activeDate(now)` returns yesterday's date when the local hour is `< 4`.
`DayStateRules.normalize` runs after every repository read/write:

1. Future-dated entries are not shown (the calendar never writes tomorrow).
2. Entries before the active day with a `writtenAt` receive `settledAt = "04:00"` if missing.
3. For the immediately preceding logical day, unfinished intentions with no resolution remain pending so Today can offer **Bring to today / I did it / Let it go**.
4. For days older than yesterday, any unresolved intention becomes `LET_GO` without a modal or a failure badge.

`DayRepository.resolveYesterdayItem` copies a carried item to today with a new id, marks yesterday's item `CARRIED`, or marks it `TICKED`/`LET_GO`. Ticking sets `done = true`; nothing else rewrites a settled sentence.

## Concurrency and state

`DayRepository` owns a `StateFlow<DayState>`. Each mutation re-reads the small JSON envelope from SharedPreferences first, normalizes it, applies the change, writes only when something changed, and publishes the new state. That lets the home-screen widget's broadcast receiver complete an item without racing an edit in the activity. `DayViewModel` refreshes on resume and every 30 s, which also closes the day at 4 AM and updates Auto light/dark without a background service.

## Sky rendering

The public web app uses WebGL2; the Android port uses a normal Compose `Canvas` for compatibility and battery sanity:

- background = paper/night token
- bottom `reach` fraction filled with animated leading→trailing OKLab colours
- two corner radial glows, a central drifting glow, and fine static grain
- the top of the reach is faded with `BlendMode.DstIn` so the sky rises out of the paper rather than having a hard edge
- 680 ms colour crossfades and an 820 ms cubic ease-out for reach changes
- drift pauses on settled day detail (`drift = false`)
- calendar cells and weather badges use the exact 155° OKLab stops from `SkyMath.swatch`

The full 4×3 mesh recipe is still implemented in `SkyMath.meshColors` and unit-tested, so a future GPU renderer can consume the recovered data without changing the palette code. The Canvas implementation is intentionally documented as an adaptation, not a claim of bit-identical pixels.

## Sentence engine

`SentenceBuilder` returns a flat `List<SentenceToken>`:

- English: one token per word so a strike can travel across an item's words with per-word duration/delay; punctuation lives on the token as `punct`; item words carry `ownerId`, `canInteract`, glyph/check/tilde and `strike*` fields.
- Chinese / Japanese: phrase-sized tokens with `spaced = false`, so CJK wraps by phrase and keeps full-width punctuation attached.
- Live tense: Today feels → weather; Hoping to → joined intentions; Don’t forget → joined memories; Also, → joined notes; Ended → selected/prompt weather.
- Past tense: Woke up / Wanted to / Remembered / Ended; unfinished non-memory intentions become tilde tokens.

`SentenceFlow` lays out tokens with `FlowRow`, renders inline Reicon glyphs (or the custom green check sticker), animates a draw-with-content pen line, and dispatches taps (toggle) and long-press (edit) through token metadata. Weather tokens open the picker with `weatherEnding` telling the root which field to update.

## Inline Flow Editing (Today page)

- `model/InlineFlowModels.kt` defines `InlineUiMode { IDLE, EDITING_TODO, EDITING_NOTE }`, `TodoGroup { NORMAL, REMINDER }`, `InlineTodoItem(id, text, completed, group, glyph, time)` and `InlineFlowState(mode, draftTodo, noteText)`. `InlineCommit` returns an optional `addedTodo`/`savedNote`; the UI only writes `addedTodo` to `DayRepository` on commit.
- `engine/InlineFlow.kt` maps persisted `DayEntry` items into `todoItems` (INTENTION → NORMAL, REMEMBER → REMINDER), keeps ALSO notes separate, computes stats only from NORMAL persisted items, and holds the zh/en/ja sentence copy plus the pure `inlineAccessoryHint` rules.
- `ui/InlineTodaySentence.kt` renders the complete main sentence in one `FlowRow`. Punctuation is attached inside the same FlowRow child as its preceding item/input/weather pill so it cannot be orphaned at the start of a wrapped line. In idle the primary slot ends with a compact circle `[+]`; in `editing_todo` the last normal item carries the separator and the input row is `[transparent BasicTextField] + stop`.
- The inline Todo field is a `BasicTextField` with no decoration border/background/padding, Jakarta SemiBold 29sp/37sp typography matching static tokens, transparent cursor/background and width measured by `TextMeasurer` from `draftTodo.ifBlank { placeholder }` (capped to the line width after punctuation reserve). Soft keyboard Done and hardware Enter both call `InlineFlowState.onReturn()`; this commits non-blank text, clears the draft and keeps editor focus. Empty Return exits. The dark Done capsule calls `onDone()`, commits, clears focus and hides the IME.
- Tapping the note enters `editing_note`: the text is replaced in place by a borderless transparent multiline BasicTextField with matching 19sp/27sp note typography. The vertical scroll re-anchors to `maxValue` whenever the keyboard changes the viewport, so the note and the `InputAccessoryBar` stay above the IME.
- The accessory bar is bottom-aligned with `WindowInsets.ime.union(WindowInsets.navigationBars).only(Bottom)`, giving it the exact IME top edge; the content column also applies `imePadding()` while editing. Its microcopy is derived only from `(mode, draftTodo.trim().isEmpty())`.
- Debug-only extras `--ez edit_todo true` / `--ez edit_note true` with optional `--es inline_draft "word"` drive the screenshot passes; they are ignored during normal use.

## Persistence and backup

- File: one JSON string under `state_json` in SharedPreferences `daytoday_store_v1`.
- Corrupt JSON is copied to `last_corrupt_state_json` before an empty state is returned, so it is not silently destroyed.
- `allowBackup` + backup/data-extraction rules include all shared preferences; Android Auto Backup can restore local data with the user's own Google backup.
- Export JSON is pretty-printed and validated on import. Import merges days by ISO date (incoming wins) and applies the backup's settings. It is **not** an importer for original iOS files.
- Markdown export is chronological, uses the settled English sentence, blockquotes reflections, and lists look-backs.

## Notifications / WorkManager

- Channel `daytoday_gentle_nudges`, no vibration, no badge; notifications are optional and the permission is requested only when a nudge switch is turned on.
- Morning periodic nudge: skipped if today already has a morning or is written.
- Evening periodic nudge: skipped if an ending exists; uses the custom evening line when set, otherwise the localized question.
- Timed item: one `OneTimeWorkRequest` scheduled at HH:mm − 15 min, unique by `date + itemId`. Toggling done, deleting or editing cancels/reschedules. The worker re-reads state and skips stale/complete items.
- WorkManager persists across app restarts and device reboots. Doze can delay a reminder; this is deliberate for a gentle app rather than an exact-alarm clock.

## Widget and shortcut

- `DayWidgetProvider` renders a RemoteViews layout with the date, live sentence, two weather chips and up to four tappable items. Toggling an item or cycling the morning/ending weather broadcasts to the provider, uses `DayRepository` to write SharedPreferences, then refreshes all widget ids. The root tap opens `MainActivity`. The weather chips mirror the IPA's `SetMorningIntent(weather)` and `SetEveningIntent(weather)` App Intents.
- A static launcher shortcut (`res/xml/shortcuts.xml`) targets `dev.daytoday.android.action.ADD_TO_TODAY`, which opens the composer directly. This is the Android stand-in for iOS Control Center / Action button “Add to today”.

## Tests

JVM-only tests cover:

- `SkyMathTest`: palette values, OKLab endpoints/blending, 12-colour mesh, tone keys and 24 h wrap, swatch stops, CSS gradient line geometry.
- `DayLogicTest`: 4 AM active date, time parsing/formatting, English/Chinese/Japanese item parsing, glyph heuristics, spoken-list splitting, next occurrence delay.
- `SentenceBuilderTest`: exact English live sentence, joins/punctuation, check/strike/tilde fields, time tokens, Chinese phrase tokens, Japanese ending prompt, blank page prompt.
- `DataAndRulesTest`: encode/decode round-trip, JSON/Markdown export, malformed backups rejected, yesterday pending rules, older-day let-go, yesterday edit window, demo data integrity.

The regular CI workflow runs the 40 JVM tests and builds both APKs. A separate manual workflow, `.github/workflows/emulator-smoke.yml`, boots an API 34 Pixel 6 emulator on GitHub's runner, installs the debug APK, launches with the documented `seed_demo` / `open_before` / `open_day_offset` / `open_composer` / `open_settings` / `lock_preview` / `edit_todo` / `edit_note` extras, captures eleven screenshots into `docs/screenshots/` (including inline Todo empty/typing/after-Enter-commit and inline note editing), and fails if `adb logcat` shows `FATAL EXCEPTION` or `Process: dev.daytoday.android`. Run `50171407472` completed this smoke pass with eleven screenshots and no crash log; the Enter-commit screenshot shows the committed item with stats `1 of 4 done` while the cleared input remains focused.

## Deliberate non-goals

- Copying the iOS binary, asset catalog, icon, or sticker art
- iCloud sync or any account system
- StoreKit “Supporter Pack” purchases (this port adds no paywall and no purchases)
- Google Play billing, Play Store listing, or production signing; the release APK from CI is signed with the standard debug key for direct installation
- Lock-screen widgets across arbitrary OEM launchers
