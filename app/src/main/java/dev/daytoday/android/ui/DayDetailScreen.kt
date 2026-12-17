package dev.daytoday.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.engine.SentenceBuilder
import dev.daytoday.android.engine.SentenceModel
import dev.daytoday.android.engine.SentenceToken
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import java.time.LocalDate

/**
 * A settled day read back from Before. The sentence is in the past tense and
 * cannot be rewritten; only yesterday (before its one-morning window closes)
 * still lets you tick something off or fix a typo. A dated look-back can be
 * added to any past day, like writing in the margin.
 */
@Composable
fun DayDetailScreen(
    entry: DayEntry,
    canEditYesterday: Boolean,
    onBack: () -> Unit,
    onToggleItem: (String) -> Unit,
    onEditItem: (DayItem) -> Unit,
    onAddLookBack: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val language = LocalDayLanguage.current
    val date: LocalDate = remember(entry.date) { DayLogic.parseDate(entry.date) }
    val model: SentenceModel = remember(entry, language, canEditYesterday) {
        SentenceBuilder.past(entry, language, canEditYesterday)
    }
    val doneCount = entry.intentions.count { it.done }
    val total = entry.intentions.size
    val meta = when {
        entry.settledAt != null -> strings.settledMeta(
            DayLogic.displayTime(entry.writtenAt ?: "04:00", language),
            DayLogic.displayTime(entry.settledAt, language),
        )
        entry.writtenAt != null -> strings.writtenMeta(
            DayLogic.displayTime(entry.writtenAt, language),
            doneCount,
            total,
        )
        else -> ""
    }
    val reflectionStyle = if (language == "en") FontStyle.Italic else FontStyle.Normal
    val reflectionQuoted = when (language) {
        "ja" -> "「${entry.reflection.trim()}」"
        else -> "“${entry.reflection.trim()}”"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SkyBackground(
            leading = entry.morning,
            trailing = entry.ending ?: entry.morning,
            reach = 0.36f,
            hour = null,
            drift = false,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderIconButton(
                    glyph = "arrowRight",
                    contentDescription = strings.before,
                    onClick = onBack,
                    modifier = Modifier.rotate(180f),
                )
                Spacer(Modifier.weight(1f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.detailDate(date),
                    color = palette.meta,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(12.dp))

                if (model.tokens.isNotEmpty()) {
                    SentenceFlow(
                        model = model,
                        fontSize = 26.sp,
                        lineHeight = 34.sp,
                        onItemClick = { token: SentenceToken ->
                            if (canEditYesterday) token.ownerId?.let(onToggleItem)
                        },
                        onItemLongClick = if (canEditYesterday) {
                            { token ->
                                entry.items.firstOrNull { it.id == token.ownerId }?.let(onEditItem)
                            }
                        } else null,
                        onWeatherClick = null,
                    )
                    Spacer(Modifier.height(14.dp))
                }

                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }

                if (canEditYesterday) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = strings.yesterdayOpenHint,
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.pill)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    )
                }

                if (entry.reflection.isNotBlank()) {
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = reflectionQuoted,
                        color = palette.ink,
                        fontFamily = Jakarta,
                        fontStyle = reflectionStyle,
                        fontWeight = FontWeight.Medium,
                        fontSize = 19.sp,
                        lineHeight = 27.sp,
                        letterSpacing = (-0.1).sp,
                    )
                }

                if (entry.lookBacks.isNotEmpty()) {
                    Spacer(Modifier.height(26.dp))
                    Text(
                        text = strings.lookBackTitle.uppercase(),
                        color = palette.meta,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    for (note in entry.lookBacks.sortedBy { it.date }) {
                        Column(modifier = Modifier.padding(bottom = 11.dp)) {
                            Text(
                                text = runCatching { strings.shortDate(DayLogic.parseDate(note.date)) }.getOrDefault(note.date),
                                color = palette.meta,
                                fontFamily = Jakarta,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = note.text,
                                color = palette.ink,
                                fontFamily = Jakarta,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp,
                                lineHeight = 23.sp,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                ActionPill(label = strings.addLookBack, onClick = onAddLookBack)
                Spacer(Modifier.height(100.dp))
            }
        }
    }
}
