package com.eno33.foulee.usecase

/** Remembers that the request of the day types has been asked: Health Connect cannot tell "never asked" from "refused". */
interface AccessAsked {
    /** True once the request of the day types (ADR 0011 answer 7) has returned, whatever the answer. */
    suspend fun asked(): AskedRead

    suspend fun markAsked(): AskedSave

    /** Forgets the flag, as on a new install. */
    suspend fun clear(): AskedSave
}

sealed interface AskedRead {
    data class Read(val asked: Boolean) : AskedRead

    data object Failed : AskedRead
}

sealed interface AskedSave {
    data object Saved : AskedSave

    data object Failed : AskedSave
}
