package dev.daytoday.android.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object DayConstants {
    const val ROLLOVER_HOUR = 4
    const val SCHEMA_VERSION = 1
    const val APP_NAME = "Day to Day Android"
    const val SOURCE_VERSION = "1.0.1"
}

/**
 * The seven weathers exposed by the iOS 1.0.1 interface. Serialized names match
 * the identifiers used by the public landing-page presentation layer.
 */
@Serializable
enum class Weather {
    @SerialName("sunny") SUNNY,
    @SerialName("clear") CLEAR,
    @SerialName("cloudy") CLOUDY,
    @SerialName("hazy") HAZY,
    @SerialName("snowy") SNOWY,
    @SerialName("rainy") RAINY,
    @SerialName("stormy") STORMY,
}

@Serializable
enum class ItemKind {
    @SerialName("intention") INTENTION,
    @SerialName("remember") REMEMBER,
    @SerialName("also") ALSO,
}

/** What happened to an item left open when its day settled. */
@Serializable
enum class Resolution {
    @SerialName("carried") CARRIED,
    @SerialName("let_go") LET_GO,
    @SerialName("ticked") TICKED,
}

@Serializable
data class DayItem(
    val id: String,
    val text: String,
    val glyph: String = "sparkle",
    val kind: ItemKind = ItemKind.INTENTION,
    /** Local 24-hour time in HH:mm, or null when the item has no time. */
    val time: String? = null,
    val done: Boolean = false,
    val resolution: Resolution? = null,
)

@Serializable
data class LookBack(
    val id: String,
    /** Calendar date on which the marginal note was written, ISO yyyy-MM-dd. */
    val date: String,
    val text: String,
)

@Serializable
data class DayEntry(
    /** ISO local calendar date, yyyy-MM-dd. */
    val date: String,
    val morning: Weather? = null,
    val ending: Weather? = null,
    val items: List<DayItem> = emptyList(),
    val reflection: String = "",
    /** First moment the day was written, HH:mm. */
    val writtenAt: String? = null,
    /** Rollover moment shown on a settled day, HH:mm. */
    val settledAt: String? = null,
    val lookBacks: List<LookBack> = emptyList(),
) {
    val intentions: List<DayItem> get() = items.filter { it.kind == ItemKind.INTENTION }
    val remembers: List<DayItem> get() = items.filter { it.kind == ItemKind.REMEMBER }
    val alsoItems: List<DayItem> get() = items.filter { it.kind == ItemKind.ALSO }

    val isWritten: Boolean
        get() = morning != null || items.isNotEmpty() || reflection.isNotBlank() || ending != null

    val hasVisibleText: Boolean
        get() = morning != null || items.isNotEmpty() || ending != null || reflection.isNotBlank()
}

@Serializable
enum class Appearance {
    @SerialName("auto") AUTO,
    @SerialName("light") LIGHT,
    @SerialName("dark") DARK,
}

@Serializable
data class AppSettings(
    val appearance: Appearance = Appearance.AUTO,
    val haptics: Boolean = true,
    val morningNudge: Boolean = false,
    /** HH:mm, 24-hour local time. */
    val morningTime: String = "08:00",
    val eveningNudge: Boolean = false,
    /** HH:mm, 24-hour local time. */
    val eveningTime: String = "20:30",
    /** Empty means use the localized default evening nudge. */
    val eveningMessage: String = "",
    /** "system", "en", "zh" or "ja". */
    val language: String = "system",
    /** HH:mm at which a new logical day starts. */
    val dayStartTime: String = "04:00",
    /** HH:mm from which the Today sentence offers its evening ending clause. */
    val eveningStartTime: String = "17:00",
    /** Auto appearance: when the light look begins. */
    val autoLightTime: String = "06:00",
    /** Auto appearance: when the ink-dark look begins. */
    val autoDarkTime: String = "19:00",
    /** Timed items remind this many minutes before their HH:mm. */
    val taskReminderMinutes: Int = 15,
    /** Require biometrics or the device lock screen when opening/returning. */
    val appLock: Boolean = false,
)

/**
 * The on-disk and export envelope. Keeping one envelope for preferences, local
 * backups, and exports makes the storage format easy to inspect and migrate.
 */
@Serializable
data class StoreEnvelope(
    val schema: Int = DayConstants.SCHEMA_VERSION,
    val app: String = DayConstants.APP_NAME,
    val upstreamVersion: String? = DayConstants.SOURCE_VERSION,
    val exportedAt: String? = null,
    val days: List<DayEntry> = emptyList(),
    val settings: AppSettings? = null,
) {
    fun daysByDate(): Map<String, DayEntry> = days.associateBy { it.date }
}

/** In-memory application state; persisted as a [StoreEnvelope]. */
data class DayState(
    val days: Map<String, DayEntry> = emptyMap(),
    val settings: AppSettings = AppSettings(),
) {
    fun entry(date: String): DayEntry? = days[date]
}
