package dev.daytoday.android.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.daytoday.android.engine.WeatherWords
import dev.daytoday.android.engine.inlineSentenceCopy
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.InlineTodoItem
import dev.daytoday.android.model.InlineUiMode
import dev.daytoday.android.model.TodoGroup

/**
 * The main Today sentence rendered as one wrapping [FlowRow]. Todo items are
 * structured [InlineTodoItem] values; the draft editor is a transparent,
 * auto-sized BasicTextField placed directly in the flow after the normal list.
 *
 * Punctuation is always attached to the token it follows (inside the same
 * FlowRow child) so commas/stops can never be orphaned at the start of a line.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun InlineTodaySentence(
    entry: DayEntry?,
    language: String,
    mode: InlineUiMode,
    draftTodo: String,
    todoItems: List<InlineTodoItem>,
    alsoItems: List<InlineTodoItem>,
    showEndingPrompt: Boolean,
    onDraftChange: (String) -> Unit,
    onReturn: () -> Unit,
    onPlusClick: () -> Unit,
    onReminderAddClick: () -> Unit,
    onToggleTodo: (InlineTodoItem) -> Unit,
    onEditTodo: (InlineTodoItem) -> Unit,
    onOpenWeather: (Boolean) -> Unit,
    todoFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 29.sp,
    lineHeight: TextUnit = 37.sp,
) {
    val palette = LocalDayPalette.current
    val copy = remember(language) { inlineSentenceCopy(language) }
    val letterSpacing = if (language == "en") (-0.015f * fontSize.value).sp else 0.sp
    val style = TextStyle(
        fontFamily = Jakarta,
        fontWeight = FontWeight.SemiBold,
        fontSize = fontSize,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
    )
    val iconSize = (fontSize.value * 0.82f).dp
    val checkSize = (fontSize.value * 0.90f).dp
    val normalTodos = todoItems.filter { it.group == TodoGroup.NORMAL }
    val reminderTodos = todoItems.filter { it.group == TodoGroup.REMINDER }
    val morning = entry?.morning
    val ending = entry?.ending
    val hasReminder = reminderTodos.isNotEmpty() || mode == InlineUiMode.EDITING_TODO
    val hasAlso = alsoItems.isNotEmpty()
    val hasEnding = ending != null || showEndingPrompt
    val afterMainStop = if (hasReminder || hasAlso || hasEnding) copy.clauseStop else copy.finalStop
    val afterReminderStop = if (hasAlso || hasEnding) copy.clauseStop else copy.finalStop
    val afterAlsoStop = if (hasEnding) copy.clauseStop else copy.finalStop

    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val placeholder = copy.inlinePlaceholder
    val measuredInputWidth = remember(draftTodo, placeholder, style, density) {
        val measured = measurer.measure(
            text = AnnotatedString(draftTodo.ifEmpty { placeholder }),
            style = style,
            maxLines = 1,
            softWrap = false,
        )
        with(density) { measured.size.width.toDp() }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Leave room for the leading separator and trailing stop on the same row.
        val punctuationReserve = (fontSize.value * 2.6f).dp
        val maxInputWidth = (maxWidth - punctuationReserve).coerceAtLeast((fontSize.value * 1.5f).dp)
        val inputWidth = measuredInputWidth.coerceIn((fontSize.value * 1.5f).dp, maxInputWidth)

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // Prefix: "今天是雾天。" / "Today feels sunny."
            InlineWord(copy.prefixLead, palette.lead, style)
            InlineWeatherToken(
                weather = morning,
                language = language,
                interactive = true,
                ending = false,
                fontSize = fontSize,
                lineHeight = lineHeight,
                iconSize = iconSize,
                stop = copy.clauseStop,
                style = style,
                onClick = { onOpenWeather(false) },
            )

            // Primary list: "还来得及：A、B..." then either [+] or the live draft input.
            InlineWord(copy.todoLead, palette.lead, style)
            normalTodos.forEachIndexed { index, item ->
                InlineTodoToken(
                    item = item,
                    trailing = if (index < normalTodos.lastIndex) copy.separator else "",
                    language = language,
                    style = style,
                    iconSize = iconSize,
                    checkSize = checkSize,
                    onClick = { onToggleTodo(item) },
                    onLongClick = { onEditTodo(item) },
                )
            }
            when (mode) {
                InlineUiMode.EDITING_TODO -> InlineTodoInput(
                    value = draftTodo,
                    onValueChange = onDraftChange,
                    onReturn = onReturn,
                    placeholder = placeholder,
                    leading = if (normalTodos.isNotEmpty()) copy.separator else "",
                    trailing = afterMainStop,
                    style = style,
                    width = inputWidth,
                    focusRequester = todoFocusRequester,
                )
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    InlinePlusButton(
                        desc = copy.addTodoDesc,
                        size = (fontSize.value * 0.86f).dp,
                        iconSize = (fontSize.value * 0.52f).dp,
                        onClick = onPlusClick,
                    )
                    InlineWord(afterMainStop, palette.lead, style)
                }
            }

            // Secondary slot: reminder group plus its small [+一件事] affordance.
            if (hasReminder) {
                InlineWord(copy.reminderLead, palette.lead, style)
                reminderTodos.forEachIndexed { index, item ->
                    InlineTodoToken(
                        item = item,
                        trailing = if (index < reminderTodos.lastIndex) copy.separator else "",
                        language = language,
                        style = style,
                        iconSize = iconSize,
                        checkSize = checkSize,
                        onClick = { onToggleTodo(item) },
                        onLongClick = { onEditTodo(item) },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (reminderTodos.isNotEmpty()) InlineWord(copy.separator, palette.lead, style)
                    InlineReminderAddButton(
                        label = copy.reminderAddLabel,
                        desc = copy.reminderAddDesc,
                        style = style,
                        fontSize = fontSize,
                        onClick = onReminderAddClick,
                    )
                    InlineWord(afterReminderStop, palette.lead, style)
                }
            }

            // Existing "Also," notes remain visible.
            if (hasAlso) {
                InlineWord(copy.alsoLead, palette.lead, style)
                alsoItems.forEachIndexed { index, item ->
                    InlineTodoToken(
                        item = item,
                        trailing = if (index < alsoItems.lastIndex) copy.separator else afterAlsoStop,
                        language = language,
                        style = style,
                        iconSize = iconSize,
                        checkSize = checkSize,
                        onClick = { onToggleTodo(item) },
                        onLongClick = { onEditTodo(item) },
                    )
                }
            }

            // Suffix: "最后是晴天。" / "Ended sunny."
            if (hasEnding) {
                InlineWord(copy.endingLead, palette.lead, style)
                InlineWeatherToken(
                    weather = ending,
                    language = language,
                    interactive = true,
                    ending = true,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    iconSize = iconSize,
                    stop = copy.finalStop,
                    style = style,
                    onClick = { onOpenWeather(true) },
                )
            }
        }
    }
}

@Composable
private fun InlineWord(text: String, color: Color, style: TextStyle) {
    if (text.isNotEmpty()) Text(text = text, color = color, style = style)
}

@Composable
private fun InlineWeatherToken(
    weather: dev.daytoday.android.model.Weather?,
    language: String,
    interactive: Boolean,
    ending: Boolean,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    iconSize: Dp,
    stop: String,
    style: TextStyle,
    onClick: () -> Unit,
) {
    val palette = LocalDayPalette.current
    Row(verticalAlignment = Alignment.Top) {
        WeatherPill(
            text = if (weather != null) WeatherWords.word(weather, language) else WeatherWords.prompt(language, ending),
            weather = weather,
            interactive = interactive,
            prompt = weather == null,
            fontSize = fontSize,
            lineHeight = lineHeight,
            iconSize = iconSize,
            onClick = onClick,
        )
        // A prompt already carries its own question mark; a chosen weather gets a stop.
        if (weather != null && stop.isNotEmpty()) {
            Text(
                text = stop,
                color = palette.lead,
                style = style,
                modifier = Modifier.padding(top = (fontSize.value * 0.10f).dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InlineTodoToken(
    item: InlineTodoItem,
    trailing: String,
    language: String,
    style: TextStyle,
    iconSize: Dp,
    checkSize: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val timeSuffix = item.time?.let { time ->
        " " + dev.daytoday.android.engine.DayLogic.displayTime(time, language)
    } ?: ""
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.completed) {
            StickerCheck(size = checkSize)
            Spacer(Modifier.width((style.fontSize.value * 0.15f).dp))
        } else {
            StickerGlyph(
                glyph = item.glyph,
                modifier = Modifier.size(iconSize),
                tint = palette.ink,
            )
            Spacer(Modifier.width((style.fontSize.value * 0.14f).dp))
        }
        Text(
            text = item.text + timeSuffix + trailing,
            style = style.copy(
                color = if (item.completed) palette.lead else palette.ink,
                textDecoration = if (item.completed) TextDecoration.LineThrough else null,
            ),
        )
    }
}

@Composable
private fun InlineTodoInput(
    value: String,
    onValueChange: (String) -> Unit,
    onReturn: () -> Unit,
    placeholder: String,
    leading: String,
    trailing: String,
    style: TextStyle,
    width: Dp,
    focusRequester: FocusRequester,
) {
    val palette = LocalDayPalette.current
    // The punctuation wraps with the input as one FlowRow child: "、[draft]。"。
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (leading.isNotEmpty()) InlineWord(leading, palette.lead, style)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .width(width)
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.NumPadEnter)) {
                        onReturn()
                        true
                    } else {
                        false
                    }
                }
                .semantics { contentDescription = placeholder },
            textStyle = style.copy(color = palette.ink),
            singleLine = true,
            cursorBrush = SolidColor(palette.ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onReturn() }),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = style.copy(color = palette.ghost),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (trailing.isNotEmpty()) InlineWord(trailing, palette.lead, style)
    }
}

@Composable
private fun InlinePlusButton(
    desc: String,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.pill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = "plus", modifier = Modifier.size(iconSize), tint = palette.ink)
    }
}

@Composable
private fun InlineReminderAddButton(
    label: String,
    desc: String,
    style: TextStyle,
    fontSize: TextUnit,
    onClick: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.pill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = desc }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(
            glyph = "plus",
            modifier = Modifier.size((fontSize.value * 0.48f).dp),
            tint = palette.ink,
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            style = style.copy(
                color = palette.ink,
                fontSize = (fontSize.value * 0.66f).sp,
                lineHeight = (fontSize.value * 0.84f).sp,
            ),
        )
    }
}

/**
 * The borderless, transparent note field shown in editing_note. Its width
 * follows the paragraph and its typography matches the idle note text.
 */
@Composable
fun InlineNoteInput(
    value: String,
    placeholder: String,
    desc: String,
    language: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDayPalette.current
    val style = TextStyle(
        color = palette.ink,
        fontFamily = Jakarta,
        fontStyle = if (language == "en") FontStyle.Italic else FontStyle.Normal,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.1).sp,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .semantics { contentDescription = desc },
        textStyle = style,
        cursorBrush = SolidColor(palette.ink),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.TopStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = style.copy(color = palette.ghost),
                    )
                }
                innerTextField()
            }
        },
    )
}

/** Floating accessory bar: dynamic hint on the left, dark Done capsule on the right. */
@Composable
fun InputAccessoryBar(
    hint: String,
    doneLabel: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDayPalette.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.background.copy(alpha = 0.96f))
            .padding(horizontal = 24.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = hint,
            color = palette.meta,
            fontFamily = Jakarta,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        val capsuleShape = RoundedCornerShape(50)
        Row(
            modifier = Modifier
                .clip(capsuleShape)
                .background(Color(0xFF17150F))
                .border(1.dp, if (palette.dark) Color(0xFF3E3831) else Color.Transparent, capsuleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onDone,
                )
                .widthIn(min = 80.dp)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = doneLabel,
                color = Color(0xFFFFF8EF),
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 19.sp,
            )
        }
    }
}
