package dev.daytoday.android.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.daytoday.android.DayViewModel
import dev.daytoday.android.MainActivity
import dev.daytoday.android.data.DataCodec
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.engine.DayStateRules
import dev.daytoday.android.engine.SentenceBuilder
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.Resolution
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.time.LocalDate

data class ComposerTarget(
    val dateIso: String,
    val initial: DayItem? = null,
    val defaultKind: ItemKind = ItemKind.INTENTION,
)

private fun writeTextToUri(context: Context, uri: Uri, text: String): Boolean =
    runCatching {
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: return@runCatching false
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        true
    }.getOrDefault(false)

private fun readTextLimited(context: Context, uri: Uri, maxChars: Int = 5_000_000): String? =
    runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
        input.bufferedReader(Charsets.UTF_8).use { reader ->
            val sb = StringBuilder()
            val buf = CharArray(8192)
            while (true) {
                val n = reader.read(buf)
                if (n < 0) break
                if (sb.length + n > maxChars) return@runCatching null
                sb.append(buf, 0, n)
            }
            sb.toString()
        }
    }.getOrNull()

private fun buildTodayShareText(
    entry: DayEntry?,
    activeDate: LocalDate,
    language: String,
    strings: UiStrings,
): String {
    val dateLine = strings.detailDate(activeDate)
    if (entry == null || !entry.hasVisibleText) return "$dateLine\n\n${strings.morningQuestion}"
    val model = SentenceBuilder.live(entry, language, showEndingPrompt = false)
    val sentence = StringBuilder()
    model.tokens.forEachIndexed { index, token ->
        sentence.append(token.text).append(token.punct)
        if (model.spaced && index != model.tokens.lastIndex) sentence.append(' ')
    }
    return buildString {
        append(dateLine).append("\n\n").append(sentence)
        if (entry.reflection.isNotBlank()) append("\n\n").append(entry.reflection)
    }
}

/**
 * Top-level application UI. It composes the Today page and Before calendar
 * with their bottom sheets, local import/export launchers, gentle speech
 * capture, and the app's deep-link extras used by the launcher shortcut and
 * screenshot automation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayToDayRoot(
    viewModel: DayViewModel,
    initialIntent: Intent? = null,
    intentEvents: Flow<Intent> = emptyFlow(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val now by viewModel.now.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val systemLocale = configuration.locales[0]
    val language = resolveLanguage(state.settings.language, systemLocale)
    val dark = resolveDark(state.settings, now.toLocalTime())

    DayTheme(dark = dark, language = language, settings = state.settings) {
        val palette = LocalDayPalette.current
        val strings = LocalDayStrings.current
        val context = LocalContext.current
        val view = LocalView.current
        val haptics = rememberGentleHaptics()
        val snackbarHostState = remember { SnackbarHostState() }

        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }

        val activeDate = remember(now, state.settings.dayStartTime) {
            DayLogic.activeDate(now, state.settings.dayStartTime)
        }
        val activeIso = remember(activeDate) { DayLogic.iso(activeDate) }
        val pending = remember(state, now) { DayStateRules.pendingFromYesterday(state, now) }

        var screen by rememberSaveable { mutableStateOf("today") }
        var selectedDateIso by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettings by rememberSaveable { mutableStateOf(false) }
        var weatherSheetOpen by rememberSaveable { mutableStateOf(false) }
        var weatherSheetEnding by rememberSaveable { mutableStateOf(false) }
        var reflectionOpen by rememberSaveable { mutableStateOf(false) }
        var pendingReflection by rememberSaveable { mutableStateOf(false) }
        var carrySheetOpen by rememberSaveable { mutableStateOf(false) }
        var carryAutoPromptedFor by rememberSaveable { mutableStateOf<String?>(null) }
        var confirmSample by rememberSaveable { mutableStateOf(false) }
        var confirmClear by rememberSaveable { mutableStateOf(false) }

        var composerTarget by remember { mutableStateOf<ComposerTarget?>(null) }
        var lookBackForDate by remember { mutableStateOf<String?>(null) }
        var pendingExport by remember { mutableStateOf<String?>(null) }
        var snackbarMessage by remember { mutableStateOf<String?>(null) }
        var shareSheetOpen by rememberSaveable { mutableStateOf(false) }
        var supporterPackOpen by rememberSaveable { mutableStateOf(false) }
        var locked by remember { mutableStateOf(state.settings.appLock) }
        var authInProgress by remember { mutableStateOf(false) }
        var selectedAppIcon by remember { mutableStateOf(savedLauncherIcon(context)) }
        var inlineStartMode by remember { mutableStateOf<String?>(null) }
        var inlineStartDraft by remember { mutableStateOf("") }

        LaunchedEffect(state.settings.appLock) {
            if (!state.settings.appLock) locked = false
        }
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, state.settings.appLock, locked, authInProgress) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP && state.settings.appLock && !locked && !authInProgress) {
                    locked = true
                    showSettings = false
                    weatherSheetOpen = false
                    composerTarget = null
                    reflectionOpen = false
                    lookBackForDate = null
                    shareSheetOpen = false
                    supporterPackOpen = false
                    confirmSample = false
                    confirmClear = false
                    carrySheetOpen = false
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        // --- Export / import -------------------------------------------------
        val exportJsonLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            val content = pendingExport
            pendingExport = null
            if (uri != null && content != null && !writeTextToUri(context, uri, content)) {
                snackbarMessage = strings.exportFailed
            }
        }
        val exportMarkdownLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("text/markdown"),
        ) { uri ->
            val content = pendingExport
            pendingExport = null
            if (uri != null && content != null && !writeTextToUri(context, uri, content)) {
                snackbarMessage = strings.exportFailed
            }
        }
        val importLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                val raw = readTextLimited(context, uri)
                if (raw == null) {
                    snackbarMessage = strings.importFailed
                } else {
                    viewModel.importBackup(raw)
                        .onSuccess { snackbarMessage = strings.imported(it) }
                        .onFailure { snackbarMessage = strings.importFailed }
                }
            }
        }

        fun requestJsonExport() {
            pendingExport = viewModel.exportJson()
            exportJsonLauncher.launch("day-to-day-${DataCodec.filenameStamp()}.json")
        }

        fun requestMarkdownExport() {
            pendingExport = viewModel.exportMarkdown()
            exportMarkdownLauncher.launch("day-to-day-${DataCodec.filenameStamp()}.md")
        }

        fun shareToday() {
            val text = buildTodayShareText(state.days[activeIso], activeDate, language, strings)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            runCatching {
                context.startActivity(Intent.createChooser(send, strings.shareToday))
            }.onFailure { snackbarMessage = strings.exportFailed }
        }

        // --- Gentle speech-to-items -----------------------------------------
        val speechLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    val parsed = DayLogic.parseSpoken(spoken, language)
                    val items = parsed.map { p ->
                        DayItem(
                            id = DayLogic.newId(),
                            text = p.text,
                            glyph = p.glyph,
                            kind = p.kind,
                            time = p.time,
                        )
                    }
                    if (items.isNotEmpty()) {
                        viewModel.addItems(activeIso, items)
                        snackbarMessage = strings.voiceAdded(items.size)
                    }
                }
            }
        }

        fun startVoice() {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    when (language) {
                        "zh" -> "zh-CN"
                        "ja" -> "ja-JP"
                        else -> "en-US"
                    },
                )
                putExtra(RecognizerIntent.EXTRA_PROMPT, strings.composerTitle)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            runCatching { speechLauncher.launch(intent) }
                .onFailure { snackbarMessage = strings.voiceUnavailable }
        }

        // --- Deep-link-like extras from the launcher shortcut / screenshots --
        fun handleIntent(intent: Intent?) {
            if (intent == null) return
            if (intent.getBooleanExtra(MainActivity.EXTRA_SEED_DEMO, false) && state.days.isEmpty()) {
                viewModel.loadSample()
            }
            val offset = intent.getIntExtra(MainActivity.EXTRA_OPEN_DAY_OFFSET, Int.MIN_VALUE)
            if (offset != Int.MIN_VALUE) {
                val day = activeDate.minusDays(offset.toLong())
                val iso = DayLogic.iso(day)
                if (offset == 0) {
                    screen = "today"
                } else {
                    screen = "before"
                    selectedDateIso = iso
                }
            }
            if (intent.getBooleanExtra(MainActivity.EXTRA_OPEN_BEFORE, false)) {
                screen = "before"
            }
            if (intent.action == MainActivity.ACTION_ADD_TO_TODAY ||
                intent.getBooleanExtra(MainActivity.EXTRA_OPEN_COMPOSER, false)
            ) {
                composerTarget = ComposerTarget(activeIso, null, ItemKind.INTENTION)
            }
            if (intent.getBooleanExtra(MainActivity.EXTRA_OPEN_SETTINGS, false)) {
                showSettings = true
            }
            if (intent.getBooleanExtra(MainActivity.EXTRA_LOCK_PREVIEW, false)) {
                locked = true
            }
            if (intent.getBooleanExtra(MainActivity.EXTRA_EDIT_TODO, false)) {
                screen = "today"
                selectedDateIso = null
                inlineStartDraft = intent.getStringExtra(MainActivity.EXTRA_INLINE_DRAFT) ?: ""
                inlineStartMode = "todo"
            }
            if (intent.getBooleanExtra(MainActivity.EXTRA_EDIT_NOTE, false)) {
                screen = "today"
                selectedDateIso = null
                inlineStartDraft = intent.getStringExtra(MainActivity.EXTRA_INLINE_DRAFT) ?: ""
                inlineStartMode = "note"
            }
        }

        LaunchedEffect(initialIntent) { handleIntent(initialIntent) }
        LaunchedEffect(intentEvents) {
            intentEvents.collect { handleIntent(it) }
        }

        // --- Transient UI reactions ------------------------------------------
        LaunchedEffect(snackbarMessage) {
            val message = snackbarMessage ?: return@LaunchedEffect
            snackbarHostState.showSnackbar(message)
            if (snackbarMessage == message) snackbarMessage = null
        }
        LaunchedEffect(pending?.date, activeIso) {
            if (pending != null && pending.date != carryAutoPromptedFor) {
                carryAutoPromptedFor = pending.date
                carrySheetOpen = true
            }
        }
        LaunchedEffect(pending, carrySheetOpen) {
            if (carrySheetOpen && pending == null) carrySheetOpen = false
        }
        LaunchedEffect(weatherSheetOpen, pendingReflection) {
            if (!weatherSheetOpen && pendingReflection) {
                delay(200)
                pendingReflection = false
                reflectionOpen = true
            }
        }

        val detailEntry = selectedDateIso?.let { state.days[it] }
        BackHandler(enabled = !locked && (detailEntry != null || screen == "before")) {
            if (detailEntry != null) selectedDateIso = null else screen = "today"
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
        ) {
            if (locked) {
                LockScreen(
                    onUnlocked = { locked = false },
                    onAuthStarted = { authInProgress = true },
                    onAuthEnded = { authInProgress = false },
                )
            } else {
            if (detailEntry != null) {
                DayDetailScreen(
                    entry = detailEntry,
                    canEditYesterday = DayStateRules.canEditAsYesterday(detailEntry.date, now, state.settings.dayStartTime),
                    onBack = { selectedDateIso = null },
                    onToggleItem = { id ->
                        haptics.select()
                        viewModel.toggleItem(detailEntry.date, id)
                    },
                    onEditItem = { item ->
                        composerTarget = ComposerTarget(detailEntry.date, item)
                    },
                    onAddLookBack = { lookBackForDate = detailEntry.date },
                )
            } else {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        if (targetState == "before") {
                            (slideInVertically(
                                animationSpec = tween(420),
                                initialOffsetY = { -it },
                            ) + fadeIn(tween(220))) togetherWith
                                (slideOutVertically(
                                    animationSpec = tween(420),
                                    targetOffsetY = { it / 7 },
                                ) + fadeOut(tween(260)))
                        } else {
                            (slideInVertically(
                                animationSpec = tween(360),
                                initialOffsetY = { -it / 7 },
                            ) + fadeIn(tween(240))) togetherWith
                                (slideOutVertically(
                                    animationSpec = tween(360),
                                    targetOffsetY = { -it },
                                ) + fadeOut(tween(240)))
                        }
                    },
                    label = "today-before",
                ) { target ->
                    if (target == "before") {
                        BeforeScreen(
                            state = state,
                            activeDate = activeDate,
                            onBackToToday = { screen = "today" },
                            onOpenSettings = { showSettings = true },
                            onShareExport = { shareSheetOpen = true },
                            onOpenDay = { iso -> selectedDateIso = iso },
                            onSelectToday = { screen = "today" },
                        )
                    } else {
                        PullToRefreshBox(
                            isRefreshing = false,
                            onRefresh = {
                                haptics.select()
                                screen = "before"
                            },
                            indicator = {},
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            TodayScreen(
                                entry = state.days[activeIso],
                                activeDate = activeDate,
                                now = now,
                                pendingCount = pending?.items?.size ?: 0,
                                onOpenSettings = { showSettings = true },
                                onOpenBefore = { screen = "before" },
                                onOpenWeather = { ending ->
                                    weatherSheetEnding = ending
                                    weatherSheetOpen = true
                                },
                                onToggleItem = { id -> viewModel.toggleItem(activeIso, id) },
                                onEditItem = { item ->
                                    composerTarget = ComposerTarget(activeIso, item)
                                },
                                onOpenComposer = { kind ->
                                    composerTarget = ComposerTarget(activeIso, null, kind)
                                },
                                onLongPressAdd = { startVoice() },
                                onOpenCarry = { carrySheetOpen = true },
                                onAddInlineTodo = { text ->
                                    val item = DayItem(
                                        id = DayLogic.newId(),
                                        text = text.trim(),
                                        glyph = DayLogic.guessGlyph(text),
                                        kind = ItemKind.INTENTION,
                                    )
                                    if (item.text.isNotBlank()) viewModel.addItem(activeIso, item)
                                },
                                onSaveInlineNote = { text -> viewModel.setReflection(activeIso, text) },
                                startEditMode = inlineStartMode,
                                startEditDraft = inlineStartDraft,
                                onStartEditConsumed = { inlineStartMode = null },
                            )
                        }
                    }
                }
            }

            // --- Sheets and dialogs -----------------------------------------
            if (weatherSheetOpen) {
                val entry = state.days[activeIso]
                WeatherPickerSheet(
                    ending = weatherSheetEnding,
                    selected = if (weatherSheetEnding) entry?.ending else entry?.morning,
                    onSelect = { weather ->
                        if (weatherSheetEnding) {
                            val hadEnding = entry?.ending != null
                            viewModel.setEnding(activeIso, weather)
                            if (!hadEnding && entry?.reflection.isNullOrBlank()) pendingReflection = true
                        } else {
                            viewModel.setMorning(activeIso, weather)
                        }
                        weatherSheetOpen = false
                    },
                    onDismiss = { weatherSheetOpen = false },
                )
            }

            composerTarget?.let { target ->
                val editing = target.initial
                ComposerSheet(
                    initial = editing,
                    defaultKind = target.defaultKind,
                    onSave = { text, glyph, kind, time ->
                        if (editing != null) {
                            viewModel.updateItem(target.dateIso, editing.id, text, glyph, kind, time)
                        } else {
                            viewModel.addItem(
                                target.dateIso,
                                DayItem(
                                    id = DayLogic.newId(),
                                    text = text,
                                    glyph = glyph,
                                    kind = kind,
                                    time = time,
                                ),
                            )
                        }
                        haptics.tap()
                        composerTarget = null
                    },
                    onDelete = if (editing != null) {
                        {
                            viewModel.deleteItem(target.dateIso, editing.id)
                            haptics.tap()
                            composerTarget = null
                        }
                    } else null,
                    onDismiss = { composerTarget = null },
                )
            }

            if (reflectionOpen) {
                ReflectionSheet(
                    initial = state.days[activeIso]?.reflection ?: "",
                    onSave = { text ->
                        viewModel.setReflection(activeIso, text)
                        reflectionOpen = false
                    },
                    onDismiss = { reflectionOpen = false },
                )
            }

            lookBackForDate?.let { date ->
                LookBackDialog(
                    onSave = { text ->
                        viewModel.addLookBack(date, text)
                        lookBackForDate = null
                    },
                    onDismiss = { lookBackForDate = null },
                )
            }

            if (carrySheetOpen && pending != null) {
                CarryOverSheet(
                    dateIso = pending.date,
                    items = pending.items,
                    onResolve = { itemId, resolution ->
                        haptics.select()
                        viewModel.resolveYesterdayItem(pending.date, itemId, resolution)
                    },
                    onDismiss = { carrySheetOpen = false },
                )
            }

            if (showSettings) {
                SettingsSheet(
                    settings = state.settings,
                    onSettings = { viewModel.setSettings(it) },
                    onExportJson = { requestJsonExport() },
                    onExportMarkdown = { requestMarkdownExport() },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onLoadSample = { confirmSample = true },
                    onClearDays = { confirmClear = true },
                    onOpenSupporterPack = {
                        showSettings = false
                        supporterPackOpen = true
                    },
                    selectedAppIcon = selectedAppIcon,
                    onSelectAppIcon = { key ->
                        runCatching { applyLauncherIcon(context, key) }
                            .onSuccess {
                                selectedAppIcon = key
                                snackbarMessage = strings.iconChanged
                            }
                            .onFailure { snackbarMessage = strings.exportFailed }
                    },
                    onDismiss = { showSettings = false },
                )
            }

            if (shareSheetOpen) {
                ShareExportSheet(
                    onShareToday = {
                        shareSheetOpen = false
                        shareToday()
                    },
                    onExportMarkdown = {
                        shareSheetOpen = false
                        requestMarkdownExport()
                    },
                    onExportJson = {
                        shareSheetOpen = false
                        requestJsonExport()
                    },
                    onDismiss = { shareSheetOpen = false },
                )
            }

            if (supporterPackOpen) {
                SupporterPackSheet(onDismiss = { supporterPackOpen = false })
            }

            if (confirmSample) {
                ConfirmDialog(
                    title = strings.loadSample,
                    body = strings.loadSampleConfirmBody,
                    confirmLabel = strings.loadSample,
                    onConfirm = {
                        viewModel.loadSample()
                        confirmSample = false
                        showSettings = false
                        screen = "today"
                        selectedDateIso = null
                        snackbarMessage = strings.sampleLoaded
                    },
                    onDismiss = { confirmSample = false },
                )
            }

            if (confirmClear) {
                ConfirmDialog(
                    title = strings.clearConfirmTitle,
                    body = strings.clearConfirmBody,
                    confirmLabel = strings.clearAll,
                    destructive = true,
                    onConfirm = {
                        viewModel.clearDays()
                        confirmClear = false
                        showSettings = false
                        screen = "today"
                        selectedDateIso = null
                        snackbarMessage = strings.daysCleared
                    },
                    onDismiss = { confirmClear = false },
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 98.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = palette.ink,
                    contentColor = palette.background,
                    actionColor = palette.background,
                    dismissActionContentColor = palette.background,
                )
            }
            }
        }
    }
}
