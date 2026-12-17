package dev.daytoday.android.engine

import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.DayState
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.Resolution
import java.time.ZonedDateTime

data class PendingFromYesterday(
    val date: String,
    val items: List<DayItem>,
)

/**
 * Pure rollover rules shared by the repository and the unit tests.
 */
object DayStateRules {
    const val ROLLOVER_LABEL = "04:00"

    /**
     * Settles every day older than the active logical day. Yesterday's open
     * intentions stay unresolved so the Today screen can offer to carry them,
     * let them go, or tick them off. Older unresolved items quietly let go.
     */
    fun normalize(state: DayState, now: ZonedDateTime): DayState {
        val active = DayLogic.activeDate(now, state.settings.dayStartTime)
        val activeIso = DayLogic.iso(active)
        val yesterdayIso = DayLogic.iso(active.minusDays(1))
        val rolloverLabel = DayLogic.parseHhmm(state.settings.dayStartTime)?.let(DayLogic::hhmm) ?: ROLLOVER_LABEL
        val out = LinkedHashMap<String, DayEntry>()

        for ((key, original) in state.days) {
            val date = runCatching { DayLogic.parseDate(key) }.getOrNull()
            if (date == null) continue
            if (key == activeIso || key > activeIso) {
                if (key == activeIso) out[key] = original
                continue
            }

            var entry = original
            if (entry.settledAt == null && entry.writtenAt != null) {
                entry = entry.copy(settledAt = rolloverLabel)
            }

            if (key < yesterdayIso) {
                val settled = entry.items.map { item ->
                    if (item.kind == ItemKind.INTENTION && !item.done && item.resolution == null) {
                        item.copy(resolution = Resolution.LET_GO)
                    } else {
                        item
                    }
                }
                entry = entry.copy(items = settled)
            }

            if (entry.isWritten || entry.lookBacks.isNotEmpty()) out[key] = entry
        }

        return state.copy(days = out)
    }

    /**
     * Open intentions from the immediately preceding logical day. These are
     * the items the Today screen offers to bring forward.
     */
    fun pendingFromYesterday(state: DayState, now: ZonedDateTime): PendingFromYesterday? {
        val active = DayLogic.activeDate(now, state.settings.dayStartTime)
        val yesterdayIso = DayLogic.iso(active.minusDays(1))
        val entry = state.days[yesterdayIso] ?: return null
        val pending = entry.items.filter {
            it.kind == ItemKind.INTENTION && !it.done && it.resolution == null
        }
        return if (pending.isEmpty()) null else PendingFromYesterday(yesterdayIso, pending)
    }

    /** True while a past day is still yesterday in logical-day terms. */
    fun canEditAsYesterday(dateIso: String, now: ZonedDateTime, dayStartTime: String = "04:00"): Boolean {
        val active = DayLogic.activeDate(now, dayStartTime)
        return dateIso == DayLogic.iso(active.minusDays(1))
    }
}
