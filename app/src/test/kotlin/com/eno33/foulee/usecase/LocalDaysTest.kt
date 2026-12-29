package com.eno33.foulee.usecase

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalDaysTest {
    private val paris = ZoneId.of("Europe/Paris")
    private var clock: Clock = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC)
    private val waits = mutableListOf<Duration>()

    // Moves the fake clock by each wait; fails after 20 waits so a bug ends the test.
    private val wait: suspend (Duration) -> Unit = {
        waits += it
        check(waits.size <= 20) { "too many waits" }
        clock = Clock.fixed(clock.instant().plus(it), clock.zone)
    }

    @Test
    fun `emits the day at once then the next day after the midnight wait`() = runBlocking {
        clock = Clock.fixed(Instant.parse("2026-12-28T23:59:30Z"), ZoneOffset.UTC)
        val days = localDays({ clock }, wait).take(2).toList()
        assertEquals(
            listOf(LocalDay(LocalDate.of(2026, 12, 28), ZoneOffset.UTC), LocalDay(LocalDate.of(2026, 12, 29), ZoneOffset.UTC)),
            days,
        )
        assertEquals(listOf(Duration.ofSeconds(30)), waits)
    }

    @Test
    fun `waits one minute and emits nothing while the day is unchanged`() = runBlocking {
        clock = Clock.fixed(Instant.parse("2026-12-28T23:55:00Z"), ZoneOffset.UTC)
        val days = localDays({ clock }, wait).take(2).toList()
        // Five silent one-minute ticks, then the day changes.
        assertEquals(LocalDate.of(2026, 12, 29), days[1].date)
        assertEquals(List(5) { Duration.ofMinutes(1) }, waits)
    }

    @Test
    fun `emits the same date in a new zone`() = runBlocking {
        var n = 0
        val tick: suspend (Duration) -> Unit = {
            if (n++ == 0) clock = Clock.fixed(clock.instant(), paris)
        }
        val days = localDays({ clock }, tick).take(2).toList()
        assertEquals(
            listOf(LocalDay(LocalDate.of(2026, 12, 28), ZoneOffset.UTC), LocalDay(LocalDate.of(2026, 12, 28), paris)),
            days,
        )
    }
}
