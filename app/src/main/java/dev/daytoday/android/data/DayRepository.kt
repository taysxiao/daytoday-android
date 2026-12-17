package dev.daytoday.android.data

import android.content.Context
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.engine.DayStateRules
import dev.daytoday.android.model.AppSettings
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.DayState
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.LookBack
import dev.daytoday.android.model.Resolution
import dev.daytoday.android.model.Weather
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.ZonedDateTime

/**
 * The single local source of truth. Every mutation re-reads the small
 * preferences envelope first so a tap from the home-screen widget and an edit
 * from the activity cannot overwrite one another.
 */
class DayRepository(context: Context) {
    private val store = DayStore(context)
    private val _state = MutableStateFlow(DayStateRules.normalize(store.load(), ZonedDateTime.now()))
    val state: StateFlow<DayState> = _state.asStateFlow()

    @Synchronized
    private fun mutate(now: ZonedDateTime, change: (DayState) -> DayState): DayState {
        val fresh = DayStateRules.normalize(store.load(), now)
        val next = DayStateRules.normalize(change(fresh), now)
        if (next != fresh) store.save(next)
        _state.value = next
        return next
    }

    fun refresh(now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { it }

    private fun ensureEntry(days: MutableMap<String, DayEntry>, date: String): DayEntry =
        days[date] ?: DayEntry(date = date)

    fun setMorning(date: String, weather: Weather, now: ZonedDateTime = ZonedDateTime.now()) = mutate(now) { state ->
        val days = state.days.toMutableMap()
        val old = ensureEntry(days, date)
        val stamp = old.writtenAt ?: DayLogic.hhmm(now)
        days[date] = old.copy(morning = weather, writtenAt = stamp)
        state.copy(days = days)
    }

    fun setEnding(date: String, weather: Weather, now: ZonedDateTime = ZonedDateTime.now()) = mutate(now) { state ->
        val days = state.days.toMutableMap()
        val old = ensureEntry(days, date)
        val stamp = old.writtenAt ?: DayLogic.hhmm(now)
        days[date] = old.copy(ending = weather, writtenAt = stamp)
        state.copy(days = days)
    }

    fun setReflection(date: String, text: String, now: ZonedDateTime = ZonedDateTime.now()) = mutate(now) { state ->
        val days = state.days.toMutableMap()
        val old = ensureEntry(days, date)
        val trimmed = text.trim().take(4000)
        days[date] = old.copy(
            reflection = trimmed,
            writtenAt = old.writtenAt ?: if (old.isWritten || trimmed.isNotBlank()) DayLogic.hhmm(now) else null,
        )
        state.copy(days = days)
    }

    fun addItem(date: String, item: DayItem, now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { state ->
        addItemTo(state, date, item, now)
    }

    fun addItems(date: String, items: List<DayItem>, now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { state ->
        var next = state
        for (item in items) next = addItemTo(next, date, item, now)
        next
    }

    private fun addItemTo(state: DayState, date: String, item: DayItem, now: ZonedDateTime): DayState {
        val days = state.days.toMutableMap()
        val old = ensureEntry(days, date)
        val clean = item.copy(text = item.text.trim().take(500), id = item.id.ifBlank { DayLogic.newId() })
        if (clean.text.isBlank()) return state
        days[date] = old.copy(items = old.items + clean, writtenAt = old.writtenAt ?: DayLogic.hhmm(now))
        return state.copy(days = days)
    }

    fun toggleItem(date: String, id: String, now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { state ->
        val entry = state.days[date] ?: return@mutate state
        val items = entry.items.map { item ->
            if (item.id == id) item.copy(done = !item.done, resolution = if (item.done) null else item.resolution) else item
        }
        state.copy(days = state.days + (date to entry.copy(items = items)))
    }

    fun updateItem(
        date: String,
        id: String,
        text: String,
        glyph: String,
        kind: ItemKind,
        time: String?,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): DayState = mutate(now) { state ->
        val entry = state.days[date] ?: return@mutate state
        val items = entry.items.map { item ->
            if (item.id == id) item.copy(text = text.trim().take(500), glyph = glyph, kind = kind, time = time) else item
        }
        state.copy(days = state.days + (date to entry.copy(items = items)))
    }

    fun deleteItem(date: String, id: String, now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { state ->
        val entry = state.days[date] ?: return@mutate state
        val remaining = entry.items.filterNot { it.id == id }
        val updated = entry.copy(items = remaining)
        val days = state.days.toMutableMap()
        if (!updated.isWritten && updated.lookBacks.isEmpty()) days.remove(date) else days[date] = updated
        state.copy(days = days)
    }

    fun addLookBack(date: String, text: String, now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { state ->
        val cleaned = text.trim().take(2000)
        if (cleaned.isBlank()) return@mutate state
        val entry = state.days[date] ?: return@mutate state
        val active = DayLogic.activeDate(now, state.settings.dayStartTime)
        val note = LookBack(id = DayLogic.newId(), date = DayLogic.iso(active), text = cleaned)
        state.copy(days = state.days + (date to entry.copy(lookBacks = entry.lookBacks + note)))
    }

    /**
     * Resolves an open intention from yesterday. Carrying makes a fresh item
     * on today's page; ticking settles yesterday with a check; letting go
     * leaves a quiet tilde. The original day's record is never rewritten
     * beyond that one-morning window.
     */
    fun resolveYesterdayItem(
        fromDate: String,
        itemId: String,
        resolution: Resolution,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): DayState = mutate(now) { state ->
        val activeIso = DayLogic.iso(DayLogic.activeDate(now, state.settings.dayStartTime))
        val from = state.days[fromDate] ?: return@mutate state
        val item = from.items.firstOrNull { it.id == itemId } ?: return@mutate state
        if (item.kind != ItemKind.INTENTION || item.done || item.resolution != null) return@mutate state

        val resolvedItem = item.copy(
            done = resolution == Resolution.TICKED,
            resolution = resolution,
        )
        val updatedFrom = from.copy(items = from.items.map { if (it.id == itemId) resolvedItem else it })
        val days = state.days.toMutableMap()
        days[fromDate] = updatedFrom

        if (resolution == Resolution.CARRIED) {
            val today = days[activeIso] ?: DayEntry(date = activeIso, writtenAt = DayLogic.hhmm(now))
            val copy = DayItem(
                id = DayLogic.newId(),
                text = item.text,
                glyph = item.glyph,
                kind = ItemKind.INTENTION,
                time = item.time,
                done = false,
            )
            days[activeIso] = today.copy(
                items = today.items + copy,
                writtenAt = today.writtenAt ?: DayLogic.hhmm(now),
            )
        }
        state.copy(days = days)
    }

    fun setSettings(settings: AppSettings, now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { state ->
        state.copy(settings = settings)
    }

    /** Replaces only the current day and the preceding sample days. */
    fun replaceDays(days: List<DayEntry>, now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { state ->
        state.copy(days = days.associateBy { it.date })
    }

    fun clearDays(now: ZonedDateTime = ZonedDateTime.now()): DayState = mutate(now) { state ->
        state.copy(days = emptyMap())
    }

    fun importBackup(raw: String, now: ZonedDateTime = ZonedDateTime.now()): Int {
        val envelope = DataCodec.parseImport(raw)
        mutate(now) { state ->
            val merged = state.days.toMutableMap()
            for (entry in envelope.days) merged[entry.date] = entry
            state.copy(days = merged, settings = envelope.settings ?: state.settings)
        }
        return envelope.days.size
    }
}
