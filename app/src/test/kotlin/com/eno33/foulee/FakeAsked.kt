package com.eno33.foulee

import com.eno33.foulee.usecase.AccessAsked
import com.eno33.foulee.usecase.AskedRead
import com.eno33.foulee.usecase.AskedSave

/** Starts as already asked, so the existing tests see the plain home. */
class FakeAsked(var read: AskedRead = AskedRead.Read(true)) : AccessAsked {
    var reads = 0
    var marks = 0

    override suspend fun asked(): AskedRead {
        reads++
        return read
    }

    var failClear = false

    override suspend fun clear(): AskedSave {
        if (failClear) return AskedSave.Failed
        read = AskedRead.Read(false)
        return AskedSave.Saved
    }

    override suspend fun markAsked(): AskedSave {
        marks++
        read = AskedRead.Read(true)
        return AskedSave.Saved
    }
}
