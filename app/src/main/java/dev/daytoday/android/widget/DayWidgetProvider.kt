package dev.daytoday.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import dev.daytoday.android.MainActivity
import dev.daytoday.android.R
import dev.daytoday.android.data.DayRepository
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.engine.SentenceBuilder
import dev.daytoday.android.engine.SkyMath
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.ui.resolveLanguage
import dev.daytoday.android.ui.stringsFor
import java.time.ZonedDateTime

/**
 * A home-screen widget that shows today's sentence and lets the person tap a
 * thing to finish it without opening the app. Tapping the background opens
 * Day to Day. This is the Android counterpart of the iOS Home Screen widget.
 */
class DayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateOne(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE) {
            val date = intent.getStringExtra(EXTRA_DATE) ?: return
            val itemId = intent.getStringExtra(EXTRA_ITEM_ID) ?: return
            runCatching {
                DayRepository(context).toggleItem(date, itemId, ZonedDateTime.now())
            }
            updateAll(context)
        }
    }

    private fun updateOne(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext
        val state = DayRepository(app).state.value
        val now = ZonedDateTime.now()
        val active = DayLogic.activeDate(now, state.settings.dayStartTime)
        val activeIso = DayLogic.iso(active)
        val entry = state.days[activeIso]
        val lang = resolveLanguage(state.settings.language)
        val strings = stringsFor(lang)
        val views = RemoteViews(app.packageName, R.layout.widget_daytoday)

        val dark = entry?.morning?.let { SkyMath.palette(it).isDark } == true
        val ink = if (dark) Color.WHITE else Color.rgb(31, 27, 22)
        views.setInt(R.id.widget_root, "setBackgroundResource", if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light)
        views.setTextViewText(R.id.widget_date, strings.dateLine(active))
        views.setTextColor(R.id.widget_date, (if (dark) 0xCCFFFFFF else 0xA81F1B16).toInt())
        views.setTextColor(R.id.widget_sentence, ink)
        views.setTextColor(R.id.widget_footer, (if (dark) 0xB3FFFFFF else 0x991F1B16).toInt())

        val sentence = if (entry == null) {
            strings.morningQuestion
        } else {
            plainSentence(entry, lang)
        }
        views.setTextViewText(R.id.widget_sentence, sentence.ifBlank { strings.morningQuestion })

        val items = entry?.items.orEmpty().take(4)
        views.removeAllViews(R.id.widget_items)
        if (items.isEmpty()) {
            views.setViewVisibility(R.id.widget_items, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_items, View.VISIBLE)
            for ((index, item) in items.withIndex()) {
                val row = RemoteViews(app.packageName, R.layout.widget_item)
                row.setTextViewText(R.id.widget_item_mark, if (item.done) "✓" else "○")
                row.setTextColor(R.id.widget_item_mark, if (item.done) Color.rgb(32, 120, 72) else ink)
                row.setTextViewText(R.id.widget_item_text, itemLine(item, lang))
                row.setTextColor(R.id.widget_item_text, if (item.done) (if (dark) 0x99FFFFFF else 0x7A1F1B16).toInt() else ink)
                val toggle = Intent(app, DayWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE
                    putExtra(EXTRA_DATE, activeIso)
                    putExtra(EXTRA_ITEM_ID, item.id)
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                val pending = PendingIntent.getBroadcast(app, 7100 + index * 31 + item.id.hashCode(), toggle, flags)
                row.setOnClickPendingIntent(R.id.widget_item_row, pending)
                views.addView(R.id.widget_items, row)
            }
        }

        val open = Intent(app, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(app, 7000, open, openFlags))
        // Opening the widget and then finishing an item also rewards a small
        // haptic through the launcher; nothing else is needed here.
        manager.updateAppWidget(widgetId, views)
    }

    private fun plainSentence(entry: DayEntry, lang: String): String {
        val model = SentenceBuilder.live(entry, lang, showEndingPrompt = false)
        val sb = StringBuilder()
        model.tokens.forEachIndexed { index, token ->
            sb.append(token.text).append(token.punct)
            if (model.spaced && index != model.tokens.lastIndex) sb.append(' ')
        }
        return sb.toString()
    }

    private fun itemLine(item: DayItem, lang: String): String {
        val t = DayLogic.displayTime(item.time, lang)
        if (t.isBlank()) return item.text
        return if (lang == "en") "${item.text} at $t" else "${item.text} $t"
    }

    companion object {
        const val ACTION_TOGGLE = "dev.daytoday.android.action.TOGGLE_WIDGET_ITEM"
        const val EXTRA_DATE = "date"
        const val EXTRA_ITEM_ID = "item_id"

        /** Called by the activity after local state changes so widgets stay in step. */
        fun updateAll(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(app, DayWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val provider = DayWidgetProvider()
            for (id in ids) provider.updateOne(app, manager, id)
        }
    }
}
