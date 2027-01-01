package com.eno33.foulee

import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.DayTypesRead
import kotlinx.coroutines.CompletableDeferred

class FakeAccess(var next: AccessState = AccessState.Granted) : AccessCheck {
    /** What `missingDayTypes()` answers. */
    var missing: DayTypesRead = DayTypesRead.Read(emptySet())

    /** When set, `state()` waits for it: the check never answers. */
    var hold: CompletableDeferred<Unit>? = null

    override suspend fun state(): AccessState {
        hold?.await()
        return next
    }

    override suspend fun missingDayTypes(): DayTypesRead = missing
}
