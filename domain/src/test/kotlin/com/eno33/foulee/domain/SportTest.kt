package com.eno33.foulee.domain

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SportTest {
    // getfoulee/foulee at 76babaf: FouleeDomain/Sources/Sport/Sport.swift (case order),
    // SportDescriptor+Catalog.swift and SportDescriptor+Watch.swift (`location`),
    // SportDescriptor+LiveMetrics.swift (`isOuting: location == .outdoor`).
    private val ios = listOf(
        "walking" to true, "running" to true, "hiking" to true, "trailRunning" to true,
        "strength" to false, "hiit" to false, "yoga" to false, "rowing" to false,
        "elliptical" to false, "indoorRunning" to false, "cycling" to true,
        "indoorCycling" to false, "poolSwimming" to false, "openWaterSwimming" to true,
        "triathlon" to true, "downhillSkiing" to true, "crossCountrySkiing" to true,
        "snowboarding" to true,
    )

    @Test
    fun `each iOS sport id has a case with the same isOuting, in the same order`() {
        val kotlin = Sport.entries.map { it.name.replaceFirstChar(Char::lowercase) to it.isOuting }
        assertEquals(ios, kotlin)
    }

    @Test
    fun `a session without sport has none`() {
        assertNull(Session(Instant.EPOCH, Duration.ofMinutes(5)).sport)
    }
}
