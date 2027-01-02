package com.eno33.foulee.domain

import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class MetricStatsTest {
    private val tuesday = LocalDate.of(2027, 1, 5)
    private val friday = LocalDate.of(2023, 11, 17)

    @Test
    fun `day has no period, no bars, and only today's total`() {
        assertNull(MetricStats.period(StatsRange.Day, tuesday))
        assertEquals(emptyList<StatsBar>(), MetricStats.bars(StatsRange.Day, mapOf(tuesday to 5), tuesday))
        assertEquals(StatsSummary(5, 0, null), MetricStats.summary(StatsRange.Day, mapOf(tuesday to 5), tuesday))
        assertEquals(StatsSummary(0, 0, null), MetricStats.summary(StatsRange.Day, emptyMap(), tuesday))
    }

    @Test
    fun `week runs Monday to today`() {
        assertEquals(LocalDate.of(2027, 1, 4)..tuesday, MetricStats.period(StatsRange.Week, tuesday))
        assertEquals(friday.minusDays(4)..friday, MetricStats.period(StatsRange.Week, friday))
    }

    @Test
    fun `month and year start on the 1st and on 1 January`() {
        assertEquals(friday.withDayOfMonth(1)..friday, MetricStats.period(StatsRange.Month, friday))
        assertEquals(LocalDate.of(2023, 1, 1)..friday, MetricStats.period(StatsRange.Year, friday))
    }

    @Test
    fun `week never counts a day before Monday`() {
        val daily = mapOf(friday.minusDays(6) to 99, friday.minusDays(1) to 10, friday to 20)
        assertEquals(30, MetricStats.summary(StatsRange.Week, daily, friday).total)
    }

    @Test
    fun `week of minutes divides by the days elapsed, empty ones included`() {
        val sunday = LocalDate.of(2027, 1, 10)
        val monday = LocalDate.of(2027, 1, 4)
        val daily = listOf(30, 0, 55, 40, 20, 31, 30).mapIndexed { i, v -> monday.plusDays(i.toLong()) to v }.toMap()
        val summary = MetricStats.summary(StatsRange.Week, daily, sunday)
        assertEquals(StatsSummary(206, 29, StatsBar(monday.plusDays(2), 55)), summary)
    }

    @Test
    fun `average counts today and the days without value`() {
        val daily = mapOf(friday.minusDays(4) to 10, friday.minusDays(2) to 20, friday to 30)
        assertEquals(12, MetricStats.summary(StatsRange.Week, daily, friday).averagePerDay)
    }

    @Test
    fun `week and month draw one bar per day since the start`() {
        val bars = MetricStats.bars(StatsRange.Week, mapOf(friday to 3), friday)
        assertEquals(5, bars.size)
        assertEquals(StatsBar(friday, 3), bars.last())
        assertEquals(StatsBar(friday.minusDays(4), 0), bars.first())
        assertEquals(17, MetricStats.bars(StatsRange.Month, emptyMap(), friday).size)
    }

    @Test
    fun `year draws one bar per month from January to the current one`() {
        val daily = mapOf(
            LocalDate.of(2023, 1, 1) to 10, LocalDate.of(2023, 1, 31) to 20,
            LocalDate.of(2023, 3, 5) to 7, friday to 3, LocalDate.of(2022, 12, 31) to 99,
        )
        val bars = MetricStats.bars(StatsRange.Year, daily, friday)
        assertEquals(11, bars.size)
        assertEquals(LocalDate.of(2023, 1, 1), bars.first().start)
        assertEquals(listOf(30, 0, 7), bars.take(3).map { it.value })
        assertEquals(3, bars.last().value)
        val summary = MetricStats.summary(StatsRange.Year, daily, friday)
        assertEquals(40, summary.total)
        assertEquals(StatsBar(LocalDate.of(2023, 1, 1), 30), summary.best)
        assertEquals((40.0 / 321).let { Math.round(it).toInt() }, summary.averagePerDay)
    }

    @Test
    fun `no value at all gives zeros and no best`() {
        StatsRange.entries.forEach {
            assertEquals(StatsSummary(0, 0, null), MetricStats.summary(it, emptyMap(), friday))
        }
    }
}
