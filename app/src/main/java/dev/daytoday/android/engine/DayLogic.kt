package dev.daytoday.android.engine

import dev.daytoday.android.model.DayConstants
import dev.daytoday.android.model.ItemKind
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class ParsedItem(
    val text: String,
    val glyph: String,
    val kind: ItemKind,
    val time: String?,
)

/**
 * Pure rules that describe the day: the 4 AM rollover, gentle text parsing,
 * speech-to-items splitting, glyph guessing, and time handling.
 */
object DayLogic {
    private val isoDate: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun newId(): String = UUID.randomUUID().toString()

    fun iso(date: LocalDate): String = date.format(isoDate)

    fun parseDate(value: String): LocalDate = LocalDate.parse(value, isoDate)

    /**
     * A logical day starts at [dayStart] (the original default is 04:00, and
     * the user can move it to e.g. 06:00). Before that boundary the calendar
     * date still belongs to yesterday's sentence.
     */
    fun activeDate(
        now: ZonedDateTime,
        dayStart: LocalTime = LocalTime.of(DayConstants.ROLLOVER_HOUR, 0),
    ): LocalDate {
        val calendar = now.toLocalDate()
        val boundary = calendar.atTime(dayStart).atZone(now.zone)
        return if (now.isBefore(boundary)) calendar.minusDays(1) else calendar
    }

    fun activeDate(now: ZonedDateTime, dayStartTime: String): LocalDate =
        activeDate(now, parseHhmm(dayStartTime) ?: LocalTime.of(DayConstants.ROLLOVER_HOUR, 0))

    /** True once the configured evening boundary has been reached for the active day. */
    fun isEvening(now: ZonedDateTime, eveningStartTime: String): Boolean {
        val start = parseHhmm(eveningStartTime) ?: LocalTime.of(17, 0)
        return !now.toLocalTime().isBefore(start)
    }

    /** Auto appearance: light from [lightTime], ink-dark from [darkTime]. */
    fun isDarkByClock(lightTime: String, darkTime: String, now: LocalTime): Boolean {
        val lightAt = parseHhmm(lightTime) ?: LocalTime.of(6, 0)
        val darkAt = parseHhmm(darkTime) ?: LocalTime.of(19, 0)
        return if (lightAt.isBefore(darkAt)) {
            now.isBefore(lightAt) || !now.isBefore(darkAt)
        } else {
            // Unusual cross-midnight light window: dark between darkAt and lightAt.
            !now.isBefore(darkAt) && now.isBefore(lightAt)
        }
    }

    fun hhmm(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

    fun hhmm(now: ZonedDateTime): String = "%02d:%02d".format(now.hour, now.minute)

    fun parseHhmm(value: String): LocalTime? = runCatching {
        val parts = value.trim().split(":")
        val h = parts[0].toInt()
        val m = if (parts.size > 1) parts[1].take(2).toInt() else 0
        LocalTime.of(h, m)
    }.getOrNull()

    fun displayTime(time: String?, language: String): String {
        val t = parseHhmm(time ?: return "") ?: return time ?: ""
        val hour12 = if (t.hour % 12 == 0) 12 else t.hour % 12
        return when (language) {
            "zh" -> {
                val period = when (t.hour) {
                    in 0..4 -> "凌晨"
                    5 -> "早上"
                    in 6..11 -> "上午"
                    12 -> "中午"
                    in 13..17 -> "下午"
                    else -> "晚上"
                }
                "%s %d:%02d".format(period, hour12, t.minute)
            }
            "ja" -> {
                val period = if (t.hour < 12) "午前" else "午後"
                "%s%d:%02d".format(period, hour12, t.minute)
            }
            else -> {
                val suffix = if (t.hour < 12) "AM" else "PM"
                "%d:%02d %s".format(hour12, t.minute, suffix)
            }
        }
    }

    /** Delay until the next local occurrence of HH:mm; today if still ahead, else tomorrow. */
    fun delayUntilNext(time: String, now: ZonedDateTime): Duration {
        val target = parseHhmm(time) ?: LocalTime.of(8, 0)
        var next = now.withHour(target.hour).withMinute(target.minute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    // --- Glyph guessing ----------------------------------------------------

    private val glyphKeywords: List<Pair<String, List<String>>> = listOf(
        "phone" to listOf("call ", "call mom", "call dad", "phone", "打电话", "电话", "打电话给", "打电话", "電話", "電話する", "连络", "聯絡"),
        "tooth" to listOf("dentist", "tooth", "teeth", "floss", "牙医", "看牙", "刷牙", "歯医者", "歯", "歯みがき"),
        "shoe" to listOf("run", "running", "walk", "jog", "跑步", "散步", "走る", "ランニング"),
        "document" to listOf("deck", "pitch", "slide", "presentation", "report", "document", "doc", "essay", "提案", "汇报", "报告", "简报", "文档", "资料", "プレゼン", "資料", "書類"),
        "gift" to listOf("gift", "present", "birthday", "礼物", "生日", "プレゼント", "誕生日"),
        "leaf" to listOf("plant", "garden", "water the", "浇花", "植物", "観葉植物", "水やり"),
        "book" to listOf("read", "book", "study", "chapter", "读书", "看书", "阅读", "本を読", "読書", "勉強"),
        "pin" to listOf("parking", "address", "pick up", "pickup", "停车", "地址", "接送", "駐車", "迎え"),
        "money" to listOf("invoice", "pay ", "bill", "budget", "tax", "发票", "付款", "账单", "交费", "請求", "支払", "税金"),
        "fork" to listOf("cook", "dinner", "lunch", "breakfast", "recipe", "eat", "做饭", "午餐", "晚餐", "做饭", "料理", "夕食", "昼食", "朝食"),
        "laundry" to listOf("laundry", "wash clothes", "洗衣服", "洗衣", "洗濯"),
        "home" to listOf("tidy", "clean", "bins", "trash", "vacuum", "打扫", "收拾", "整理", "垃圾", "掃除", "片付け", "ゴミ"),
        "pen" to listOf("write", "journal", "draft", "note", "写", "写作", "书く", "書く", "執筆"),
        "paw" to listOf("dog", "cat", "paw", "biscuit", "pet", "狗", "猫", "宠物", "散歩", "ペット", "犬", "猫"),
        "plane" to listOf("flight", "flights", "fly", "airport", "trip", "机票", "航班", "旅行", "飛行機", "空港"),
        "cart" to listOf("groceries", "grocery", "shopping", "supermarket", "buy", "买菜", "购物", "超市", "買い物", "スーパー"),
        "cup" to listOf("coffee", "tea", "soup", "drink", "咖啡", "茶", "汤", "コーヒー", "お茶", "スープ"),
        "pill" to listOf("vitamin", "medicine", "pill", "meds", "药", "维生素", "薬", "サプリ"),
        "dumbbell" to listOf("gym", "lift", "workout", "exercise", "健身", "锻炼", "运动", "ジム", "筋トレ", "運動"),
        "mail" to listOf("email", "e-mail", "reply", "inbox", "mail", "邮件", "回信", "メール", "返信"),
        "scissors" to listOf("haircut", "barber", "hair cut", "理发", "散髪", "美容院"),
        "music" to listOf("piano", "music", "sing", "guitar", "钢琴", "练琴", "音乐", "ピアノ", "音楽", "歌"),
        "code" to listOf("code", "bug", "fix", "deploy", "ship", "release", "代码", "修复", "上线", "修 bug", "コーディング", "修正", "デプロイ"),
        "heart" to listOf("stretch", "yoga", "meditate", "breathe", "瑜伽", "冥想", "伸展", "呼吸", "ヨガ", "ストレッチ"),
        "clock" to listOf("meeting", "standup", "appointment", "stand-up", "开会", "会议", "站会", "会議", "ミーティング", "打ち合わせ"),
        "car" to listOf("car", "drive", "wash the car", "oil change", "开车", "洗车", "车检", "車", "運転"),
        "plane" to listOf("book the flight", "book flights"),
        "bag" to listOf("pack", "bag", "packing", "行李", "背包", "荷造り", "パッキング"),
        "person" to listOf("meet", "visit", "see ", "联系", "见面", "会う"),
    )

    fun guessGlyph(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        for ((glyph, words) in glyphKeywords) {
            if (words.any { lower.contains(it.lowercase(Locale.ROOT)) }) return glyph
        }
        return "sparkle"
    }

    // --- Text parsing ------------------------------------------------------

    private val rememberPrefixes = listOf(
        "don't forget ", "dont forget ", "do not forget ", "remember ", "remember to ",
        "别忘了", "別忘了", "别忘记", "別忘記", "记得要", "记得", "記得",
        "忘れないで", "わすれないで", "覚えておいて", "覚えて",
    )
    private val alsoPrefixes = listOf(
        "also, ", "also ", "besides, ", "besides ", "also，", "also,", "also",
        "另外，", "另外,", "另外 ", "另外", "还有，", "还有,", "还有 ", "なお、", "なお ",
    )

    private val timeRegexEn = Regex("""(?i)\s*(?:at|@)\s*(\d{1,2})(?::(\d{2}))?\s*(a\.?m\.?|p\.?m\.?)?\b""")
    private val timeRegexTrailing = Regex("""(?i)(?:^|\s)(\d{1,2})(?::(\d{2}))\s*(a\.?m\.?|p\.?m\.?)?\s*$""")
    private val timeRegexZh = Regex("""\s*(?:在\s*)?(凌晨|早上|上午|中午|下午|傍晚|晚上)?\s*(\d{1,2})\s*(?:[:：]|点|时|時)\s*(\d{1,2})?\s*分?""")
    private val timeRegexJa = Regex("""\s*(午前|午後)?\s*(\d{1,2})\s*(?:[:：]|時|时)\s*(\d{1,2})?\s*分?""")

    private fun cleanup(text: String): String {
        return text
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""^[\s,，、;；:：\-–—]+|[\s,，、;；:：\-–—]+$"""), "")
            .replace(Regex("""(?i)\s+(at|on|for|在|に)$"""), "")
            .trim()
    }

    private fun periodTo24(hour: Int, period: String?): Int {
        if (period == null) return hour
        val p = period.lowercase(Locale.ROOT).replace(".", "")
        var h = hour
        when {
            p.startsWith("p") || p == "下午" || p == "傍晚" || p == "晚上" || p == "午後" -> {
                if (h in 1..11) h += 12
                if (h == 12 && (p == "下午" || p == "午後")) h = 12
            }
            p == "中午" -> {
                if (h in 1..10) h += 12
            }
            p == "午前" || p == "凌晨" || p == "早上" || p == "上午" -> {
                if (h == 12) h = 0
            }
        }
        return h.coerceIn(0, 23)
    }

    private fun extractTime(raw: String): Pair<String, String?> {
        // English first: a.m./p.m. and @ / at are unambiguous.
        timeRegexEn.find(raw)?.let { m ->
            val hour = m.groupValues[1].toIntOrNull()
            val minute = m.groupValues[2].toIntOrNull() ?: 0
            val period = m.groupValues[3].takeIf { it.isNotBlank() }
            if (hour != null && minute in 0..59) {
                val h24 = if (period != null) periodTo24(hour, period) else hour
                if (h24 in 0..23) {
                    val without = cleanup(raw.removeRange(m.range))
                    if (without.isNotBlank()) return without to "%02d:%02d".format(h24, minute)
                }
            }
        }
        // Also accept a trailing clock time without "at", e.g. "早饭 13:40" or
        // "breakfast 13:40" — the form shown in the app's own walkthrough.
        timeRegexTrailing.find(raw)?.let { m ->
            val hour = m.groupValues[1].toIntOrNull()
            val minute = m.groupValues[2].toIntOrNull() ?: 0
            val period = m.groupValues[3].takeIf { it.isNotBlank() }
            if (hour != null && minute in 0..59) {
                val h24 = if (period != null) periodTo24(hour, period) else hour
                if (h24 in 0..23) {
                    val without = cleanup(raw.removeRange(m.range))
                    if (without.isNotBlank()) return without to "%02d:%02d".format(h24, minute)
                }
            }
        }
        // Chinese and Japanese use 点/時 or a colon with an optional period word.
        val cjk = if (raw.any { it.code in 0x3040..0x30FF }) timeRegexJa else timeRegexZh
        cjk.find(raw)?.let { m ->
            val period = m.groupValues[1].takeIf { it.isNotBlank() }
            val hour = m.groupValues[2].toIntOrNull()
            val minute = m.groupValues[3].toIntOrNull() ?: 0
            if (hour != null && hour in 0..23 && minute in 0..59) {
                val without = cleanup(raw.removeRange(m.range))
                if (without.isNotBlank()) {
                    return without to "%02d:%02d".format(periodTo24(hour, period), minute)
                }
            }
        }
        return cleanup(raw) to null
    }

    /**
     * Turns one typed or spoken phrase into an item. Besides stripping a
     * remembered-item lead-in, this recognises "at 3:00 PM", Chinese 下午3点
     * and Japanese 15時 so the sentence can format the time in the user's
     * language and the reminder worker can schedule it.
     */
    fun parseItem(rawInput: String): ParsedItem {
        var raw = rawInput.replace(Regex("""\s+"""), " ").trim()
        var kind = ItemKind.INTENTION
        val lower = raw.lowercase(Locale.ROOT)
        for (prefix in rememberPrefixes) {
            if (lower.startsWith(prefix.lowercase(Locale.ROOT))) {
                raw = raw.substring(prefix.length).trim()
                kind = ItemKind.REMEMBER
                break
            }
        }
        if (kind == ItemKind.INTENTION) {
            val lowerForAlso = raw.lowercase(Locale.ROOT)
            for (prefix in alsoPrefixes) {
                if (lowerForAlso.startsWith(prefix.lowercase(Locale.ROOT))) {
                    val rest = raw.substring(prefix.length).trim()
                    if (rest.isNotBlank()) {
                        raw = rest
                        kind = ItemKind.ALSO
                    }
                    break
                }
            }
        }
        if (raw.isBlank()) raw = rawInput.trim()
        val (withoutTime, time) = extractTime(raw)
        val text = cleanup(withoutTime).ifBlank { cleanup(raw) }
        return ParsedItem(
            text = text.ifBlank { rawInput.trim() },
            glyph = guessGlyph(text.ifBlank { rawInput }),
            kind = kind,
            time = time,
        )
    }

    /**
     * Splits a spoken/typed multi-item utterance into separate things. It
     * prefers punctuation and explicit conjunctions so "Rina's gift" and
     * "finish the pitch deck" remain single items.
     */
    fun splitItems(raw: String, language: String): List<String> {
        var s = raw.replace(Regex("""\s+"""), " ").trim()
        if (s.isEmpty()) return emptyList()
        // Normalise spoken list separators to commas before splitting.
        s = s.replace(Regex("""\s*(?:,|，|、|;|；|\n)\s*"""), "|")
        s = s.replace(Regex("""(?i)\s+(?:and then|and|then)\s+"""), "|")
        if (language == "zh") {
            s = s.replace(Regex("""\s*(?:然后|还有|以及|并且|再)\s*"""), "|")
            // "和" is only a separator when it stands between two sizeable phrases.
            s = Regex("""([\u4e00-\u9fffA-Za-z0-9]{2,})\s*和\s*([\u4e00-\u9fffA-Za-z0-9]{2,})""").replace(s) { m ->
                m.groupValues[1] + "|" + m.groupValues[2]
            }
        }
        if (language == "ja") {
            s = s.replace(Regex("""\s*(?:そして|それから|、)\s*"""), "|")
        }
        return s.split('|')
            .map { cleanup(it) }
            .map { it.replace(Regex("""(?i)^(?:also|and|then)\s+"""), "").trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(12)
    }

    /** Items spoken in one utterance, with each item parsed independently. */
    fun parseSpoken(raw: String, language: String): List<ParsedItem> =
        splitItems(raw, language).map(::parseItem).filter { it.text.isNotBlank() }

    /** A friendly matching helper used by tests and the widget's summary. */
    fun approxEqual(a: Float, b: Float, tolerance: Float = 0.002f): Boolean = abs(a - b) <= tolerance
}
