package dev.daytoday.android

import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.model.ItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DayLogicTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): ZonedDateTime =
        ZonedDateTime.of(LocalDate.of(year, month, day), LocalTime.of(hour, minute), zone)

    @Test fun fourAmIsTheRollover() {
        assertEquals("2026-12-17", DayLogic.iso(DayLogic.activeDate(at(2026, 12, 18, 1, 30))))
        assertEquals("2026-12-17", DayLogic.iso(DayLogic.activeDate(at(2026, 12, 18, 3, 59))))
        assertEquals("2026-12-18", DayLogic.iso(DayLogic.activeDate(at(2026, 12, 18, 4, 0))))
        assertEquals("2026-12-18", DayLogic.iso(DayLogic.activeDate(at(2026, 12, 18, 23, 59))))
    }

    @Test fun timeParsingAndDisplay() {
        assertEquals(LocalTime.of(15, 5), DayLogic.parseHhmm("15:05"))
        assertNull(DayLogic.parseHhmm("not-a-time"))
        assertEquals("3:00 PM", DayLogic.displayTime("15:00", "en"))
        assertEquals("15:00", DayLogic.displayTime("15:00", "zh"))
        assertEquals("08:05", DayLogic.hhmm(at(2026, 12, 18, 8, 5)))
    }

    @Test fun dentistIsSplitIntoTextTimeAndGlyph() {
        val parsed = DayLogic.parseItem("dentist at 3:00 PM")
        assertEquals("dentist", parsed.text)
        assertEquals("15:00", parsed.time)
        assertEquals("tooth", parsed.glyph)
        assertEquals(ItemKind.INTENTION, parsed.kind)
    }

    @Test fun rememberedLeadInIsStrippedAndGuessed() {
        val parsed = DayLogic.parseItem("don't forget Rina's gift")
        assertEquals("Rina's gift", parsed.text)
        assertEquals("gift", parsed.glyph)
        assertEquals(ItemKind.REMEMBER, parsed.kind)
        assertNull(parsed.time)
    }

    @Test fun chineseAndJapaneseTimesAndRememberedItems() {
        val zh = DayLogic.parseItem("别忘了 下午3点 看牙医")
        assertEquals(ItemKind.REMEMBER, zh.kind)
        assertEquals("15:00", zh.time)
        assertEquals("看牙医", zh.text)

        val ja = DayLogic.parseItem("歯医者 15時")
        assertEquals("15:00", ja.time)
        assertEquals("歯医者", ja.text)
        assertEquals("tooth", ja.glyph)
    }

    @Test fun spokenListsBecomeSeparateThings() {
        val en = DayLogic.parseSpoken("call Mom, go for a run and finish the deck", "en")
        assertEquals(listOf("call Mom", "go for a run", "finish the deck"), en.map { it.text })
        assertEquals(listOf("phone", "shoe", "document"), en.map { it.glyph })

        val zh = DayLogic.splitItems("给妈妈打电话和去跑步，然后买菜", "zh")
        assertEquals(listOf("给妈妈打电话", "去跑步", "买菜"), zh)

        val ja = DayLogic.splitItems("ママに電話、走る、そして本を読む", "ja")
        assertEquals(3, ja.size)
    }

    @Test fun glyphsCoverEverydayKinds() {
        assertEquals("phone", DayLogic.guessGlyph("call Mom"))
        assertEquals("shoe", DayLogic.guessGlyph("go for a run"))
        assertEquals("document", DayLogic.guessGlyph("finish the pitch deck"))
        assertEquals("tooth", DayLogic.guessGlyph("dentist at 3:00 PM"))
        assertEquals("sparkle", DayLogic.guessGlyph("something quiet"))
    }

    @Test fun delayUntilNextIsAlwaysInTheFuture() {
        val now = at(2026, 12, 18, 8, 0)
        assertEquals(30L, DayLogic.delayUntilNext("08:30", now).toMinutes())
        assertEquals(12L * 60L, DayLogic.delayUntilNext("20:00", now).toMinutes())
        val justPast = DayLogic.delayUntilNext("07:59", now)
        assertTrue(justPast.toMinutes() > 23 * 60)
    }
}
