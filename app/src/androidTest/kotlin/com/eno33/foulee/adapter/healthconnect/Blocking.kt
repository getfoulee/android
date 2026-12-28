package com.eno33.foulee.adapter.healthconnect

import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

// Run one suspend call to completion on this thread; the timeout keeps a stuck binder from hanging the run.
internal fun <T> blocking(block: suspend () -> T): T {
    val done = CompletableFuture<Result<T>>()
    block.startCoroutine(Continuation(EmptyCoroutineContext) { done.complete(it) })
    return done.get(60, TimeUnit.SECONDS).getOrThrow()
}
