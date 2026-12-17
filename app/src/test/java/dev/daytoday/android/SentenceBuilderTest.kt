package dev.daytoday.android

import dev.daytoday.android.engine.SentenceBuilder
import dev.daytoday.android.engine.SentenceModel
import dev.daytoday.android.engine.SentenceToken
import dev.daytoday.android.engine.TokenKind
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SentenceBuilderTest {
    private val entry = DayEntry(
        date = "2026-12-06",
        morning = Weather.SUNNY,
        items = listOf(
            DayItem("mom", "call Mom", "phone", ItemKind.INTENTION, done = true),
            DayItem("run", "go for a run", "shoe", ItemKind.INTENTION, done = true),
            DayItem("deck", "finish the deck", "document", ItemKind.INTENTION, done = false),
            DayItem("dentist", "the dentist", "tooth", ItemKind.REMEMBER, time = "15:00"),
        ),
        reflection = "Slow afternoon, good dinner.",
        writtenAt = "08:30",
    )

    private fun text(model: SentenceModel): String {
        val sb = StringBuilder()
        model.tokens.forEachIndexed { index, token ->
            sb.append(token.text).append(token.punct)
            if (model.spaced && index != model.tokens.lastIndex) sb.append(' ')
        }
        return sb.toString()
    }

    @Test fun englishLiveSentenceReadsExactly() {
        val model = SentenceBuilder.live(entry, "en", showEndingPrompt = true)
        assertEquals(
            "Today feels sunny. Hoping to call Mom, go for a run, and finish the deck. Don’t forget the dentist at 3:00 PM. Ended how?.",
            text(model),
        )
        assertTrue(model.spaced)
        val weather = model.tokens.first { it.kind == TokenKind.WEATHER }
        assertEquals(Weather.SUNNY, weather.weather)
        assertEquals("sun", weather.iconGlyph)
        assertFalse(weather.weatherEnding)
        val prompt = model.tokens.last { it.weatherEnding }
        assertTrue(prompt.prompt)
        assertTrue(prompt.weatherInteractive)
    }

    @Test fun doneItemsCarryCheckAndStrikeFields() {
        val model = SentenceBuilder.live(entry, "en", showEndingPrompt = false)
        val mom = model.tokens.filter { it.ownerId == "mom" }
        assertEquals(listOf("call", "Mom"), mom.map { it.text })
        assertTrue(mom.first().check)
        assertTrue(mom.first().strike)
        assertTrue(mom.all { it.muted && it.strike })
        assertEquals(2, mom.count { it.strikeDelayMs >= 0 })
        val run = model.tokens.filter { it.ownerId == "run" }
        assertTrue(run.first().check)
        assertTrue(run.first().strike)
        val deck = model.tokens.filter { it.ownerId == "deck" }
        assertFalse(deck.first().check)
        assertFalse(deck.first().strike)
        assertEquals("document", deck.first().iconGlyph)
        // The time is ordinary ink and the trailing period attaches to PM.
        val pm = model.tokens.first { it.text == "PM" }
        assertEquals(".", pm.punct)
        assertNull(pm.iconGlyph)
    }

    @Test fun pastTenseUsesGentleTildeForUnfinishedIntentions() {
        val past = entry.copy(items = entry.items.map { if (it.id == "mom" || it.id == "run") it.copy(done = false) else it })
        val model = SentenceBuilder.past(past, "en", canInteract = true)
        assertTrue(text(model).startsWith("Woke up sunny. Wanted to call Mom, go for a run, and finish the deck."))
        val mom = model.tokens.first { it.text == "call" }
        assertTrue(mom.tilde)
        assertFalse(mom.check)
        assertFalse(mom.strike)
        assertTrue(mom.muted)
        assertTrue(mom.canInteract)
        val runFirst = model.tokens.first { it.ownerId == "run" }
        assertNull(runFirst.iconGlyph) // run is also unfinished
        assertTrue(runFirst.tilde)
        // A remembered thing left unticked stays ordinary ink, not a failure mark.
        val dentist = model.tokens.first { it.ownerId == "dentist" && it.iconGlyph != null }
        assertEquals("tooth", dentist.iconGlyph)
        assertFalse(dentist.tilde)
        assertFalse(dentist.muted)
        assertTrue(text(model).contains("Remembered the dentist at 3:00 PM."))
    }

    @Test fun chineseUsesPhraseTokensAndFullWidthStops() {
        val model = SentenceBuilder.live(entry, "zh", showEndingPrompt = false)
        assertFalse(model.spaced)
        assertTrue(text(model).startsWith("今天是晴天。还来得及"))
        assertEquals("。", model.tokens.last().punct)
        val sunny = model.tokens.first { it.kind == TokenKind.WEATHER }
        assertEquals("晴天", sunny.text)
        assertTrue(text(model).contains("别忘了"))
    }

    @Test fun japaneseEndingPromptIsNotTheMorningPrompt() {
        val morningOnly = entry.copy(ending = null)
        val model = SentenceBuilder.live(morningOnly, "ja", showEndingPrompt = true)
        val prompt = model.tokens.first { it.kind == TokenKind.WEATHER && it.prompt && it.weatherEnding }
        assertEquals("どうだった？", prompt.text)
        val morning = model.tokens.first { it.kind == TokenKind.WEATHER && !it.weatherEnding }
        assertEquals("晴れ", morning.text)
    }

    @Test fun inlineAddTokenIsPlacedAfterIntentionsOnlyOnTheLivePage() {
        val live = SentenceBuilder.live(entry, "zh", showEndingPrompt = false, inlineAddLabel = "再加一件")
        val add = live.tokens.first { it.kind == TokenKind.ADD }
        assertEquals("再加一件", add.text)
        assertTrue(add.canInteract)
        assertTrue(live.tokens.indexOf(add) > live.tokens.indexOfFirst { it.kind == TokenKind.ITEM })
        assertTrue(SentenceBuilder.past(entry, "zh", false).tokens.none { it.kind == TokenKind.ADD })

        val blank = SentenceBuilder.live(DayEntry(date = "2026-12-18"), "zh", false, inlineAddLabel = "一件事")
        assertEquals("一件事", blank.tokens.first { it.kind == TokenKind.ADD }.text)
        // A prompt already ends with a question mark; do not stack a full stop after it.
        assertFalse(text(blank).contains("？。"))
    }

    @Test fun alsoItemsFormTheThirdClauseInBothLanguages() {
        val withAlso = entry.copy(
            items = entry.items + DayItem("also", "drink water", "cup", ItemKind.ALSO),
        )
        val en = SentenceBuilder.live(withAlso, "en", showEndingPrompt = false)
        assertTrue(text(en).contains("Also, drink water."))
        val zh = SentenceBuilder.live(withAlso, "zh", showEndingPrompt = false)
        assertTrue(text(zh).contains("另外，drink water。"))
    }

    @Test fun emptyLivePageAsksHowYouWokeUp() {
        val blank = DayEntry(date = "2026-12-06")
        val model = SentenceBuilder.live(blank, "en", showEndingPrompt = false)
        assertEquals("Today feels how?.", text(model))
        val token: SentenceToken = model.tokens.first { it.kind == TokenKind.WEATHER }
        assertTrue(token.prompt)
        assertTrue(token.weatherInteractive)
        assertNull(token.weather)
    }
}
