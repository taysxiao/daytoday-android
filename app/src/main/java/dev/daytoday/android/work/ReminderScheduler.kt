package dev.daytoday.android.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.model.AppSettings
import dev.daytoday.android.model.DayItem
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules the two optional daily nudges and one-off reminders that arrive
 * fifteen minutes before an item's time. WorkManager persists across app
 * restarts and device reboots.
 */
object ReminderScheduler {
    const val KEY_KIND = "kind"
    const val KEY_DATE = "date"
    const val KEY_ITEM_ID = "item_id"
    const val KEY_LEAD_MINUTES = "lead_minutes"
    const val KIND_MORNING = "morning"
    const val KIND_EVENING = "evening"
    const val KIND_TASK = "task"

    private const val WORK_MORNING = "daytoday-nudge-morning"
    private const val WORK_EVENING = "daytoday-nudge-evening"

    fun rescheduleNudges(
        context: Context,
        settings: AppSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(WORK_MORNING)
        wm.cancelUniqueWork(WORK_EVENING)
        if (settings.morningNudge) {
            wm.enqueueUniquePeriodicWork(
                WORK_MORNING,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic(KIND_MORNING, DayLogic.delayUntilNext(settings.morningTime, now).toMillis()),
            )
        }
        if (settings.eveningNudge) {
            wm.enqueueUniquePeriodicWork(
                WORK_EVENING,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic(KIND_EVENING, DayLogic.delayUntilNext(settings.eveningTime, now).toMillis()),
            )
        }
    }

    private fun periodic(kind: String, initialDelayMs: Long) =
        PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_KIND to kind))
            .addTag("daytoday-nudge")
            .build()

    private fun taskWorkName(date: String, itemId: String): String = "daytoday-task-$date-$itemId"

    /** Schedule a reminder for today's timed item, if its lead time is still ahead. */
    fun scheduleTask(
        context: Context,
        dateIso: String,
        item: DayItem,
        now: ZonedDateTime = ZonedDateTime.now(),
        leadMinutes: Int = 15,
    ) {
        val time = DayLogic.parseHhmm(item.time ?: return) ?: return
        if (item.done) return
        val activeIso = DayLogic.iso(DayLogic.activeDate(now, context.settingsDayStart()))
        if (dateIso != activeIso) return
        val target = now.withHour(time.hour).withMinute(time.minute).withSecond(0).withNano(0)
        val safeLead = leadMinutes.coerceIn(1, 240)
        val remindAt = target.minusMinutes(safeLead.toLong())
        if (!remindAt.isAfter(now)) return
        val delay = java.time.Duration.between(now, remindAt).toMillis().coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    KEY_KIND to KIND_TASK,
                    KEY_DATE to dateIso,
                    KEY_ITEM_ID to item.id,
                    KEY_LEAD_MINUTES to safeLead,
                ),
            )
            .addTag("daytoday-task")
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            taskWorkName(dateIso, item.id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelTask(context: Context, dateIso: String, itemId: String) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(taskWorkName(dateIso, itemId))
    }

    private fun Context.settingsDayStart(): String {
        val raw = getSharedPreferences("daytoday_store_v1", Context.MODE_PRIVATE).getString("state_json", null)
            ?: return "04:00"
        return runCatching { dev.daytoday.android.data.DataCodec.decodeStore(raw).settings.dayStartTime }
            .getOrDefault("04:00")
    }
}
