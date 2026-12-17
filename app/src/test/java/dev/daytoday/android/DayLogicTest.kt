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
        assertEquals("下午 3:00", DayLogic.displayTime("15:00", "zh"))
        assertEquals("凌晨 1:04", DayLogic.displayTime("01:04", "zh"))
        assertEquals("上午 8:30", DayLogic.displayTime("08:30", "zh"))
        assertEquals("午後3:00", DayLogic.displayTime("15:00", "ja"))
        assertEquals("08:05", DayLogic.hhmm(at(2026, 12, 18, 8, 5)))
    }

    @Test fun dentistIsSplitIntoTextTimeAndGlyph() {
        val parsed = DayLogic.parseItem("dentist at 3:00 PM")
        assertEquals("dentist", parsed.text)
        assertEquals("15:00", parsed.time)
        assertEquals("tooth", parsed.glyph)
        assertEquals(ItemKind.INTENTION, parsed.kind)
    }

    @Test fun chineseItemWithTrailingClockTimeWorksLikeTheWalkthrough() {
        val parsed = DayLogic.parseItem("早饭 13:40")
        assertEquals("早饭", parsed.text)
        assertEquals("13:40", parsed.time)
        val en = DayLogic.parseItem("breakfast 13:40")
        assertEquals("breakfast", en.text)
        assertEquals("13:40", en.time)
    }

    @Test fun alsoNotesAreTheThirdSentenceCategory() {
        val zh = DayLogic.parseItem("另外，喝多了，血压也高")
        assertEquals(ItemKind.ALSO, zh.kind)
        assertEquals("喝多了，血压也高", zh.text)
        val en = DayLogic.parseItem("also, call the plumber")
        assertEquals(ItemKind.ALSO, en.kind)
        assertEquals("call the plumber", en.text)
    }

    @Test fun customDayStartChangesWhenTodayRollsOver() {
        val now = at(2026, 12, 18, 5, 30)
        assertEquals("2026-12-17", DayLogic.iso(DayLogic.activeDate(now, "06:00")))
        assertEquals("2026-12-18", DayLogic.iso(DayLogic.activeDate(now, "04:00")))
        assertEquals("2026-12-18", DayLogic.iso(DayLogic.activeDate(at(2026, 12, 18, 6, 0), "06:00")))
    }

    @Test fun eveningBoundaryAndAutoLightWindowAreConfigurable() {
        assertTrue(DayLogic.isEvening(at(2026, 12, 18, 19, 0), "19:00"))
        assertTrue(!DayLogic.isEvening(at(2026, 12, 18, 18, 59), "19:00"))
        val settings = dev.daytoday.android.model.AppSettings(
            appearance = dev.daytoday.android.model.Appearance.AUTO,
            autoLightTime = "06:00",
            autoDarkTime = "19:00",
        )
        assertTrue(DayLogic.isDarkByClock(settings.autoLightTime, settings.autoDarkTime, LocalTime.of(5, 59)))
        assertTrue(!DayLogic.isDarkByClock(settings.autoLightTime, settings.autoDarkTime, LocalTime.of(6, 0)))
        assertTrue(!DayLogic.isDarkByClock(settings.autoLightTime, settings.autoDarkTime, LocalTime.of(18, 59)))
        assertTrue(DayLogic.isDarkByClock(settings.autoLightTime, settings.autoDarkTime, LocalTime.of(19, 0)))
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
