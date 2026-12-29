package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class DayPart { Morning, Afternoon, Evening }

/** When an outing took place. Port of `OutingMoment.swift` (getfoulee/foulee at 76babaf). */
sealed interface OutingMoment {
    data class Today(val part: DayPart) : OutingMoment
    data class Yesterday(val part: DayPart) : OutingMoment
    data class ThisWeek(val day: DayOfWeek) : OutingMoment
    data class Earlier(val date: LocalDate) : OutingMoment

    companion object {
        fun of(start: Instant, now: Instant, zone: ZoneId): OutingMoment {
            val local = start.atZone(zone)
            val date = local.toLocalDate()
            val part = when {
                local.hour < 12 -> DayPart.Morning
                local.hour < 18 -> DayPart.Afternoon
                else -> DayPart.Evening
            }
            return when (ChronoUnit.DAYS.between(date, now.atZone(zone).toLocalDate())) {
                0L -> Today(part)
                1L -> Yesterday(part)
                in Long.MIN_VALUE..6L -> ThisWeek(date.dayOfWeek)
                else -> Earlier(date)
            }
        }
    }
}
