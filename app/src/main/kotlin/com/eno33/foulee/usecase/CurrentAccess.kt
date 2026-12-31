package com.eno33.foulee.usecase

/** The access state the screens show. On Missing, gives the history limit a chance to drop a stale anchor (ADR 0005, #120). */
class CurrentAccess(
    private val check: AccessCheck,
    private val history: HistoryLimit,
    private val asked: AccessAsked,
) {
    suspend fun state(): AccessState {
        val state = check.state()
        if (state == AccessState.Granted) {
            // A failed read keeps Granted: the streak only needs exercise, a local flag never blocks the home.
            return if (asked.asked() == AskedRead.Read(false)) AccessState.DayTypesNotAsked else state
        }
        if (state != AccessState.Missing) return state
        // Failed may mean the anchor removal was not durable: a grant now could revive it, so offer "Try again".
        return if (history.access() == HistoryAccess.Failed) AccessState.Failed else AccessState.Missing
    }
}
