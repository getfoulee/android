package com.eno33.foulee.usecase

import java.time.Instant

/** How far back the phone lets the app read. */
interface HistoryLimit {
    suspend fun access(): HistoryAccess
}

sealed interface HistoryAccess {
    /** `READ_HEALTH_DATA_HISTORY` is granted: nothing is hidden. */
    data object Whole : HistoryAccess

    /** Sessions that start before [cutoff] are hidden. [canAskWhole]: the phone offers `READ_HEALTH_DATA_HISTORY` and it is not granted. */
    data class Since(val cutoff: Instant, val canAskWhole: Boolean) : HistoryAccess

    /** No health permission at all. */
    data object NotAllowed : HistoryAccess

    data object Unavailable : HistoryAccess

    data object Failed : HistoryAccess
}
