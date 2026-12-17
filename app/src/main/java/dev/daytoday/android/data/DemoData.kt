package dev.daytoday.android.data

import dev.daytoday.android.engine.DayLogic
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.LookBack
import dev.daytoday.android.model.Weather
import java.time.LocalDate
import java.util.Random

/**
 * A deterministic, clearly labelled sample for exploring the calendar and the
 * Today page. Sample data is only loaded when the user explicitly asks for it
 * (or when a debug build receives the documented screenshot intent extra).
 */
object DemoData {
    private data class Template(
        val intents: List<Pair<String, String>>,
        val remembers: List<Triple<String, String, String?>>,
        val reflection: String,
        val lookBack: String? = null,
    )

    private val templates = listOf(
        Template(
            listOf("finish the pitch deck" to "document", "call Mom" to "phone", "go for a run" to "shoe"),
            listOf(Triple("Rina’s gift", "gift", null), Triple("dentist", "tooth", "15:00")),
            "Long, but good. Mom sounded happy.",
            "The deck got approved. Worth it.",
        ),
        Template(
            listOf("water the plants" to "leaf", "read before bed" to "book"),
            listOf(Triple("parking B3", "pin", null)),
            "Slow morning. I liked it.",
        ),
        Template(
            listOf("send the invoice" to "money", "cook something new" to "fork"),
            listOf(Triple("bins out tonight", "home", null)),
            "The new recipe needs more salt.",
        ),
        Template(
            listOf("write the first page" to "pen", "walk Biscuit" to "paw"),
            emptyList(),
            "One page is still a page.",
        ),
        Template(
            listOf("book the flights" to "plane", "call Dad back" to "phone", "tidy the desk" to "home"),
            listOf(Triple("passport renewal", "document", null)),
            "Flights booked. Desk still a mess.",
        ),
        Template(
            listOf("get groceries" to "cart", "make soup" to "cup"),
            listOf(Triple("vitamins", "pill", null)),
            "Soup was the right call.",
        ),
        Template(
            listOf("lift at the gym" to "dumbbell", "reply to Sam" to "mail"),
            listOf(Triple("haircut", "scissors", "17:30")),
            "Felt strong today.",
        ),
        Template(
            listOf("practise piano" to "music", "finish the book" to "book"),
            emptyList(),
            "Twenty minutes of scales. Fine.",
        ),
        Template(
            listOf("ship the fix" to "code", "stretch" to "heart"),
            listOf(Triple("standup", "clock", "09:30")),
            "Fixed it before lunch, broke something after.",
        ),
        Template(
            listOf("coffee with Lea" to "cup", "post the parcel" to "send"),
            listOf(Triple("Lea’s birthday next week", "gift", null)),
            "Lea is moving to Lisbon.",
        ),
        Template(
            listOf("rest" to "moon"),
            emptyList(),
            "Did nothing, on purpose.",
        ),
        Template(
            listOf("go for a run" to "shoe", "clean the bike" to "car"),
            listOf(Triple("return library books", "book", null)),
            "",
        ),
    )

    private val morningWeights = listOf(
        Weather.SUNNY to 3, Weather.CLEAR to 4, Weather.CLOUDY to 3,
        Weather.HAZY to 2, Weather.SNOWY to 1, Weather.RAINY to 2, Weather.STORMY to 1,
    )

    private val lookBacks = listOf(
        "Still the best soup of the winter.",
        "Lea sent a photo of the new flat.",
        "The flights got cheaper a week later. Oh well.",
    )

    fun days(today: LocalDate, dayStartTime: String = "04:00"): List<DayEntry> {
        val rng = Random(20261205L)
        val out = ArrayList<DayEntry>()
        val start = today.minusDays(48)
        val settledLabel = DayLogic.parseHhmm(dayStartTime)?.let(DayLogic::hhmm) ?: "04:00"

        var date = start
        var templateIndex = 0
        while (date.isBefore(today)) {
            val isYesterday = date == today.minusDays(1)
            val daysAgo = today.toEpochDay() - date.toEpochDay()
            if (!isYesterday && rng.nextInt(100) < 15) {
                // A deliberately skipped day stays blank.
                date = date.plusDays(1)
                continue
            }

            val morning = pickWeighted(rng)
            val ending = if (rng.nextInt(100) < 74) nearby(rng, morning) else null
            val template = templates[templateIndex % templates.size]
            templateIndex++

            val items = ArrayList<DayItem>()
            template.intents.forEachIndexed { index, pair ->
                val done = if (isYesterday) rng.nextInt(100) < 34 || index == template.intents.lastIndex else rng.nextInt(100) < 66
                items += DayItem(
                    id = "demo-${date.toEpochDay()}-i$index",
                    text = pair.first,
                    glyph = pair.second,
                    kind = ItemKind.INTENTION,
                    done = done,
                )
            }
            template.remembers.forEachIndexed { index, triple ->
                items += DayItem(
                    id = "demo-${date.toEpochDay()}-r$index",
                    text = triple.first,
                    glyph = triple.second,
                    kind = ItemKind.REMEMBER,
                    time = triple.third,
                    done = rng.nextInt(100) < 40,
                )
            }
            if (isYesterday) {
                // Keep the sample tidy: no automatic carry-over prompt on first launch.
                val clean = ArrayList<DayItem>()
                for (item in items.distinctBy { it.id }) {
                    clean += if (item.kind == ItemKind.INTENTION && !item.done) {
                        item.copy(resolution = dev.daytoday.android.model.Resolution.LET_GO)
                    } else item
                }
                items.clear()
                items.addAll(clean)
            }

            val hour = 6 + rng.nextInt(3)
            val minute = rng.nextInt(60)
            val entry = DayEntry(
                date = DayLogic.iso(date),
                morning = morning,
                ending = ending,
                items = items.distinctBy { it.id },
                reflection = if (ending != null) template.reflection else "",
                writtenAt = "%02d:%02d".format(hour, minute),
                settledAt = settledLabel,
                lookBacks = if (template.lookBack != null && rng.nextInt(100) < 45 && daysAgo > 2) {
                    listOf(
                        LookBack(
                            id = "demo-${date.toEpochDay()}-look",
                            date = DayLogic.iso(date.plusDays((3 + rng.nextInt(5)).toLong())),
                            text = lookBacks[rng.nextInt(lookBacks.size)],
                        ),
                    )
                } else emptyList(),
            )
            out += entry
            date = date.plusDays(1)
        }

        // Today is the page shown in the App Store story: one thing done so far,
        // a warm sunny sky, and two things not to forget.
        val todayEntry = DayEntry(
            date = DayLogic.iso(today),
            morning = Weather.SUNNY,
            items = listOf(
                DayItem("demo-today-mom", "call Mom", "phone", ItemKind.INTENTION, done = true),
                DayItem("demo-today-run", "go for a run", "shoe", ItemKind.INTENTION),
                DayItem("demo-today-deck", "finish the deck", "document", ItemKind.INTENTION),
                DayItem("demo-today-gift", "Rina’s gift", "gift", ItemKind.REMEMBER),
                DayItem("demo-today-dentist", "the dentist", "tooth", ItemKind.REMEMBER, time = "15:00"),
            ),
            reflection = "",
            writtenAt = "08:30",
        )
        out += todayEntry
        return out
    }

    private fun pickWeighted(rng: Random): Weather {
        val total = morningWeights.sumOf { it.second }
        var roll = rng.nextInt(total)
        for ((weather, weight) in morningWeights) {
            roll -= weight
            if (roll < 0) return weather
        }
        return Weather.SUNNY
    }

    private fun nearby(rng: Random, weather: Weather): Weather {
        val index = weather.ordinal + rng.nextInt(3) - 1
        return Weather.entries[index.coerceIn(0, Weather.entries.lastIndex)]
    }
}
