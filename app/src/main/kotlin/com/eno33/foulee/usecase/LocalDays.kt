package com.eno33.foulee.usecase

import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlin.time.toKotlinDuration

data class LocalDay(val date: LocalDate, val zone: ZoneId)

/** The local day of [clock], read again at each local midnight and at least once a minute; emits only changes. */
fun localDays(
    clock: () -> Clock,
    wait: suspend (Duration) -> Unit = { delay(it.toKotlinDuration()) },
): Flow<LocalDay> = flow {
    while (true) {
        val now = clock()
        val zone = now.zone
        val date = LocalDate.now(now)
        emit(LocalDay(date, zone))
        // atStartOfDay(zone) gives the first valid instant when a DST gap starts at midnight.
        val untilMidnight = Duration.between(now.instant(), date.plusDays(1).atStartOfDay(zone).toInstant())
        wait(minOf(untilMidnight, Duration.ofMinutes(1)))
    }
}.distinctUntilChanged()
