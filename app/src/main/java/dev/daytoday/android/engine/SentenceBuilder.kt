package dev.daytoday.android.engine

import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.Weather

enum class TokenKind { LEAD, PLAIN, WEATHER, ITEM, ADD }

/**
 * One laid-out unit of the sentence. English emits word-sized tokens so the
 * calligraphy line can travel through an item word by word; Chinese and
 * Japanese emit phrase-sized tokens so they wrap naturally without spaces.
 */
data class SentenceToken(
    val key: String,
    val kind: TokenKind,
    val text: String,
    val punct: String = "",
    val iconGlyph: String? = null,
    val check: Boolean = false,
    val tilde: Boolean = false,
    val muted: Boolean = false,
    val strike: Boolean = false,
    val strikeDurationMs: Int = 0,
    val strikeDelayMs: Int = 0,
    val ownerId: String? = null,
    val canInteract: Boolean = false,
    val weather: Weather? = null,
    val weatherInteractive: Boolean = false,
    /** True when this weather token belongs to the "Ended" clause. */
    val weatherEnding: Boolean = false,
    /** True for the empty "how?" / "怎样？" prompt inside a weather pill. */
    val prompt: Boolean = false,
)

data class SentenceModel(
    val tokens: List<SentenceToken>,
    val spaced: Boolean,
    val language: String,
)

object WeatherWords {
    fun word(weather: Weather, language: String): String = when (language) {
        "zh" -> when (weather) {
            Weather.SUNNY -> "晴天"; Weather.CLEAR -> "晴好"; Weather.CLOUDY -> "多云"
            Weather.HAZY -> "雾天"; Weather.SNOWY -> "雪天"; Weather.RAINY -> "雨天"; Weather.STORMY -> "暴风雨"
        }
        "ja" -> when (weather) {
            Weather.SUNNY -> "晴れ"; Weather.CLEAR -> "快晴"; Weather.CLOUDY -> "くもり"
            Weather.HAZY -> "もや"; Weather.SNOWY -> "雪"; Weather.RAINY -> "雨"; Weather.STORMY -> "嵐"
        }
        else -> weather.name.lowercase()
    }

    fun meaning(weather: Weather, language: String): String = when (language) {
        "zh" -> when (weather) {
            Weather.SUNNY -> "明亮、有活力"; Weather.CLEAR -> "平稳、安定"; Weather.CLOUDY -> "平常、一般"
            Weather.HAZY -> "朦胧、疲惫"; Weather.SNOWY -> "缓慢、安静"; Weather.RAINY -> "低落、难过"; Weather.STORMY -> "难以招架"
        }
        "ja" -> when (weather) {
            Weather.SUNNY -> "明るく、元気"; Weather.CLEAR -> "落ち着いて、穏やか"; Weather.CLOUDY -> "ふつう、まあまあ"
            Weather.HAZY -> "ぼんやり、疲れた"; Weather.SNOWY -> "ゆっくり、静か"; Weather.RAINY -> "低め、悲しい"; Weather.STORMY -> "いっぱいいっぱい"
        }
        else -> when (weather) {
            Weather.SUNNY -> "bright, energised"; Weather.CLEAR -> "steady, settled"; Weather.CLOUDY -> "neutral, meh"
            Weather.HAZY -> "foggy, tired"; Weather.SNOWY -> "slow, still"; Weather.RAINY -> "low, sad"; Weather.STORMY -> "overwhelmed"
        }
    }

    fun prompt(language: String, ending: Boolean): String = when (language) {
        "zh" -> "什么天气？"
        "ja" -> if (ending) "どうだった？" else "どんな気分？"
        else -> "how?"
    }
}

/**
 * The sentence grammar. It mirrors the two tenses and the joins described on
 * the public product page: a morning weather, intentions, things not to forget,
 * and the evening weather. Past days use the settled tense and show unfinished
 * intentions with a gentle tilde instead of implying failure.
 */
object SentenceBuilder {
    fun normalizeLanguage(tag: String?): String = when {
        tag == null -> "en"
        tag.lowercase().startsWith("zh") -> "zh"
        tag.lowercase().startsWith("ja") -> "ja"
        else -> "en"
    }

    fun live(
        entry: DayEntry,
        language: String,
        showEndingPrompt: Boolean,
        inlineAddLabel: String? = null,
    ): SentenceModel {
        val lang = normalizeLanguage(language)
        return if (lang == "en") buildEn(entry, past = false, showEndingPrompt = showEndingPrompt, canInteract = true, lang = lang, inlineAddLabel = inlineAddLabel)
        else buildCjk(entry, past = false, showEndingPrompt = showEndingPrompt, canInteract = true, lang = lang, inlineAddLabel = inlineAddLabel)
    }

    fun past(
        entry: DayEntry,
        language: String,
        canInteract: Boolean,
    ): SentenceModel {
        val lang = normalizeLanguage(language)
        return if (lang == "en") buildEn(entry, past = true, showEndingPrompt = false, canInteract = canInteract, lang = lang, inlineAddLabel = null)
        else buildCjk(entry, past = true, showEndingPrompt = false, canInteract = canInteract, lang = lang, inlineAddLabel = null)
    }

    // --- English -----------------------------------------------------------

    private class EnOut {
        val tokens = mutableListOf<SentenceToken>()
        private var serial = 0

        private fun nextKey(prefix: String): String = "$prefix-${serial++}"

        fun lead(text: String) {
            for (word in text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }) {
                tokens += SentenceToken(nextKey("lead"), TokenKind.LEAD, word, muted = true)
            }
        }

        fun plain(text: String = "and") {
            tokens += SentenceToken(nextKey("plain"), TokenKind.PLAIN, text)
        }

        fun punct(p: String) {
            if (tokens.isEmpty()) return
            val last = tokens.last()
            tokens[tokens.lastIndex] = last.copy(punct = last.punct + p)
        }

        fun weather(weather: Weather?, interactive: Boolean, past: Boolean, placeholder: String, ending: Boolean = false) {
            val word = if (weather == null) placeholder else WeatherWords.word(weather, "en")
            tokens += SentenceToken(
                key = if (weather == null) nextKey("weather-prompt") else nextKey("weather-${weather.name.lowercase()}"),
                kind = TokenKind.WEATHER,
                text = word,
                iconGlyph = weather?.let { WeatherGlyph.of(it) },
                muted = weather == null,
                canInteract = interactive,
                weather = weather,
                weatherInteractive = interactive,
                weatherEnding = ending,
                prompt = weather == null,
            )
        }

        fun itemWords(item: DayItem, past: Boolean, canInteract: Boolean, joinedLast: Boolean) {
            val words = item.text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return
            val done = item.done
            val letGo = past && !done && item.kind == ItemKind.INTENTION
            val muted = done || letGo
            val totalDuration = 340 + item.text.length * 9
            val totalChars = item.text.length.coerceAtLeast(1)
            var charsBefore = 0
            words.forEachIndexed { i, word ->
                val isFirst = i == 0
                val isLast = i == words.lastIndex
                val startFraction = charsBefore / totalChars.toFloat()
                val lenFraction = word.length / totalChars.toFloat()
                val token = SentenceToken(
                    key = "${item.id}-w$i",
                    kind = TokenKind.ITEM,
                    text = word,
                    iconGlyph = if (isFirst && !done && !letGo) item.glyph else null,
                    check = isFirst && done,
                    tilde = isFirst && letGo,
                    muted = muted,
                    strike = done && !letGo,
                    strikeDurationMs = (totalDuration * lenFraction).toInt().coerceAtLeast(90),
                    strikeDelayMs = if (done) (totalDuration * startFraction).toInt() else 0,
                    ownerId = item.id,
                    canInteract = canInteract,
                )
                tokens += token
                charsBefore += word.length
            }
            // "at 3:00 PM": regular ink, attached to the item for tap/long-press.
            if (item.time != null) {
                val timeWords = listOf("at") + DayLogic.displayTime(item.time, "en").split(" ")
                timeWords.forEachIndexed { i, word ->
                    tokens += SentenceToken(
                        key = "${item.id}-time$i",
                        kind = TokenKind.PLAIN,
                        text = word,
                        ownerId = item.id,
                        canInteract = canInteract,
                    )
                }
            }
        }

        fun itemList(items: List<DayItem>, past: Boolean, canInteract: Boolean, withAnd: Boolean = true) {
            val n = items.size
            if (n == 0) return
            items.forEachIndexed { i, item ->
                if (withAnd && n >= 2 && i == n - 1) plain("and")
                itemWords(item, past, canInteract, joinedLast = i == n - 1)
                if (withAnd && n >= 3 && i <= n - 2) punct(",")
            }
            punct(".")
        }

        fun add(label: String) {
            tokens += SentenceToken(
                key = nextKey("inline-add"),
                kind = TokenKind.ADD,
                text = label,
                iconGlyph = "plus",
                canInteract = true,
            )
        }
    }

    private fun buildEn(
        entry: DayEntry,
        past: Boolean,
        showEndingPrompt: Boolean,
        canInteract: Boolean,
        lang: String,
        inlineAddLabel: String?,
    ): SentenceModel {
        val out = EnOut()
        val morning = entry.morning

        // Weather clause.
        if (!past && morning == null) {
            out.lead("Today feels")
            out.weather(null, interactive = canInteract, past = false, placeholder = WeatherWords.prompt("en", ending = false))
            out.punct(".")
        } else if (morning != null) {
            out.lead(if (past) "Woke up" else "Today feels")
            out.weather(morning, interactive = canInteract && !past, past = past, placeholder = WeatherWords.prompt("en", ending = false))
            out.punct(".")
        } else {
            // A past blank day has no weather sentence at all.
        }

        // Intentions.
        if (entry.intentions.isNotEmpty()) {
            out.lead(if (past) "Wanted to" else "Hoping to")
            out.itemList(entry.intentions, past, canInteract)
        }
        if (!past && inlineAddLabel != null) out.add(inlineAddLabel)

        // Things not to forget.
        if (entry.remembers.isNotEmpty()) {
            out.lead(if (past) "Remembered" else "Don’t forget")
            out.itemList(entry.remembers, past, canInteract)
        }

        if (entry.alsoItems.isNotEmpty()) {
            out.lead("Also,")
            out.itemList(entry.alsoItems, past, canInteract)
        }

        // Ending.
        if (entry.ending != null) {
            out.lead("Ended")
            out.weather(entry.ending, interactive = !past && canInteract, past = past, placeholder = WeatherWords.prompt("en", ending = true), ending = true)
            out.punct(".")
        } else if (!past && showEndingPrompt) {
            out.lead("Ended")
            out.weather(null, interactive = canInteract, past = false, placeholder = WeatherWords.prompt("en", ending = true), ending = true)
            out.punct(".")
        }

        return SentenceModel(out.tokens, spaced = true, language = lang)
    }

    // --- Chinese and Japanese ---------------------------------------------

    private class CjkOut(val lang: String) {
        val tokens = mutableListOf<SentenceToken>()
        private var serial = 0
        private val stop = if (lang == "zh") "。" else "。"
        private val comma = if (lang == "zh") "，" else "、"
        private val enumeration = if (lang == "zh") "、" else "、"
        private val andWord = if (lang == "zh") "还有" else "それから"

        private fun nextKey(prefix: String): String = "$prefix-${serial++}"

        fun lead(text: String) {
            tokens += SentenceToken(nextKey("lead"), TokenKind.LEAD, text, muted = true)
        }

        fun plain(text: String) {
            tokens += SentenceToken(nextKey("plain"), TokenKind.PLAIN, text)
        }

        fun punct(p: String) {
            if (tokens.isEmpty()) return
            val last = tokens.last()
            tokens[tokens.lastIndex] = last.copy(punct = last.punct + p)
        }

        fun weather(weather: Weather?, interactive: Boolean, past: Boolean, endingPrompt: Boolean = false, ending: Boolean = endingPrompt) {
            val placeholder = WeatherWords.prompt(lang, ending = endingPrompt)
            val word = if (weather == null) placeholder else WeatherWords.word(weather, lang)
            tokens += SentenceToken(
                key = if (weather == null) nextKey("weather-prompt") else nextKey("weather-${weather.name.lowercase()}"),
                kind = TokenKind.WEATHER,
                text = word,
                iconGlyph = weather?.let { WeatherGlyph.of(it) },
                muted = weather == null,
                canInteract = interactive,
                weather = weather,
                weatherInteractive = interactive,
                weatherEnding = ending,
                prompt = weather == null,
            )
        }

        fun itemPhrase(item: DayItem, past: Boolean, canInteract: Boolean) {
            val done = item.done
            val letGo = past && !done && item.kind == ItemKind.INTENTION
            val timePart = item.time?.let { " " + DayLogic.displayTime(it, lang) } ?: ""
            tokens += SentenceToken(
                key = item.id,
                kind = TokenKind.ITEM,
                text = item.text.trim() + timePart,
                iconGlyph = if (!done && !letGo) item.glyph else null,
                check = done,
                tilde = letGo,
                muted = done || letGo,
                strike = done && !letGo,
                strikeDurationMs = 340 + item.text.length * 9,
                strikeDelayMs = 0,
                ownerId = item.id,
                canInteract = canInteract,
            )
        }

        fun itemList(items: List<DayItem>, past: Boolean, canInteract: Boolean) {
            val n = items.size
            if (n == 0) return
            items.forEachIndexed { i, item ->
                if (n >= 2 && i == n - 1) {
                    // "A、B，还有 C。" / "A、B、それから C。"
                    if (tokens.isNotEmpty()) {
                        val last = tokens.last()
                        tokens[tokens.lastIndex] = last.copy(punct = last.punct + comma)
                    }
                    plain(andWord)
                }
                itemPhrase(item, past, canInteract)
                if (i < n - 1 && i != n - 2) punct(enumeration)
            }
            punct(stop)
        }

        fun add(label: String) {
            tokens += SentenceToken(
                key = nextKey("inline-add"),
                kind = TokenKind.ADD,
                text = label,
                iconGlyph = "plus",
                canInteract = true,
            )
        }
    }

    private fun buildCjk(
        entry: DayEntry,
        past: Boolean,
        showEndingPrompt: Boolean,
        canInteract: Boolean,
        lang: String,
        inlineAddLabel: String?,
    ): SentenceModel {
        val out = CjkOut(lang)
        val morning = entry.morning

        if (!past && morning == null) {
            out.lead(if (lang == "zh") "今天是" else "今朝は")
            out.weather(null, interactive = canInteract, past = false)
        } else if (morning != null) {
            if (lang == "zh") {
                out.lead(if (past) "那天是" else "今天是")
                out.weather(morning, interactive = canInteract && !past, past = past)
                out.punct("。")
            } else {
                out.lead(if (past) "あの日の朝は" else "今朝は")
                out.weather(morning, interactive = canInteract && !past, past = past)
                out.punct("。")
            }
        }

        if (entry.intentions.isNotEmpty()) {
            out.lead(
                when (lang) {
                    "zh" -> if (past) "当时想做" else "还来得及"
                    else -> if (past) "したかったこと：" else "今日したいこと："
                },
            )
            out.itemList(entry.intentions, past, canInteract)
        }
        if (!past && inlineAddLabel != null) out.add(inlineAddLabel)

        if (entry.remembers.isNotEmpty()) {
            out.lead(
                when (lang) {
                    "zh" -> if (past) "当时记得" else "别忘了"
                    else -> if (past) "覚えていたこと：" else "忘れないこと："
                },
            )
            out.itemList(entry.remembers, past, canInteract)
        }

        if (entry.alsoItems.isNotEmpty()) {
            out.lead(if (lang == "zh") "另外，" else "なお、")
            out.itemList(entry.alsoItems, past, canInteract)
        }

        if (entry.ending != null) {
            out.lead(
                when (lang) {
                    "zh" -> if (past) "最后是" else "最后是"
                    else -> if (past) "終わりは" else "今日の終わりは"
                },
            )
            out.weather(entry.ending, interactive = !past && canInteract, past = past, endingPrompt = true)
            out.punct("。")
        } else if (!past && showEndingPrompt) {
            out.lead(if (lang == "zh") "最后是" else "今日の終わりは")
            out.weather(null, interactive = canInteract, past = false, endingPrompt = true)
        }

        return SentenceModel(out.tokens, spaced = false, language = lang)
    }
}

/** Maps the seven weathers to their line glyph names (Reicon). */
object WeatherGlyph {
    fun of(weather: Weather): String = when (weather) {
        Weather.SUNNY -> "sun"
        Weather.CLEAR -> "clear"
        Weather.CLOUDY -> "cloud"
        Weather.HAZY -> "haze"
        Weather.SNOWY -> "snowflake"
        Weather.RAINY -> "umbrella"
        Weather.STORMY -> "bolt"
    }
}
