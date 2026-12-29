package com.eno33.foulee

import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.AccessState
import kotlinx.coroutines.CompletableDeferred

class FakeAccess(var next: AccessState = AccessState.Granted) : AccessCheck {
    /** When set, `state()` waits for it: the check never answers. */
    var hold: CompletableDeferred<Unit>? = null

    override suspend fun state(): AccessState {
        hold?.await()
        return next
    }
}
