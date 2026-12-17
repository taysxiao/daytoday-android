package dev.daytoday.android.data

import android.content.Context
import dev.daytoday.android.model.DayState

/**
 * Thin SharedPreferences envelope. All real encoding lives in [DataCodec].
 * A single small JSON document is enough for one sentence a day and makes
 * backup/restore easy to audit.
 */
class DayStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): DayState {
        val raw = prefs.getString(KEY_STATE, null) ?: return DayState()
        return runCatching { DataCodec.decodeStore(raw) }.getOrElse {
            // Preserve a corrupt document for diagnostics instead of silently
            // destroying it; the app starts from an empty state for this launch.
            prefs.edit().putString(KEY_CORRUPT_BACKUP, raw).apply()
            DayState()
        }
    }

    fun save(state: DayState) {
        prefs.edit().putString(KEY_STATE, DataCodec.encodeStore(state)).apply()
    }

    private companion object {
        const val PREFS_NAME = "daytoday_store_v1"
        const val KEY_STATE = "state_json"
        const val KEY_CORRUPT_BACKUP = "last_corrupt_state_json"
    }
}
