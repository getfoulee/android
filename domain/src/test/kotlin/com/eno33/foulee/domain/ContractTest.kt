package com.eno33.foulee.domain

import java.io.File
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Runs every shared case of `contract/` against the Kotlin domain. */
class ContractTest {
    @Test
    fun streak() = eachCase("streak.json") { case -> for (steps in StepsGoals) streakCase(case, steps) }

    private fun streakCase(case: JsonObject, steps: Steps) {
        val history = case.dayValues("history")
        val goal = Goal(
            minutes = case.getValue("goalMinutes").jsonPrimitive.int,
            chosenDays = case.weekdays("activeDays"),
            steps = steps,
        )
        val expected = case.getValue("expected").jsonObject
        assertEquals(
            Streak(
                current = expected.getValue("current").jsonPrimitive.int,
                best = expected.getValue("best").jsonPrimitive.int,
                isAtLeast = expected.getValue("isAtLeast").jsonPrimitive.boolean,
            ),
            Streak.of(
                history = history,
                goal = goal,
                today = LocalDate.parse(case.text("today")),
                readableFrom = case.getValue("readableFrom").takeIf { it !is JsonNull }
                    ?.let { LocalDate.parse(it.jsonPrimitive.content) },
            ),
        )
    }

    @Test
    fun activeMinutes() = eachCase("active-minutes.json") { case ->
        val sessions = case.getValue("sessions").jsonArray.map { it.jsonObject }.map {
            Session(
                start = Instant.parse(it.text("start")),
                active = Duration.ofSeconds(it.getValue("activeSeconds").jsonPrimitive.long),
                end = Instant.parse(it.text("end")),
            )
        }
        assertEquals(case.dayValues("expected"), ActiveMinutes.byDay(sessions, ZoneId.of(case.text("zone"))))
    }

    @Test
    fun weekStrip() = eachCase("week-strip.json") { case -> for (steps in StepsGoals) weekStripCase(case, steps) }

    private fun weekStripCase(case: JsonObject, steps: Steps) {
        val today = LocalDate.parse(case.text("today"))
        val expected = case.getValue("expected").jsonObject
        val period = RecapPeriod.current(PeriodKind.Week, today).copy(last = today.with(DayOfWeek.SUNDAY))
        val goal = Goal(case.getValue("goalMinutes").jsonPrimitive.int, case.weekdays("activeDays"), steps)
        assertEquals(
            expected.getValue("days").jsonArray.map { it.jsonObject.text("state") },
            PeriodDays.of(period, case.dayValues("minutes"), goal, today, null).days.map { it.state.name.lowercase() },
        )
        assertEquals(
            WeekStrip(
                days = expected.getValue("days").jsonArray.map { it.jsonObject }.map { day ->
                    val date = LocalDate.parse(day.text("date"))
                    WeekDay(date, WeekDayState.entries.first { it.name.lowercase() == day.text("state") }, date == today)
                },
                keptDays = KeptDays(expected.getValue("keptDays").jsonPrimitive.int),
                plannedDays = PlannedDays(expected.getValue("plannedDays").jsonPrimitive.int),
            ),
            WeekStrip.of(
                minutes = case.dayValues("minutes"),
                goal = Goal(case.getValue("goalMinutes").jsonPrimitive.int, case.weekdays("activeDays"), steps),
                today = today,
            ),
        )
    }

    @Test
    fun dayToggle() = eachCase("day-toggle.json") { case ->
        assertEquals(
            case.weekdays("expected"),
            case.weekdays("activeDays").toggling(
                day = DayOfWeek.valueOf(case.text("toggle").uppercase()),
                keepingOne = case.getValue("keepingOne").jsonPrimitive.boolean,
            ),
        )
    }

    @Test
    fun outingRows() = eachCase("outing-rows.json") { case ->
        val sessions = case.sessions("sessions")
        val expected = case.sessions("expected")
        assertEquals(expected, OutingRows.of(sessions))
        assertEquals("sessions reversed", expected, OutingRows.of(sessions.reversed()))
    }

    @Test
    fun lastOuting() = eachCase("last-outing.json") { case ->
        val sessions = case.sessions("sessions")
        val expected = case.getValue("expected").takeIf { it !is JsonNull }?.jsonObject?.let {
            LastOuting(it.sport(), Instant.parse(it.text("start")), it.getValue("activeMinutes").jsonPrimitive.int)
        }
        val readableFrom = case.getValue("readableFrom").takeIf { it !is JsonNull }
            ?.let { LocalDate.parse(it.jsonPrimitive.content) } ?: LocalDate.MIN
        val today = LocalDate.parse(case.text("today"))
        val zone = ZoneId.of(case.text("zone"))
        assertEquals(expected, LastOuting.of(sessions, readableFrom, today, zone))
        assertEquals("sessions reversed", expected, LastOuting.of(sessions.reversed(), readableFrom, today, zone))
    }

    @Test
    fun dayFigures() = eachCase("day-figures.json") { case ->
        val locale = Locale.forLanguageTag(case.text("locale"))
        val input = case.getValue("input").jsonObject
        fun metres() = Distance(input.getValue("metres").jsonPrimitive.double)
        val actual = when (val kind = case.text("kind")) {
            "steps" -> stepsText(Steps(input.getValue("steps").jsonPrimitive.int), locale)
            "distance" -> distanceText(metres(), locale)
            "spokenDistance" -> spokenDistanceText(metres(), locale)
            "energy" -> energyText(Energy(input.getValue("kilocalories").jsonPrimitive.double), locale)
            else -> error("unknown kind: $kind")
        }
        assertEquals(case.text("expected"), actual)
    }

    @Test
    fun stepsGoal() = eachCase("steps-goal.json") { case ->
        val goalSteps = Steps(case.getValue("stepsGoal").jsonPrimitive.int)
        val expected = case.getValue("expected").jsonPrimitive.boolean
        when (val kind = case.text("kind")) {
            "reached" -> assertEquals(
                expected,
                Goal(20, emptySet(), goalSteps).reachesSteps(Steps(case.getValue("steps").jsonPrimitive.int)),
            )
            "movedOnRestDay" -> {
                val today = LocalDate.of(2026, 12, 26) // a Saturday
                val activeDay = if (case.getValue("restDay").jsonPrimitive.boolean) DayOfWeek.MONDAY else today.dayOfWeek
                assertEquals(
                    expected,
                    movedOnRestDay(
                        minutes = case.getValue("minutes").jsonPrimitive.int,
                        steps = case.getValue("steps").takeIf { it !is JsonNull }?.jsonPrimitive?.int?.let(::Steps),
                        goal = Goal(20, setOf(activeDay), goalSteps),
                        today = today,
                    ),
                )
            }
            else -> error("unknown kind: $kind")
        }
    }

    @Test
    fun favoriteSports() = eachCase("favorite-sports.json") { case ->
        val favorites = FavoriteSports.of(case.sports("favorites").toSet())
        val expected = case.sports("expected")
        when (val kind = case.text("kind")) {
            "toggle" -> assertEquals(expected.toSet(), favorites.toggling(Sport.valueOf(case.text("sport"))).sports)
            "order" -> assertEquals(expected, favorites.ordered())
            else -> error("unknown kind: $kind")
        }
    }

    @Test
    fun whatsNew() = eachCase("whats-new.json") { case ->
        fun release(version: String) = Release(AppVersion(version), emptyList<String>())
        val releases = case.getValue("releases").jsonArray.map { release(it.jsonPrimitive.content) }
        val lastSeen = case.getValue("lastSeen").takeIf { it !is JsonNull }?.let { AppVersion(it.jsonPrimitive.content) }
        val expected = case.getValue("expected").takeIf { it !is JsonNull }?.let { release(it.jsonPrimitive.content) }
        assertEquals(expected, releases.toShow(AppVersion(case.text("current")), lastSeen))
    }

    @Test
    fun `the daily series fills the days without a session`() {
        val monday = LocalDate.parse("2026-12-28")
        assertEquals(
            mapOf(monday to 0, monday.plusDays(1) to 0),
            ActiveMinutes.daily(emptyList(), monday, monday.plusDays(1), ZoneId.of("Europe/Paris")),
        )
    }

    /** The steps goal never changes a kept day. */
    private val StepsGoals = listOf(Steps(2_000), Steps(15_000))

    private fun eachCase(file: String, check: (JsonObject) -> Unit) {
        val folder = File("../contract")
        val cases = Json.parseToJsonElement(File(folder, file).readText()).jsonObject.getValue("cases").jsonArray
        assertTrue("$file holds no case", cases.isNotEmpty())
        val failures = cases.map { it.jsonObject }.mapNotNull { case ->
            runCatching { check(case) }.exceptionOrNull()?.let { "${case.text("name")}: ${it.message}" }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private fun JsonObject.sessions(key: String): List<Session> = getValue(key).jsonArray.map { it.jsonObject }.map {
        val start = Instant.parse(it.text("start"))
        val active = Duration.ofSeconds(it.getValue("activeSeconds").jsonPrimitive.long)
        val end = it["end"]?.let { end -> Instant.parse(end.jsonPrimitive.content) } ?: start.plus(active)
        Session(start, active, end, it.sport())
    }

    private fun JsonObject.sport(): Sport? = getValue("sport").jsonPrimitive.contentOrNull?.let(Sport::valueOf)

    private fun JsonObject.sports(key: String): List<Sport> =
        getValue(key).jsonArray.map { Sport.valueOf(it.jsonPrimitive.content) }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    private fun JsonObject.weekdays(key: String): Set<DayOfWeek> =
        getValue(key).jsonArray.map { DayOfWeek.valueOf(it.jsonPrimitive.content.uppercase()) }.toSet()

    private fun JsonObject.dayValues(key: String): Map<LocalDate, Int> =
        getValue(key).jsonObject.entries.associate { (day, minutes) -> LocalDate.parse(day) to minutes.jsonPrimitive.int }
}
