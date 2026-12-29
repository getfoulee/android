package com.eno33.foulee

import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.AccessState

class FakeAccess(var next: AccessState = AccessState.Granted) : AccessCheck {
    override suspend fun state(): AccessState = next
}
