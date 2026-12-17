package dev.daytoday.android

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.daytoday.android.data.DataCodec
import dev.daytoday.android.data.DayRepository
import dev.daytoday.android.data.DemoData
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.model.AppSettings
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.DayState
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.LookBack
import dev.daytoday.android.model.Resolution
import dev.daytoday.android.model.Weather
import dev.daytoday.android.widget.DayWidgetProvider
import dev.daytoday.android.work.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/**
 * Holds the local day state and exposes small intent-sized actions to the
 * Compose screens. It also owns the gentle reminder scheduling side effects.
 */
class DayViewModel(application: Application) : AndroidViewModel(application) {
    private val app: Application = application
    private val repository = DayRepository(application)
    val state: StateFlow<DayState> = repository.state

    private val _now = MutableStateFlow(ZonedDateTime.now())
    val now: StateFlow<ZonedDateTime> = _now.asStateFlow()

    init {
        repository.refresh(_now.value)
        ReminderScheduler.rescheduleNudges(application, state.value.settings, _now.value)
        viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                tick()
            }
        }
        viewModelScope.launch {
            state.collect { DayWidgetProvider.updateAll(app) }
        }
    }

    /** Called on resume and by the 30-second tick; handles the 4 AM rollover. */
    fun tick() {
        _now.value = ZonedDateTime.now()
        repository.refresh(_now.value)
    }

    fun setMorning(date: String, weather: Weather): DayState =
        repository.setMorning(date, weather, _now.value)

    fun setEnding(date: String, weather: Weather): DayState =
        repository.setEnding(date, weather, _now.value)

    fun setReflection(date: String, text: String): DayState =
        repository.setReflection(date, text, _now.value)

    fun addItem(date: String, item: DayItem, schedule: Boolean = true): DayState {
        val updated = repository.addItem(date, item, _now.value)
        if (schedule && item.time != null && !item.done) {
            ReminderScheduler.scheduleTask(app, date, item, _now.value, updated.settings.taskReminderMinutes)
        }
        return updated
    }

    fun addItems(date: String, items: List<DayItem>): DayState {
        var updated = state.value
        for (item in items) updated = repository.addItem(date, item, _now.value)
        val lead = updated.settings.taskReminderMinutes
        for (item in items) {
            if (item.time != null && !item.done) {
                ReminderScheduler.scheduleTask(app, date, item, _now.value, lead)
            }
        }
        return updated
    }

    fun toggleItem(date: String, id: String): DayState {
        val updated = repository.toggleItem(date, id, _now.value)
        val item = updated.days[date]?.items?.firstOrNull { it.id == id }
        if (item != null) {
            if (item.done) {
                ReminderScheduler.cancelTask(app, date, id)
            } else {
                ReminderScheduler.scheduleTask(app, date, item, _now.value, updated.settings.taskReminderMinutes)
            }
        }
        return updated
    }

    fun updateItem(
        date: String,
        id: String,
        text: String,
        glyph: String,
        kind: ItemKind,
        time: String?,
    ): DayState {
        ReminderScheduler.cancelTask(app, date, id)
        val updated = repository.updateItem(date, id, text, glyph, kind, time, _now.value)
        val item = updated.days[date]?.items?.firstOrNull { it.id == id }
        if (item != null && !item.done && item.time != null) {
            ReminderScheduler.scheduleTask(app, date, item, _now.value, updated.settings.taskReminderMinutes)
        }
        return updated
    }

    fun deleteItem(date: String, id: String): DayState {
        ReminderScheduler.cancelTask(app, date, id)
        return repository.deleteItem(date, id, _now.value)
    }

    fun addLookBack(date: String, text: String): DayState =
        repository.addLookBack(date, text, _now.value)

    fun resolveYesterdayItem(fromDate: String, itemId: String, resolution: Resolution): DayState {
        val fromItem = state.value.days[fromDate]?.items?.firstOrNull { it.id == itemId }
        val updated = repository.resolveYesterdayItem(fromDate, itemId, resolution, _now.value)
        if (resolution == Resolution.TICKED) {
            ReminderScheduler.cancelTask(app, fromDate, itemId)
        }
        if (resolution == Resolution.CARRIED && fromItem?.time != null) {
            val activeIso = DayLogic.iso(DayLogic.activeDate(_now.value, updated.settings.dayStartTime))
            updated.days[activeIso]?.items
                ?.filter { it.text == fromItem.text && it.time == fromItem.time && !it.done }
                ?.forEach {
                    ReminderScheduler.scheduleTask(app, activeIso, it, _now.value, updated.settings.taskReminderMinutes)
                }
        }
        return updated
    }

    fun setSettings(settings: AppSettings): DayState {
        val old = state.value.settings
        val updated = repository.setSettings(settings, _now.value)
        if (old.morningNudge != settings.morningNudge ||
            old.eveningNudge != settings.eveningNudge ||
            old.morningTime != settings.morningTime ||
            old.eveningTime != settings.eveningTime
        ) {
            ReminderScheduler.rescheduleNudges(app, updated.settings, _now.value)
        }
        if (old.taskReminderMinutes != settings.taskReminderMinutes) {
            val activeIso = DayLogic.iso(DayLogic.activeDate(_now.value, updated.settings.dayStartTime))
            updated.days[activeIso]?.items
                ?.filter { !it.done && it.time != null }
                ?.forEach {
                    ReminderScheduler.scheduleTask(app, activeIso, it, _now.value, updated.settings.taskReminderMinutes)
                }
        }
        return updated
    }

    fun loadSample() {
        val dayStart = state.value.settings.dayStartTime
        val active = DayLogic.activeDate(_now.value, dayStart)
        repository.replaceDays(DemoData.days(active, dayStart), _now.value)
    }

    fun clearDays() {
        repository.clearDays(_now.value)
    }

    fun exportJson(): String = DataCodec.exportJson(state.value)

    fun exportMarkdown(): String = DataCodec.exportMarkdown(state.value)

    fun importBackup(raw: String): Result<Int> = runCatching {
        val count = repository.importBackup(raw, _now.value)
        ReminderScheduler.rescheduleNudges(app, state.value.settings, _now.value)
        count
    }

    fun ensureEntry(date: String): DayEntry? = state.value.days[date]

    fun newLookBackId(): String = DayLogic.newId()

    @Suppress("unused")
    private fun placeholderLookBack(date: String): LookBack? = null
}
