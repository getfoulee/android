package com.eno33.foulee.adapter.healthconnect

import java.util.concurrent.CompletableFuture
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

// The tests need no coroutine library: run one suspend call to completion on this thread.
internal fun <T> blocking(block: suspend () -> T): T {
    val done = CompletableFuture<Result<T>>()
    block.startCoroutine(Continuation(EmptyCoroutineContext) { done.complete(it) })
    return done.get().getOrThrow()
}
