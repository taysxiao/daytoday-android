package dev.daytoday.android.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import dev.daytoday.android.model.ItemKind
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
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
    onOpenReflection: () -> Unit,
    onOpenCarry: () -> Unit,
) {
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    val language = LocalDayLanguage.current
    val settings = LocalDaySettings.current
    val haptics = rememberGentleHaptics()
    val todayIso = DayLogic.iso(activeDate)
    val effective = entry ?: DayEntry(date = todayIso)
    val intentions = effective.intentions
    val doneCount = intentions.count { it.done }
    val total = intentions.size
    val allDone = total > 0 && doneCount == total
    val showEndingPrompt = effective.morning != null && (
        DayLogic.isEvening(now, settings.eveningStartTime) || allDone || effective.reflection.isNotBlank()
        )
    val inlineAddLabel = if (effective.intentions.isEmpty()) strings.inlineAddOne else strings.inlineAddAnother

    val liveModel: SentenceModel = remember(effective, language, showEndingPrompt, inlineAddLabel) {
        SentenceBuilder.live(effective, language, showEndingPrompt, inlineAddLabel = inlineAddLabel)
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

    val showReflectionZone = true
    val reflectionOrPlaceholder = effective.reflection.ifBlank { strings.oneLineAboutToday }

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
                .statusBarsPadding(),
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
                    .verticalScroll(rememberScrollState())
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

                SentenceFlow(
                    model = liveModel,
                    fontSize = 29.sp,
                    lineHeight = 37.sp,
                    onItemClick = { token: SentenceToken ->
                        token.ownerId?.let { id ->
                            haptics.select()
                            onToggleItem(id)
                        }
                    },
                    onItemLongClick = { token ->
                        effective.items.firstOrNull { it.id == token.ownerId }?.let(onEditItem)
                    },
                    onWeatherClick = { ending -> onOpenWeather(ending) },
                    onInlineAdd = {
                        haptics.tap()
                        onOpenComposer(ItemKind.INTENTION)
                    },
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

                if (showReflectionZone) {
                    Spacer(Modifier.height(16.dp))
                    DottedRule()
                    Spacer(Modifier.height(15.dp))
                    Text(
                        text = reflectionOrPlaceholder,
                        color = if (effective.reflection.isBlank()) palette.ghost else palette.ink,
                        fontFamily = Jakarta,
                        fontStyle = if (effective.reflection.isBlank()) FontStyle.Normal else if (language == "en") FontStyle.Italic else FontStyle.Normal,
                        fontWeight = if (effective.reflection.isBlank()) FontWeight.Medium else FontWeight.Medium,
                        fontSize = 19.sp,
                        lineHeight = 27.sp,
                        letterSpacing = (-0.1).sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onOpenReflection,
                            )
                            .padding(vertical = 2.dp),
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
                        onOpenComposer(ItemKind.INTENTION)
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
                tint = if (palette.dark) palette.ink else palette.ink,
            )
        }
    }
}
