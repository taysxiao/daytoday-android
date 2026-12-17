package dev.daytoday.android.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.daytoday.android.MainActivity
import dev.daytoday.android.R
import dev.daytoday.android.data.DataCodec
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.model.AppSettings
import dev.daytoday.android.model.DayConstants
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.DayState
import dev.daytoday.android.ui.resolveLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime

/**
 * Posts at most one morning nudge, one evening nudge, or one timed item nudge.
 * The worker re-reads local state at delivery time so a completed item, a
 * skipped day, or a changed evening note never produces stale words.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        ensureChannel(context)
        val kind = inputData.getString(ReminderScheduler.KEY_KIND) ?: return@withContext Result.success()
        val now = ZonedDateTime.now()
        val prefs = context.getSharedPreferences("daytoday_store_v1", Context.MODE_PRIVATE)
        val raw = prefs.getString("state_json", null)
        val state = raw?.let { runCatching { DataCodec.decodeStore(it) }.getOrNull() } ?: DayState()
        val settings = state.settings
        val lang = resolveLanguage(settings.language)
        val activeIso = DayLogic.iso(DayLogic.activeDate(now, settings.dayStartTime))
        val entry = state.days[activeIso]

        var title = context.getString(R.string.app_name)
        var body: String? = null
        var requestCode = 5000

        when (kind) {
            ReminderScheduler.KIND_MORNING -> {
                if (entry?.morning != null || entry?.isWritten == true) return@withContext Result.success()
                body = when (lang) {
                    "zh" -> "今天的心情，是什么天气？"
                    "ja" -> "今日の気分は、どんな天気？"
                    else -> "What’s the weather of your mood today?"
                }
                requestCode = 5001
            }
            ReminderScheduler.KIND_EVENING -> {
                if (entry?.ending != null) return@withContext Result.success()
                val custom = settings.eveningMessage.trim()
                body = when {
                    custom.isNotEmpty() && custom != "How did today end?" -> custom
                    lang == "zh" -> "现在写下来，用你的原话。"
                    lang == "ja" -> "今、自分の言葉で書いてみて。"
                    else -> "Now write it down, in your own words."
                }
                requestCode = 5002
            }
            ReminderScheduler.KIND_TASK -> {
                val date = inputData.getString(ReminderScheduler.KEY_DATE) ?: return@withContext Result.success()
                val itemId = inputData.getString(ReminderScheduler.KEY_ITEM_ID) ?: return@withContext Result.success()
                if (date != activeIso) return@withContext Result.success()
                val item = state.days[date]?.items?.firstOrNull { it.id == itemId } ?: return@withContext Result.success()
                if (item.done) return@withContext Result.success()
                val lead = inputData.getInt(ReminderScheduler.KEY_LEAD_MINUTES, settings.taskReminderMinutes)
                    .coerceIn(1, 240)
                body = taskBody(item, lang, lead)
                requestCode = (date + itemId).hashCode()
            }
        }
        val text = body ?: return@withContext Result.success()
        post(context, title, text, requestCode)
        Result.success()
    }

    private fun taskBody(item: DayItem, lang: String, leadMinutes: Int): String {
        val t = DayLogic.displayTime(item.time, lang)
        return when (lang) {
            "zh" -> "${item.text}，$t，还有 $leadMinutes 分钟。"
            "ja" -> "${item.text}、$t。あと$leadMinutes 分。"
            else -> "${item.text} at $t, in $leadMinutes ${if (leadMinutes == 1) "minute" else "minutes"}."
        }
    }

    private fun post(context: Context, title: String, body: String, requestCode: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val contentIntent = PendingIntent.getActivity(context, requestCode, intent, flags)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_day)
            .setColor(0xFFF2B36B.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between the check and notify.
        }
    }

    companion object {
        const val CHANNEL_ID = "daytoday_gentle_nudges"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < 26) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                enableVibration(false)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
