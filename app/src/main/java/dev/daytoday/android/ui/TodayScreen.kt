package dev.daytoday.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.engine.inlineAccessoryHint
import dev.daytoday.android.engine.inlineAlsoItems
import dev.daytoday.android.engine.inlineSentenceCopy
import dev.daytoday.android.engine.inlineTodoItems
import dev.daytoday.android.engine.todoStats
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.InlineCommit
import dev.daytoday.android.model.InlineFlowState
import dev.daytoday.android.model.InlineUiMode
import dev.daytoday.android.model.ItemKind
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val InlineFlowStateSaver = listSaver<InlineFlowState, String>(
    save = { listOf(it.mode.name, it.draftTodo, it.noteText) },
    restore = { values ->
        InlineFlowState(
            mode = runCatching { InlineUiMode.valueOf(values[0]) }.getOrDefault(InlineUiMode.IDLE),
            draftTodo = values.getOrElse(1) { "" },
            noteText = values.getOrElse(2) { "" },
        )
    },
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun TodayScreen(
    entry: DayEntry?,
    activeDate: LocalDate,
    now: ZonedDateTime,
    pendingCount: Int,
    onOpenSettings: () -> Unit,
    onOpenBefore: () -> Unit,
    onOpenWeather: (Boolean) -> Unit,
    onToggleItem: (String) -> Unit,
    onEditItem: (DayItem) -> Unit,
    onOpenComposer: (ItemKind) -> Unit,
    onLongPressAdd: () -> Unit,
    onOpenCarry: () -> Unit,
    onAddInlineTodo: (String) -> Unit,
    onSaveInlineNote: (String) -> Unit,
    startEditMode: String? = null,
    startEditDraft: String = "",
    onStartEditConsumed: () -> Unit = {},
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val language = LocalDayLanguage.current
    val settings = LocalDaySettings.current
    val haptics = rememberGentleHaptics()
    val todayIso = DayLogic.iso(activeDate)
    val effective = entry ?: DayEntry(date = todayIso)

    // Structured view model: only persisted items live in todoItems. The draft
    // is a separate field of InlineFlowState, so it never enters the stats.
    val todoItems = remember(effective) { effective.inlineTodoItems() }
    val alsoItems = remember(effective) { effective.inlineAlsoItems() }
    val (doneCount, total) = remember(todoItems) { todoStats(todoItems) }
    val allDone = total > 0 && doneCount == total
    val showEndingPrompt = effective.morning != null && (
        DayLogic.isEvening(now, settings.eveningStartTime) || allDone || effective.reflection.isNotBlank()
        )
    val copy = remember(language) { inlineSentenceCopy(language) }

    var flowState by rememberSaveable(stateSaver = InlineFlowStateSaver) { mutableStateOf(InlineFlowState()) }
    val mode = flowState.mode
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val todoFocusRequester = remember { FocusRequester() }
    val noteFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    fun commitTodo(commit: InlineCommit) {
        flowState = commit.state
        commit.addedTodo?.let { text ->
            haptics.select()
            onAddInlineTodo(text)
        }
    }

    fun submitFromReturn() {
        val commit = flowState.onReturn()
        commitTodo(commit)
        if (commit.state.mode == InlineUiMode.IDLE) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    fun submitFromDone() {
        val commit = flowState.onDone()
        flowState = commit.state
        commit.addedTodo?.let { text ->
            haptics.select()
            onAddInlineTodo(text)
        }
        commit.savedNote?.let(onSaveInlineNote)
        focusManager.clearFocus()
        keyboard?.hide()
    }

    fun onDraftChanged(value: String) {
        if (value.contains('\n') || value.contains('\r')) {
            val beforeBreak = value.substringBefore('\n').substringBefore('\r')
            if (beforeBreak != flowState.draftTodo) flowState = flowState.editDraft(beforeBreak)
            submitFromReturn()
        } else {
            flowState = flowState.editDraft(value)
        }
    }

    fun onNoteChanged(value: String) {
        val next = flowState.editNote(value)
        flowState = next
        onSaveInlineNote(next.noteText)
    }

    fun enterTodoEdit() {
        flowState = flowState.beginTodo()
    }

    fun enterNoteEdit() {
        flowState = flowState.beginNote(effective.reflection)
    }

    fun openReminderComposer() {
        if (flowState.mode == InlineUiMode.EDITING_TODO) {
            val commit = flowState.onDone()
            flowState = commit.state
            commit.addedTodo?.let { text ->
                haptics.select()
                onAddInlineTodo(text)
            }
            focusManager.clearFocus()
            keyboard?.hide()
        }
        haptics.tap()
        onOpenComposer(ItemKind.REMEMBER)
    }

    BackHandler(enabled = mode != InlineUiMode.IDLE) {
        submitFromDone()
    }

    LaunchedEffect(todayIso) {
        if (flowState.mode != InlineUiMode.IDLE) flowState = InlineFlowState()
    }

    LaunchedEffect(startEditMode) {
        when (startEditMode) {
            "todo" -> flowState = flowState.beginTodo(startEditDraft)
            "note" -> flowState = flowState.beginNote(startEditDraft.ifEmpty { effective.reflection })
            else -> Unit
        }
        if (startEditMode != null) onStartEditConsumed()
    }

    LaunchedEffect(mode) {
        when (mode) {
            InlineUiMode.EDITING_TODO -> {
                delay(90)
                todoFocusRequester.requestFocus()
                keyboard?.show()
            }
            InlineUiMode.EDITING_NOTE -> {
                delay(90)
                noteFocusRequester.requestFocus()
                keyboard?.show()
            }
            InlineUiMode.IDLE -> {
                if (scrollState.value > 0) {
                    delay(100)
                    scrollState.animateScrollTo(0)
                }
            }
        }
    }

    // The keyboard can open after the first frame (and slowly on a cold start).
    // Re-scroll whenever the scrollable viewport/content size settles so the
    // note editor always rests above the accessory bar.
    LaunchedEffect(mode, scrollState.maxValue) {
        if (mode == InlineUiMode.EDITING_NOTE && scrollState.maxValue > 0) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val baseReach = if (effective.morning == null) 0f else 0.42f
    val targetReach = (baseReach + doneCount * 0.1f + if (effective.ending != null) 0.04f else 0f).coerceAtMost(0.88f)
    val animatedReach by animateFloatAsState(
        targetValue = targetReach,
        animationSpec = tween(820, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "today-sky-reach",
    )
    val hourFloat = now.hour + now.minute / 60f
    val roundedHour = (hourFloat * 2f).roundToInt() / 2f

    val metaText = when {
        allDone -> strings.allDoneRest
        effective.writtenAt != null -> {
            val time = DayLogic.displayTime(effective.writtenAt, language)
            strings.writtenMeta(time, doneCount, total)
        }
        else -> ""
    }

    val accessoryInsets = WindowInsets.ime
        .union(WindowInsets.navigationBars)
        .only(WindowInsetsSides.Bottom)

    Box(modifier = Modifier.fillMaxSize()) {
        SkyBackground(
            leading = effective.morning,
            trailing = effective.ending ?: effective.morning,
            reach = animatedReach,
            hour = roundedHour,
            drift = true,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .then(if (mode != InlineUiMode.IDLE) Modifier.imePadding() else Modifier),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderIconButton(
                    glyph = "calendar",
                    contentDescription = strings.before,
                    onClick = {
                        haptics.tap()
                        onOpenBefore()
                    },
                )
                Spacer(Modifier.weight(1f))
                HeaderIconButton(
                    glyph = "sliders",
                    contentDescription = strings.settingsTitle,
                    onClick = onOpenSettings,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 28.dp),
            ) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = strings.dateLine(activeDate),
                    color = palette.meta,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    letterSpacing = 0.1.sp,
                )
                Spacer(Modifier.height(12.dp))

                InlineTodaySentence(
                    entry = effective,
                    language = language,
                    mode = mode,
                    draftTodo = flowState.draftTodo,
                    todoItems = todoItems,
                    alsoItems = alsoItems,
                    showEndingPrompt = showEndingPrompt,
                    onDraftChange = ::onDraftChanged,
                    onReturn = ::submitFromReturn,
                    onPlusClick = {
                        haptics.tap()
                        enterTodoEdit()
                    },
                    onReminderAddClick = ::openReminderComposer,
                    onToggleTodo = { item ->
                        haptics.select()
                        onToggleItem(item.id)
                    },
                    onEditTodo = { item ->
                        effective.items.firstOrNull { it.id == item.id }?.let(onEditItem)
                    },
                    onOpenWeather = { ending -> onOpenWeather(ending) },
                    todoFocusRequester = todoFocusRequester,
                )

                if (metaText.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = metaText,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }

                Spacer(Modifier.height(16.dp))
                DottedRule()
                Spacer(Modifier.height(15.dp))
                if (mode == InlineUiMode.EDITING_NOTE) {
                    InlineNoteInput(
                        value = flowState.noteText,
                        placeholder = strings.oneLineAboutToday,
                        desc = copy.noteInputDesc,
                        language = language,
                        onValueChange = ::onNoteChanged,
                        focusRequester = noteFocusRequester,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                } else {
                    val noteClickable = if (mode == InlineUiMode.IDLE) {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    haptics.tap()
                                    enterNoteEdit()
                                },
                            )
                    } else {
                        Modifier
                    }
                    Text(
                        text = effective.reflection.ifBlank { strings.oneLineAboutToday },
                        color = if (effective.reflection.isBlank()) palette.ghost else palette.ink,
                        fontFamily = Jakarta,
                        fontStyle = if (effective.reflection.isBlank()) FontStyle.Normal else if (language == "en") FontStyle.Italic else FontStyle.Normal,
                        fontWeight = FontWeight.Medium,
                        fontSize = 19.sp,
                        lineHeight = 27.sp,
                        letterSpacing = (-0.1).sp,
                        modifier = noteClickable.padding(vertical = 2.dp),
                    )
                }

                if (pendingCount > 0) {
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.pill)
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onOpenCarry,
                            )
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        GlyphIcon("clock", modifier = Modifier.size(16.dp), tint = palette.meta)
                        Text(
                            text = "${strings.carryTitle} · $pendingCount",
                            color = palette.ink,
                            fontFamily = Jakarta,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                    }
                }
                Spacer(Modifier.height(120.dp))
            }
        }

        if (mode == InlineUiMode.IDLE) {
            // A quiet hint that the days before are one pull away.
            Text(
                text = strings.pullDownForBefore,
                color = palette.meta,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 94.dp),
            )

            // The round add button stays one tap from the board.
            val fabInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 26.dp)
                    .size(58.dp)
                    .shadow(
                        elevation = if (palette.dark) 8.dp else 14.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = Color(0x33965014),
                        spotColor = Color(0x55965014),
                    )
                    .clip(CircleShape)
                    .background(if (palette.dark) Color(0xFF272320) else Color.White)
                    .combinedClickable(
                        interactionSource = fabInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptics.tap()
                            enterTodoEdit()
                        },
                        onLongClick = {
                            haptics.select()
                            onLongPressAdd()
                        },
                    )
                    .semantics { contentDescription = strings.addToTodayHint },
                contentAlignment = Alignment.Center,
            ) {
                GlyphIcon(
                    glyph = "plus",
                    modifier = Modifier.size(27.dp),
                    tint = palette.ink,
                )
            }
        } else {
            InputAccessoryBar(
                hint = inlineAccessoryHint(flowState, copy),
                doneLabel = copy.doneLabel,
                onDone = {
                    haptics.tap()
                    submitFromDone()
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(accessoryInsets),
            )
        }
    }
}
