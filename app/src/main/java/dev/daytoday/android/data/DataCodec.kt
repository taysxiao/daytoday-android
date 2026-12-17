package dev.daytoday.android.data

import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.engine.SentenceBuilder
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayState
import dev.daytoday.android.model.DayConstants
import dev.daytoday.android.model.StoreEnvelope
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * JSON persistence, versioned import/export, and the human-readable Markdown
 * export. It deliberately uses no Android classes so it can be checked by JVM
 * unit tests and by anyone inspecting an export.
 */
object DataCodec {
    private val compactJson = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }
    private val prettyJson = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun encodeStore(state: DayState): String = compactJson.encodeToString(
        StoreEnvelope(
            days = state.days.values.sortedBy { it.date },
            settings = state.settings,
        ),
    )

    fun decodeStore(raw: String): DayState {
        val envelope = decodeEnvelope(raw)
        return DayState(
            days = envelope.days.associateBy { it.date },
            settings = envelope.settings ?: dev.daytoday.android.model.AppSettings(),
        )
    }

    fun exportJson(state: DayState, now: Instant = Instant.now()): String = prettyJson.encodeToString(
        StoreEnvelope(
            schema = DayConstants.SCHEMA_VERSION,
            app = DayConstants.APP_NAME,
            upstreamVersion = DayConstants.SOURCE_VERSION,
            exportedAt = now.toString(),
            days = state.days.values.sortedBy { it.date },
            settings = state.settings,
        ),
    )

    fun decodeEnvelope(raw: String): StoreEnvelope {
        val envelope = compactJson.decodeFromString(StoreEnvelope.serializer(), raw)
        require(envelope.schema in 1..DayConstants.SCHEMA_VERSION) {
            "Unsupported backup schema ${envelope.schema}"
        }
        validate(envelope.days)
        return envelope
    }

    fun parseImport(raw: String): StoreEnvelope = decodeEnvelope(raw)

    private fun validate(days: List<DayEntry>) {
        val ids = HashSet<String>()
        for (entry in days) {
            // Throws DateTimeParseException for an invalid date; caught by UI.
            DayLogic.parseDate(entry.date)
            require(ids.add(entry.date)) { "Duplicate day ${entry.date}" }
            require(entry.reflection.length <= 8_000) { "Reflection too long" }
            require(entry.items.size <= 200) { "Too many items on ${entry.date}" }
            for (item in entry.items) {
                require(item.id.isNotBlank() && item.text.isNotBlank()) { "Invalid item on ${entry.date}" }
                require(item.text.length <= 2_000) { "Item text too long" }
                if (item.time != null) require(DayLogic.parseHhmm(item.time) != null) { "Invalid time ${item.time}" }
            }
            require(entry.lookBacks.size <= 200) { "Too many look-backs on ${entry.date}" }
            for (note in entry.lookBacks) {
                DayLogic.parseDate(note.date)
                require(note.text.isNotBlank() && note.text.length <= 4_000) { "Invalid look-back" }
            }
        }
    }

    // --- Markdown ----------------------------------------------------------

    private val mdDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
    private val mdShort = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    fun exportMarkdown(state: DayState, zone: ZoneId = ZoneId.systemDefault()): String {
        val sb = StringBuilder()
        sb.append("# Day to Day\n\n")
        sb.append("_Exported from Day to Day for Android (unofficial port of iOS ${DayConstants.SOURCE_VERSION})._\n\n")
        val written = state.days.values.filter { it.isWritten }.sortedBy { it.date }
        if (written.isEmpty()) {
            sb.append("_No days written yet._\n")
            return sb.toString()
        }
        for (entry in written) {
            val date = DayLogic.parseDate(entry.date)
            sb.append("## ").append(date.format(mdDate)).append("\n\n")
            val sentence = sentenceAsPlainText(entry)
            if (sentence.isNotBlank()) sb.append(sentence).append("\n\n")
            val meta = buildList {
                entry.writtenAt?.let { add("Written ${DayLogic.displayTime(it, "en")}") }
                entry.settledAt?.let { add("settled at ${DayLogic.displayTime(it, "en")}") }
            }
            if (meta.isNotEmpty()) sb.append("_").append(meta.joinToString(" · ")).append("_\n\n")
            if (entry.reflection.isNotBlank()) sb.append("> ").append(entry.reflection.replace("\n", "\n> ")).append("\n\n")
            for (note in entry.lookBacks.sortedBy { it.date }) {
                val noteDate = runCatching { DayLogic.parseDate(note.date).format(mdShort) }.getOrDefault(note.date)
                sb.append("**Look-back · ").append(noteDate).append(":** ").append(note.text).append("\n\n")
            }
            sb.append("---\n\n")
        }
        return sb.toString().trimEnd() + "\n"
    }

    private fun sentenceAsPlainText(entry: DayEntry): String {
        val model = SentenceBuilder.past(entry, language = "en", canInteract = false)
        val sb = StringBuilder()
        model.tokens.forEachIndexed { index, token ->
            sb.append(token.text).append(token.punct)
            if (model.spaced && index != model.tokens.lastIndex) sb.append(' ')
        }
        return sb.toString()
    }

    /** A sample ISO timestamp helper for filename generation. */
    fun filenameStamp(zone: ZoneId = ZoneId.systemDefault()): String =
        LocalDate.now(zone).format(DateTimeFormatter.BASIC_ISO_DATE)
}
