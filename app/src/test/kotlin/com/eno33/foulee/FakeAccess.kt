package com.eno33.foulee

import com.eno33.foulee.adapter.healthconnect.healthConnectAccessCheck
import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.AccessState
import org.junit.rules.ExternalResource

class FakeAccess(var next: AccessState = AccessState.Granted) : AccessCheck {
    override suspend fun state(): AccessState = next
}

/** Install with `@get:Rule(order = 0)`: it must run before the rule that launches the activity. */
class FakeAccessRule(private val fake: FakeAccess) : ExternalResource() {
    override fun before() {
        MainActivity.accessCheckFactory = { fake }
    }

    override fun after() {
        MainActivity.accessCheckFactory = ::healthConnectAccessCheck
    }
}
