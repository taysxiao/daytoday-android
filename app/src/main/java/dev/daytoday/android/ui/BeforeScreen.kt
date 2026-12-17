package dev.daytoday.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.engine.SkyMath
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Before: the calendar of small skies. It only contains days up to today;
 * tapping a written past day opens its settled sentence, while today's cell
 * returns to the live page.
 */
@Composable
fun BeforeScreen(
    state: DayState,
    activeDate: LocalDate,
    onBackToToday: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDay: (String) -> Unit,
    onSelectToday: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val activeMonth = YearMonth.from(activeDate)
    val activeIso = DayLogic.iso(activeDate)
    val writtenDays = state.days.values.filter { it.isWritten }
    val earliest = writtenDays.minOfOrNull { runCatching { DayLogic.parseDate(it.date) }.getOrNull() ?: activeDate } ?: activeDate
    val months = remember(earliest, activeMonth) {
        val list = mutableListOf<YearMonth>()
        var m = YearMonth.from(earliest)
        while (!m.isAfter(activeMonth)) {
            list += m
            m = m.plusMonths(1)
        }
        list
    }
    val hasPast = state.days.values.any { entry ->
        entry.date < activeIso && (entry.isWritten || entry.lookBacks.isNotEmpty())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionPill(label = strings.today, onClick = onBackToToday)
            Spacer(Modifier.weight(1f))
            HeaderIconButton(
                glyph = "sliders",
                contentDescription = strings.settingsTitle,
                onClick = onOpenSettings,
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "intro") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.before.uppercase(),
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.beforeHeadline,
                        color = palette.ink,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        letterSpacing = (-0.8).sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings.beforeBody,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 23.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }

            if (!hasPast) {
                item(key = "empty") {
                    Text(
                        text = strings.emptyHistory,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.pill)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }

            items(months, key = { it.toString() }) { month ->
                MonthSection(
                    month = month,
                    state = state,
                    activeDate = activeDate,
                    activeMonth = activeMonth,
                    onOpenDay = onOpenDay,
                    onSelectToday = onSelectToday,
                )
            }

            item(key = "stops") {
                Row(
                    modifier = Modifier.padding(top = 12.dp, bottom = 30.dp, start = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlyphIcon("arrowDown", modifier = Modifier.size(14.dp), tint = palette.meta)
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = strings.stopsAtToday,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthSection(
    month: YearMonth,
    state: DayState,
    activeDate: LocalDate,
    activeMonth: YearMonth,
    onOpenDay: (String) -> Unit,
    onSelectToday: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val activeIso = DayLogic.iso(activeDate)
    val locale = strings.locale
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val initials = remember(locale, firstDayOfWeek) {
        (0..6).map { offset ->
            val dow = DayOfWeek.of(((firstDayOfWeek.value - 1 + offset) % 7) + 1)
            dow.getDisplayName(TextStyle.NARROW, locale)
        }
    }

    val monthEntries = remember(state, month) {
        state.days.values.filter { entry ->
            entry.isWritten && runCatching { YearMonth.from(DayLogic.parseDate(entry.date)) == month }.getOrDefault(false)
        }
    }
    val writtenCount = monthEntries.size
    val summary = if (month == activeMonth) {
        strings.monthSoFar(writtenCount)
    } else {
        val topWeather = monthEntries.mapNotNull { it.morning }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        strings.monthWritten(writtenCount, topWeather?.let { strings.weatherName(it) } ?: "")
    }

    val firstDay = month.atDay(1)
    val lastDay = if (month == activeMonth) activeDate else month.atEndOfMonth()
    val leading = (firstDay.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val cellCount = leading + lastDay.dayOfMonth
    val rowCount = (cellCount + 6) / 7

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(top = 24.dp),
    ) {
        Text(
            text = strings.monthHeading(firstDay),
            color = palette.ink,
            fontFamily = Jakarta,
            fontWeight = FontWeight.Bold,
            fontSize = 25.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.4).sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = summary,
            color = palette.meta,
            fontFamily = Jakarta,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            for (initial in initials) {
                Text(
                    text = initial,
                    color = palette.meta,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(5.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            for (row in 0 until rowCount) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0..6) {
                        val index = row * 7 + col
                        val dayOfMonth = index - leading + 1
                        if (dayOfMonth < 1 || dayOfMonth > lastDay.dayOfMonth) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(3.5.dp)
                                    .aspectRatio(0.93f),
                            )
                        } else {
                            val date = month.atDay(dayOfMonth)
                            val iso = DayLogic.iso(date)
                            val entry = state.days[iso]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(3.5.dp)
                                    .aspectRatio(0.93f),
                            ) {
                                CalendarCell(
                                    date = date,
                                    entry = entry,
                                    isToday = iso == activeIso,
                                    onOpenDay = onOpenDay,
                                    onSelectToday = onSelectToday,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarCell(
    date: LocalDate,
    entry: DayEntry?,
    isToday: Boolean,
    onOpenDay: (String) -> Unit,
    onSelectToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val shape = RoundedCornerShape(13.dp)
    val hasEntry = entry != null && (entry.isWritten || entry.lookBacks.isNotEmpty())
    val morning = entry?.morning
    val hasSwatch = hasEntry && morning != null
    val clickable = isToday || hasEntry
    val description = buildString {
        append(strings.dateLine(date))
        if (isToday) append(", ").append(strings.todayCell)
        if (hasSwatch && morning != null) {
            append(", ").append(strings.weatherName(morning))
            entry?.ending?.takeIf { it != morning }?.let { append(" → ").append(strings.weatherName(it)) }
        } else if (!hasEntry) {
            append(", ").append(strings.blankDay)
        }
    }
    val onClick = {
        if (isToday) onSelectToday() else if (entry != null) onOpenDay(entry.date)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (clickable) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else Modifier,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.TopStart,
    ) {
        when {
            hasSwatch && morning != null -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .skySwatch(morning, entry?.ending, shape),
                )
            }
            hasEntry || isToday -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(palette.quietFill, shape)
                        .border(1.2.dp, palette.quiet, shape),
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(palette.quietFill.copy(alpha = 0.48f), shape)
                        .border(1.2.dp, palette.quiet, shape),
                )
            }
        }

        if (isToday) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(1.2.dp)
                    .border(2.dp, palette.ink, RoundedCornerShape(12.dp)),
            )
        }

        val numberColor = when {
            hasSwatch && morning != null && SkyMath.palette(morning).isDark -> Color.White
            hasSwatch || isToday || hasEntry -> palette.ink
            else -> palette.meta
        }
        Text(
            text = date.dayOfMonth.toString(),
            color = numberColor,
            fontFamily = Jakarta,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(start = 8.dp, top = 6.dp),
        )
    }
}
