package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Session
import java.time.LocalDate
import java.time.ZoneId

/** Days from [first] to [last] included. */
data class DayRange(val first: LocalDate, val last: LocalDate)

/** Where recorded sessions come from. */
interface SessionSource {
    /** Sessions that touch [days] in [zone]. They are returned whole: cutting at midnight is the domain's job. */
    suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead
}

sealed interface SessionRead {
    data class Read(val sessions: List<Session>) : SessionRead

    /** Health Connect is missing or needs an update. */
    data object Unavailable : SessionRead

    /** The read permission is not granted. */
    data object NotAllowed : SessionRead

    /** I/O, IPC or rate limit failure. */
    data object Failed : SessionRead
}
