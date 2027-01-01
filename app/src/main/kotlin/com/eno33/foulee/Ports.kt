package com.eno33.foulee

import com.eno33.foulee.usecase.AccessAsked
import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.DayTotals
import com.eno33.foulee.usecase.GoalStore
import com.eno33.foulee.usecase.HistoryLimit
import com.eno33.foulee.usecase.PreferencesStore
import com.eno33.foulee.usecase.SessionSource
import java.time.Clock

/** Everything the screens need from the outside world, built once per process (ADR 0008). */
class Ports(
    val access: AccessCheck,
    val history: HistoryLimit,
    val sessions: SessionSource,
    val dayTotals: DayTotals,
    val goals: GoalStore,
    val asked: AccessAsked,
    val preferences: PreferencesStore,
    /** Read on every refresh: a [Clock] freezes its zone. */
    val clock: () -> Clock,
)
