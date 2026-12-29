package com.eno33.foulee.domain

import java.io.File
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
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
    fun streak() = eachCase("streak.json") { case ->
        val history = case.dayValues("history")
        val goal = Goal(
            minutes = case.getValue("goalMinutes").jsonPrimitive.int,
            chosenDays = case.weekdays("activeDays"),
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
    fun outingRows() = eachCase("outing-rows.json") { case ->
        fun rows(key: String) = case.getValue(key).jsonArray.map { it.jsonObject }.map {
            val start = Instant.parse(it.text("start"))
            val active = Duration.ofSeconds(it.getValue("activeSeconds").jsonPrimitive.long)
            Session(
                start = start,
                active = active,
                end = it["end"]?.let { end -> Instant.parse(end.jsonPrimitive.content) } ?: start.plus(active),
                sport = it.getValue("sport").takeIf { sport -> sport !is JsonNull }?.let { sport -> Sport.valueOf(sport.jsonPrimitive.content) },
            )
        }
        assertEquals(rows("expected"), OutingRows.of(rows("sessions")))
        assertEquals(rows("expected"), OutingRows.of(rows("sessions").reversed()))
    }

    @Test
    fun weekStrip() = eachCase("week-strip.json") { case ->
        val today = LocalDate.parse(case.text("today"))
        val expected = case.getValue("expected").jsonObject
        assertEquals(
            WeekStrip(
                days = expected.getValue("days").jsonArray.map { it.jsonObject }.map { day ->
                    val date = LocalDate.parse(day.text("date"))
                    WeekDay(date, WeekDayState.entries.first { it.name.lowercase() == day.text("state") }, date == today)
                },
                keptDays = expected.getValue("keptDays").jsonPrimitive.int,
                plannedDays = expected.getValue("plannedDays").jsonPrimitive.int,
            ),
            WeekStrip.of(
                minutes = case.dayValues("minutes"),
                goal = Goal(case.getValue("goalMinutes").jsonPrimitive.int, case.weekdays("activeDays")),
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
    fun `the daily series fills the days without a session`() {
        val monday = LocalDate.parse("2026-12-28")
        assertEquals(
            mapOf(monday to 0, monday.plusDays(1) to 0),
            ActiveMinutes.daily(emptyList(), monday, monday.plusDays(1), ZoneId.of("Europe/Paris")),
        )
    }

    private fun eachCase(file: String, check: (JsonObject) -> Unit) {
        val folder = File("../contract")
        val cases = Json.parseToJsonElement(File(folder, file).readText()).jsonObject.getValue("cases").jsonArray
        assertTrue("$file holds no case", cases.isNotEmpty())
        val failures = cases.map { it.jsonObject }.mapNotNull { case ->
            runCatching { check(case) }.exceptionOrNull()?.let { "${case.text("name")}: ${it.message}" }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    private fun JsonObject.weekdays(key: String): Set<DayOfWeek> =
        getValue(key).jsonArray.map { DayOfWeek.valueOf(it.jsonPrimitive.content.uppercase()) }.toSet()

    private fun JsonObject.dayValues(key: String): Map<LocalDate, Int> =
        getValue(key).jsonObject.entries.associate { (day, minutes) -> LocalDate.parse(day) to minutes.jsonPrimitive.int }
}
