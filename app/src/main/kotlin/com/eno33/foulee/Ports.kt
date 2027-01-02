package com.eno33.foulee

import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.Release
import com.eno33.foulee.ui.whatsnew.Note
import com.eno33.foulee.usecase.AccessAsked
import com.eno33.foulee.usecase.AppTheme
import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.DayTotals
import com.eno33.foulee.usecase.GoalStore
import com.eno33.foulee.usecase.HistoryLimit
import com.eno33.foulee.usecase.PeriodFigures
import com.eno33.foulee.usecase.PreferencesStore
import com.eno33.foulee.usecase.SessionDetails
import com.eno33.foulee.usecase.SessionSource
import java.time.Clock

/** Everything the screens need from the outside world, built once per process (ADR 0008). */
class Ports(
    val access: AccessCheck,
    val history: HistoryLimit,
    val sessions: SessionSource,
    val dayTotals: DayTotals,
    val sessionDetails: SessionDetails,
    val periodFigures: PeriodFigures,
    val goals: GoalStore,
    val asked: AccessAsked,
    val preferences: PreferencesStore,
    val theme: AppTheme,
    val releases: List<Release<Note>>,
    val version: AppVersion,
    /** Read on every refresh: a [Clock] freezes its zone. */
    val clock: () -> Clock,
)
