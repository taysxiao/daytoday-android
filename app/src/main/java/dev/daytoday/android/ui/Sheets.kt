package dev.daytoday.android.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.daytoday.android.BuildConfig
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.model.AppSettings
import dev.daytoday.android.model.Appearance
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.Resolution
import dev.daytoday.android.model.Weather
import kotlinx.coroutines.delay
import java.time.LocalTime

val itemGlyphChoices = listOf(
    "sparkle", "phone", "mail", "document", "book", "gift", "heart", "home",
    "shoe", "dumbbell", "bag", "tooth", "person", "pen", "code", "cup",
    "fork", "moon", "music", "send", "money", "leaf", "pin", "clock",
    "car", "plane", "pill", "cart", "ball", "paw", "scissors", "laundry",
    "broom", "water", "bin", "parcel", "laptop", "bike", "bus", "camera",
    "tv", "game", "key", "stethoscope", "school", "cake", "calendar",
).distinct()

@Composable
fun dayFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = LocalDayPalette.current.ink,
    unfocusedTextColor = LocalDayPalette.current.ink,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    cursorColor = LocalDayPalette.current.ink,
    focusedBorderColor = LocalDayPalette.current.ink,
    unfocusedBorderColor = LocalDayPalette.current.rule,
    focusedLabelColor = LocalDayPalette.current.ink,
    unfocusedLabelColor = LocalDayPalette.current.meta,
    focusedPlaceholderColor = LocalDayPalette.current.ghost,
    unfocusedPlaceholderColor = LocalDayPalette.current.ghost,
)

@Composable
private fun SheetDragHandle() {
    val palette = LocalDayPalette.current
    Box(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 5.dp)
            .size(width = 38.dp, height = 4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(palette.rule),
    )
}

@Composable
fun SelectPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 13,
    maxLines: Int = 1,
) {
    val palette = LocalDayPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.ink else palette.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) palette.background else palette.ink,
            fontFamily = Jakarta,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize.sp,
            lineHeight = (fontSize + 3).sp,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ActionPill(
    label: String,
    primary: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDayPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (primary) palette.ink else palette.pill)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (primary) palette.background else palette.ink,
            fontFamily = Jakarta,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Weather picker
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherPickerSheet(
    ending: Boolean,
    selected: Weather?,
    onSelect: (Weather) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val haptics = rememberGentleHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.ink,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Text(
                text = if (ending) strings.endingQuestion else strings.morningQuestion,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = 23.sp,
                lineHeight = 28.sp,
                color = palette.ink,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            for (pair in Weather.entries.chunked(2)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (weather in pair) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    haptics.select()
                                    onSelect(weather)
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WeatherBadge(
                                weather = weather,
                                size = 48.dp,
                                selected = selected == weather,
                            )
                            Spacer(Modifier.width(11.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.weatherName(weather),
                                    color = palette.ink,
                                    fontFamily = Jakarta,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    lineHeight = 21.sp,
                                    maxLines = 1,
                                )
                                Text(
                                    text = strings.weatherMeaning(weather),
                                    color = palette.meta,
                                    fontFamily = Jakarta,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Composer / edit item
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposerSheet(
    initial: DayItem?,
    defaultKind: ItemKind = ItemKind.INTENTION,
    onSave: (text: String, glyph: String, kind: ItemKind, time: String?) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val language = LocalDayLanguage.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }

    var text by remember(initial?.id) { mutableStateOf(initial?.text ?: "") }
    var kind by remember(initial?.id) { mutableStateOf(initial?.kind ?: defaultKind) }
    var kindTouched by remember(initial?.id) { mutableStateOf(initial != null) }
    var glyph by remember(initial?.id) { mutableStateOf(initial?.glyph ?: "sparkle") }
    var glyphTouched by remember(initial?.id) { mutableStateOf(initial != null) }
    var time by remember(initial?.id) { mutableStateOf(initial?.time) }
    var error by remember(initial?.id) { mutableStateOf(false) }

    fun pickTime() {
        val start = DayLogic.parseHhmm(time ?: "15:00") ?: LocalTime.of(15, 0)
        TimePickerDialog(
            context,
            { _, hour, minute ->
                time = "%02d:%02d".format(hour, minute)
            },
            start.hour,
            start.minute,
            DateFormat.is24HourFormat(context),
        ).show()
    }

    fun attemptSave() {
        if (text.isBlank()) {
            error = true
            return
        }
        val parsed = DayLogic.parseItem(text)
        val finalText = parsed.text.trim()
        if (finalText.isBlank()) {
            error = true
            return
        }
        onSave(
            finalText,
            if (glyphTouched) glyph else parsed.glyph,
            if (kindTouched) kind else parsed.kind,
            time ?: parsed.time,
        )
    }

    LaunchedEffect(initial?.id) {
        if (initial == null) {
            delay(320)
            runCatching { focusRequester.requestFocus() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.ink,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (initial == null) strings.composerTitle else strings.editTitle,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.4).sp,
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                )
                HeaderIconButton(
                    glyph = "xmark",
                    contentDescription = strings.close,
                    onClick = onDismiss,
                    tint = palette.meta,
                )
            }
            Spacer(Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SelectPill(
                    label = strings.kindIntention,
                    selected = kind == ItemKind.INTENTION,
                    onClick = {
                        kind = ItemKind.INTENTION
                        kindTouched = true
                    },
                    modifier = Modifier.weight(1f),
                    fontSize = 11,
                )
                SelectPill(
                    label = strings.kindRemember,
                    selected = kind == ItemKind.REMEMBER,
                    onClick = {
                        kind = ItemKind.REMEMBER
                        kindTouched = true
                    },
                    modifier = Modifier.weight(1f),
                    fontSize = 11,
                )
                SelectPill(
                    label = strings.kindAlso,
                    selected = kind == ItemKind.ALSO,
                    onClick = {
                        kind = ItemKind.ALSO
                        kindTouched = true
                    },
                    modifier = Modifier.weight(1f),
                    fontSize = 11,
                )
            }
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = text,
                onValueChange = { value ->
                    val capped = value.take(240)
                    text = capped
                    error = false
                    val guess = DayLogic.parseItem(capped)
                    if (!kindTouched) kind = guess.kind
                    if (!glyphTouched) glyph = guess.glyph
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                placeholder = { Text(strings.composerPlaceholder, color = palette.ghost) },
                textStyle = TextStyle(
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.Medium,
                    fontSize = 19.sp,
                    lineHeight = 25.sp,
                    color = palette.ink,
                ),
                shape = RoundedCornerShape(20.dp),
                colors = dayFieldColors(),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { attemptSave() }),
                supportingText = if (error) {
                    { Text(strings.composeEmpty, color = Color(0xFFC95145)) }
                } else null,
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.pill)
                    .clickable(onClick = { pickTime() })
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphIcon("clock", modifier = Modifier.size(21.dp), tint = palette.meta)
                Spacer(Modifier.width(9.dp))
                Text(
                    text = if (time == null) {
                        strings.addTime
                    } else {
                        "${strings.timeLabel} · ${DayLogic.displayTime(time, language)}"
                    },
                    color = palette.ink,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                )
                if (time != null) {
                    Text(
                        text = strings.clear,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { time = null }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            Text(
                text = strings.glyphLabel,
                color = palette.meta,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp),
            ) {
                items(itemGlyphChoices, key = { it }) { choice ->
                    val selected = glyph == choice
                    Box(
                        modifier = Modifier
                            .size(43.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.pill)
                            .border(
                                width = if (selected) 1.6.dp else 0.dp,
                                color = if (selected) palette.ink else Color.Transparent,
                                shape = RoundedCornerShape(13.dp),
                            )
                            .clickable {
                                glyph = choice
                                glyphTouched = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        StickerGlyph(
                            glyph = choice,
                            modifier = Modifier.size(29.dp),
                            tint = palette.ink,
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { attemptSave() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.background,
                ),
            ) {
                Text(
                    text = if (initial == null) strings.addButton else strings.saveChanges,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )
            }
            if (initial != null && onDelete != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = strings.delete,
                        color = Color(0xFFC95145),
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Reflection, look-back, confirmations, carry-over
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReflectionSheet(
    initial: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember(initial) { mutableStateOf(initial) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(320)
        runCatching { focusRequester.requestFocus() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.ink,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Text(
                text = strings.oneLineAboutToday,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                color = palette.ink,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(500) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                textStyle = TextStyle(
                    fontFamily = Jakarta,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontSize = 19.sp,
                    lineHeight = 27.sp,
                    color = palette.ink,
                ),
                shape = RoundedCornerShape(20.dp),
                colors = dayFieldColors(),
                placeholder = { Text(strings.tapToAddLine, color = palette.ghost) },
                maxLines = 4,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ActionPill(
                    label = strings.cancel,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                ActionPill(
                    label = strings.save,
                    primary = true,
                    onClick = { onSave(text.trim()) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun LookBackDialog(
    initial: String = "",
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.ink,
        textContentColor = palette.ink,
        title = {
            Text(strings.lookBackTitle, fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(600) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(strings.tapToAddLine, color = palette.ghost) },
                textStyle = TextStyle(fontFamily = Jakarta, fontSize = 16.sp, color = palette.ink),
                shape = RoundedCornerShape(16.dp),
                colors = dayFieldColors(),
                maxLines = 4,
            )
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = { onSave(text.trim()) },
            ) {
                Text(strings.save, color = if (text.isBlank()) palette.ghost else palette.ink, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = palette.meta, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.ink,
        textContentColor = palette.meta,
        title = {
            Text(title, fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        },
        text = {
            Text(body, fontFamily = Jakarta, fontSize = 15.sp, lineHeight = 22.sp)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirmLabel,
                    color = if (destructive) Color(0xFFC95145) else palette.ink,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = palette.meta, fontFamily = Jakarta, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CarryOverSheet(
    dateIso: String,
    items: List<DayItem>,
    onResolve: (itemId: String, resolution: Resolution) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val language = LocalDayLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.ink,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Text(
                text = strings.carryTitle,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                color = palette.ink,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = strings.carryBody,
                color = palette.meta,
                fontFamily = Jakarta,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(bottom = 14.dp),
            )
            for (item in items) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.pill)
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StickerGlyph(item.glyph, modifier = Modifier.size(25.dp), tint = palette.ink)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = item.text + (item.time?.let { " · " + DayLogic.displayTime(it, language) } ?: ""),
                            color = palette.ink,
                            fontFamily = Jakarta,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            lineHeight = 23.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(11.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ActionPill(
                            label = strings.bringToToday,
                            primary = true,
                            onClick = { onResolve(item.id, Resolution.CARRIED) },
                        )
                        ActionPill(label = strings.didIt, onClick = { onResolve(item.id, Resolution.TICKED) })
                        ActionPill(label = strings.letGo, onClick = { onResolve(item.id, Resolution.LET_GO) })
                    }
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(strings.close, color = palette.meta, fontFamily = Jakarta, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalDayPalette.current
    Text(
        text = text.uppercase(),
        color = palette.meta,
        fontFamily = Jakarta,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.25.sp,
        modifier = Modifier.padding(top = 22.dp, bottom = 9.dp, start = 2.dp),
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onSubtitleClick: (() -> Unit)? = null,
) {
    val palette = LocalDayPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.ink,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = palette.meta,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = if (onSubtitleClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSubtitleClick)
                        .padding(vertical = 2.dp, horizontal = 1.dp)
                } else Modifier,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.background,
                checkedTrackColor = palette.ink,
                checkedBorderColor = palette.ink,
                uncheckedThumbColor = palette.meta,
                uncheckedTrackColor = palette.quietFill,
                uncheckedBorderColor = palette.rule,
            ),
        )
    }
}

@Composable
private fun SettingActionRow(
    glyph: String,
    title: String,
    onClick: () -> Unit,
    danger: Boolean = false,
) {
    val palette = LocalDayPalette.current
    val tint = if (danger) Color(0xFFC95145) else palette.ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(glyph, modifier = Modifier.size(22.dp), tint = if (danger) tint else palette.meta)
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = tint,
            fontFamily = Jakarta,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        GlyphIcon(
            glyph = "arrowRight",
            modifier = Modifier.size(18.dp),
            tint = if (danger) tint.copy(alpha = 0.65f) else palette.ghost,
        )
    }
}

@Composable
private fun SettingTimeRow(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val language = LocalDayLanguage.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = palette.ink,
            fontFamily = Jakarta,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(palette.pill)
                .padding(horizontal = 13.dp, vertical = 7.dp),
        ) {
            Text(
                text = DayLogic.displayTime(value, language),
                color = palette.ink,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    onSettings: (AppSettings) -> Unit,
    onExportJson: () -> Unit,
    onExportMarkdown: () -> Unit,
    onImport: () -> Unit,
    onLoadSample: () -> Unit,
    onClearDays: () -> Unit,
    onOpenSupporterPack: () -> Unit,
    selectedAppIcon: String,
    onSelectAppIcon: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val language = LocalDayLanguage.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var eveningDraft by remember {
        mutableStateOf(
            if (settings.eveningMessage == "How did today end?" && language != "en") "" else settings.eveningMessage,
        )
    }
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingPermissionAction?.invoke()
        } else {
            Toast.makeText(context, strings.notificationsBlocked, Toast.LENGTH_LONG).show()
        }
        pendingPermissionAction = null
    }

    fun withNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingPermissionAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    fun pickTime(current: String, onPicked: (String) -> Unit) {
        val start = DayLogic.parseHhmm(current) ?: LocalTime.of(8, 0)
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked("%02d:%02d".format(hour, minute)) },
            start.hour,
            start.minute,
            DateFormat.is24HourFormat(context),
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.ink,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.settingsTitle,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        lineHeight = 30.sp,
                        letterSpacing = (-0.4).sp,
                        color = palette.ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.settingsSubtitle,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }
                HeaderIconButton(
                    glyph = "xmark",
                    contentDescription = strings.close,
                    onClick = onDismiss,
                    tint = palette.meta,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.pill)
                    .clickable(onClick = onOpenSupporterPack)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.supporterPackTitle,
                        color = palette.ink,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.supporterPackSummary,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                GlyphIcon("arrowRight", modifier = Modifier.size(18.dp), tint = palette.meta)
            }

            SectionLabel(strings.appearance)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                for ((appearance, label) in listOf(
                    Appearance.AUTO to strings.appearanceAuto,
                    Appearance.LIGHT to strings.appearanceLight,
                    Appearance.DARK to strings.appearanceDark,
                )) {
                    SelectPill(
                        label = label,
                        selected = settings.appearance == appearance,
                        onClick = { onSettings(settings.copy(appearance = appearance)) },
                        modifier = Modifier.weight(1f),
                        fontSize = 12,
                        maxLines = 2,
                    )
                }
            }
            if (settings.appearance == Appearance.AUTO) {
                Spacer(Modifier.height(2.dp))
                SettingTimeRow(
                    label = strings.lightStartsAt,
                    value = settings.autoLightTime,
                    onClick = { pickTime(settings.autoLightTime) { onSettings(settings.copy(autoLightTime = it)) } },
                )
                SettingTimeRow(
                    label = strings.darkStartsAt,
                    value = settings.autoDarkTime,
                    onClick = { pickTime(settings.autoDarkTime) { onSettings(settings.copy(autoDarkTime = it)) } },
                )
            }
            Spacer(Modifier.height(8.dp))
            SettingSwitchRow(
                title = strings.haptics,
                subtitle = strings.hapticsDetail,
                checked = settings.haptics,
                onCheckedChange = { onSettings(settings.copy(haptics = it)) },
            )

            SectionLabel(strings.appIconTitle)
            Text(
                text = strings.appIconDetail,
                color = palette.meta,
                fontFamily = Jakarta,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (option in launcherIconOptions) {
                    val selected = selectedAppIcon == option.key
                    val label = if (option.key == "original") {
                        strings.iconOriginal
                    } else {
                        option.key.replaceFirstChar { ch -> ch.uppercase() }
                    }
                    Column(
                        modifier = Modifier
                            .width(70.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectAppIcon(option.key) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(option.res),
                            contentDescription = label,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) palette.ink else Color.Transparent,
                                    shape = RoundedCornerShape(15.dp),
                                ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            color = if (selected) palette.ink else palette.meta,
                            fontFamily = Jakarta,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            SectionLabel(strings.timeBoundaries)
            SettingTimeRow(
                label = strings.dayStartsAt,
                value = settings.dayStartTime,
                onClick = { pickTime(settings.dayStartTime) { onSettings(settings.copy(dayStartTime = it)) } },
            )
            SettingTimeRow(
                label = strings.eveningStartsAt,
                value = settings.eveningStartTime,
                onClick = { pickTime(settings.eveningStartTime) { onSettings(settings.copy(eveningStartTime = it)) } },
            )

            SectionLabel(strings.lockSection)
            SettingSwitchRow(
                title = strings.appLock,
                subtitle = strings.appLockDetail,
                checked = settings.appLock,
                onCheckedChange = { checked ->
                    if (checked) {
                        if (canUseAppLock(context)) {
                            onSettings(settings.copy(appLock = true))
                        } else {
                            Toast.makeText(context, strings.lockUnavailable, Toast.LENGTH_LONG).show()
                        }
                    } else {
                        onSettings(settings.copy(appLock = false))
                    }
                },
            )

            SectionLabel(strings.nudges)
            Text(
                text = strings.nudgesDetail,
                color = palette.meta,
                fontFamily = Jakarta,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(start = 2.dp, bottom = 5.dp),
            )
            SettingSwitchRow(
                title = strings.morningReminder,
                subtitle = DayLogic.displayTime(settings.morningTime, language),
                checked = settings.morningNudge,
                onCheckedChange = { checked ->
                    if (checked) {
                        withNotificationPermission { onSettings(settings.copy(morningNudge = true)) }
                    } else {
                        onSettings(settings.copy(morningNudge = false))
                    }
                },
                onSubtitleClick = {
                    pickTime(settings.morningTime) { onSettings(settings.copy(morningTime = it)) }
                },
            )
            SettingSwitchRow(
                title = strings.eveningReminder,
                subtitle = DayLogic.displayTime(settings.eveningTime, language),
                checked = settings.eveningNudge,
                onCheckedChange = { checked ->
                    if (checked) {
                        withNotificationPermission { onSettings(settings.copy(eveningNudge = true)) }
                    } else {
                        onSettings(settings.copy(eveningNudge = false))
                    }
                },
                onSubtitleClick = {
                    pickTime(settings.eveningTime) { onSettings(settings.copy(eveningTime = it)) }
                },
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = eveningDraft,
                onValueChange = { value ->
                    val capped = value.take(140)
                    eveningDraft = capped
                    onSettings(settings.copy(eveningMessage = capped))
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(strings.eveningWords, fontFamily = Jakarta, fontSize = 13.sp)
                },
                textStyle = TextStyle(fontFamily = Jakarta, fontSize = 15.sp, color = palette.ink),
                shape = RoundedCornerShape(16.dp),
                colors = dayFieldColors(),
                singleLine = true,
                placeholder = {
                    Text(strings.eveningWordsHint, color = palette.ghost, fontSize = 13.sp)
                },
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.taskReminderLead,
                color = palette.meta,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 2.dp, bottom = 7.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (minutes in listOf(5, 10, 15, 30, 60)) {
                    SelectPill(
                        label = strings.minutesBefore(minutes),
                        selected = settings.taskReminderMinutes == minutes,
                        onClick = { onSettings(settings.copy(taskReminderMinutes = minutes)) },
                        fontSize = 12,
                    )
                }
            }

            SectionLabel(strings.languageLabel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((value, label) in listOf(
                    "system" to strings.languageSystem,
                    "en" to strings.languageEnglish,
                    "zh" to strings.languageChinese,
                    "ja" to strings.languageJapanese,
                )) {
                    SelectPill(
                        label = label,
                        selected = settings.language == value,
                        onClick = { onSettings(settings.copy(language = value)) },
                        fontSize = 13,
                    )
                }
            }

            SectionLabel(strings.dataTitle)
            SettingActionRow("code", strings.exportJson, onExportJson)
            SettingActionRow("book", strings.exportMarkdown, onExportMarkdown)
            SettingActionRow("send", strings.importBackup, onImport)
            SettingActionRow("sparkle", strings.loadSample, onLoadSample)
            SettingActionRow("bin", strings.clearAll, onClearDays, danger = true)

            SectionLabel(strings.aboutTitle)
            Text(
                text = strings.unofficialNote,
                color = palette.meta,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.aboutBody,
                color = palette.meta,
                fontFamily = Jakarta,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${strings.sourceAndIssues}  ·  ${BuildConfig.UPSTREAM_VERSION}",
                color = palette.ink,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        runCatching { uriHandler.openUri(BuildConfig.PROJECT_URL) }
                    }
                    .padding(vertical = 7.dp, horizontal = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareExportSheet(
    onShareToday: () -> Unit,
    onExportMarkdown: () -> Unit,
    onExportJson: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.ink,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Text(
                text = strings.shareExport,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                color = palette.ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.shareExportBody,
                color = palette.meta,
                fontFamily = Jakarta,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            SettingActionRow("send", strings.shareToday, onShareToday)
            SettingActionRow("book", strings.exportMarkdown, onExportMarkdown)
            SettingActionRow("code", strings.exportJson, onExportJson)
            Spacer(Modifier.height(6.dp))
            ActionPill(
                label = strings.close,
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupporterPackSheet(onDismiss: () -> Unit) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.ink,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = strings.supporterPackTitle,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = palette.ink,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = strings.supporterPackSummary,
                color = palette.meta,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.supporterPackSheetBody,
                color = palette.ink,
                fontFamily = Jakarta,
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.height(18.dp))
            ActionPill(
                label = strings.close,
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

/**
 * Keeps the permission callback usable without leaking a Context into
 * remember state across configuration changes.
 */
@Suppress("unused")
private fun unusedContextHint(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
