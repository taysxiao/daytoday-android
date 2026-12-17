package dev.daytoday.android

import dev.daytoday.android.data.DataCodec
import dev.daytoday.android.data.DemoData
import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.engine.DayStateRules
import dev.daytoday.android.model.AppSettings
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.DayState
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.Resolution
import dev.daytoday.android.model.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DataAndRulesTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = ZonedDateTime.of(LocalDate.of(2026, 12, 18), LocalTime.of(9, 0), zone)

    private val sample = DayState(
        days = mapOf(
            "2026-12-16" to DayEntry(
                date = "2026-12-16",
                morning = Weather.RAINY,
                ending = Weather.CLOUDY,
                items = listOf(
                    DayItem("a", "call Mom", "phone", ItemKind.INTENTION, done = false),
                    DayItem("b", "dentist", "tooth", ItemKind.REMEMBER, time = "15:00", done = true),
                ),
                reflection = "Rainy start, quiet end.",
                writtenAt = "07:42",
                settledAt = "04:00",
            ),
            "2026-12-17" to DayEntry(
                date = "2026-12-17",
                morning = Weather.CLEAR,
                items = listOf(
                    DayItem("c", "go for a run", "shoe", ItemKind.INTENTION, done = false),
                    DayItem("d", "done thing", "book", ItemKind.INTENTION, done = true),
                ),
                writtenAt = "08:10",
                settledAt = "04:00",
            ),
            "2026-12-18" to DayEntry(
                date = "2026-12-18",
                morning = Weather.SUNNY,
                items = listOf(DayItem("e", "finish the deck", "document", ItemKind.INTENTION)),
                writtenAt = "09:00",
            ),
        ),
        settings = AppSettings(
            language = "zh",
            haptics = false,
            morningNudge = true,
            dayStartTime = "06:00",
            eveningStartTime = "19:00",
            autoLightTime = "06:00",
            autoDarkTime = "21:00",
            taskReminderMinutes = 30,
            appLock = true,
        ),
    )

    @Test fun storeRoundTripKeepsEveryField() {
        val raw = DataCodec.encodeStore(sample)
        val decoded = DataCodec.decodeStore(raw)
        assertEquals(sample.days, decoded.days)
        assertEquals(sample.settings, decoded.settings)
        assertEquals("15:00", decoded.days.getValue("2026-12-16").items[1].time)
        assertEquals(Weather.CLOUDY, decoded.days.getValue("2026-12-16").ending)
    }

    @Test fun jsonExportCarriesSchemaAndUpstreamVersion() {
        val exported = DataCodec.exportJson(sample)
        assertTrue(exported.contains("\"schema\": 1"))
        assertTrue(exported.contains("\"upstreamVersion\": \"1.0.1\""))
        assertTrue(exported.contains("\"reflection\": \"Rainy start, quiet end.\""))
        val parsed = DataCodec.decodeEnvelope(exported)
        assertEquals(3, parsed.days.size)
        assertEquals(sample.settings, parsed.settings)
    }

    @Test fun markdownExportIsReadableAndSettled() {
        val md = DataCodec.exportMarkdown(sample)
        assertTrue(md.startsWith("# Day to Day"))
        assertTrue(md.contains("## Wednesday, 16 December 2026"))
        assertTrue(md.contains("Woke up rainy."))
        assertTrue(md.contains("Wanted to call Mom."))
        assertTrue(md.contains("Remembered dentist at 3:00 PM."))
        assertTrue(md.contains("Ended cloudy."))
        assertTrue(md.contains("> Rainy start, quiet end."))
        assertTrue(md.contains("_Written 7:42 AM · settled at 4:00 AM_"))
    }

    @Test fun badBackupsAreRejected() {
        val badSchema = """{"schema":99,"days":[]}"""
        assertTrue(runCatching { DataCodec.decodeEnvelope(badSchema) }.isFailure)
        val badDate = """{"schema":1,"days":[{"date":"not-a-date"}]}"""
        assertTrue(runCatching { DataCodec.decodeEnvelope(badDate) }.isFailure)
        val duplicate = """{"schema":1,"days":[{"date":"2026-12-18"},{"date":"2026-12-18"}]}"""
        assertTrue(runCatching { DataCodec.decodeEnvelope(duplicate) }.isFailure)
        val badTime = """{"schema":1,"days":[{"date":"2026-12-18","items":[{"id":"x","text":"thing","time":"99:99"}]}]}"""
        assertTrue(runCatching { DataCodec.decodeEnvelope(badTime) }.isFailure)
    }

    @Test fun yesterdayOpenItemsWaitForAResolution() {
        val normalized = DayStateRules.normalize(sample, now)
        val pending = DayStateRules.pendingFromYesterday(normalized, now)
        assertNotNull(pending)
        assertEquals("2026-12-17", pending!!.date)
        assertEquals(listOf("go for a run"), pending.items.map { it.text })
        val yesterday = normalized.days.getValue("2026-12-17")
        assertEquals("04:00", yesterday.settledAt)
        assertNull(yesterday.items.first().resolution)
        // The day before yesterday quietly lets go of its leftover.
        val older = normalized.days.getValue("2026-12-16").items.first()
        assertEquals(Resolution.LET_GO, older.resolution)
        assertFalse(older.done)
    }

    @Test fun activeDateClosesTheYesterdayWindowAtFourAm() {
        assertTrue(DayStateRules.canEditAsYesterday("2026-12-17", now))
        assertFalse(DayStateRules.canEditAsYesterday("2026-12-16", now))
        assertFalse(DayStateRules.canEditAsYesterday("2026-12-18", now))
        val beforeFour = ZonedDateTime.of(LocalDate.of(2026, 12, 18), LocalTime.of(3, 30), zone)
        // At 03:30 the active day is still the 17th, so the 17th is today, not yesterday.
        assertFalse(DayStateRules.canEditAsYesterday("2026-12-17", beforeFour))
        assertTrue(DayStateRules.canEditAsYesterday("2026-12-16", beforeFour))
    }

    @Test fun demoDataIsWellFormedAndTodayMatchesTheStory() {
        val today = LocalDate.of(2026, 12, 18)
        val days = DemoData.days(today)
        assertTrue(days.size > 25)
        for (entry in days) {
            assertEquals(entry.items.distinctBy { it.id }.size, entry.items.size)
            assertTrue(entry.items.all { it.text.isNotBlank() && it.glyph.isNotBlank() })
            assertTrue(DayLogic.parseDate(entry.date) <= today)
        }
        val me = days.first { it.date == DayLogic.iso(today) }
        assertEquals(Weather.SUNNY, me.morning)
        assertEquals(3, me.intentions.size)
        assertEquals(1, me.intentions.count { it.done })
        assertEquals(2, me.remembers.size)
        assertEquals("15:00", me.remembers.first { it.text == "the dentist" }.time)
        val normalized = DayStateRules.normalize(DayState(days = days.associateBy { it.date }), now)
        assertNull("sample should not trigger the carry-over prompt", DayStateRules.pendingFromYesterday(normalized, now))
    }
}
