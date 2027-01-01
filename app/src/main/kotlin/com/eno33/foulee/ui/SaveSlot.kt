package com.eno33.foulee.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The save step of one store: ignores a change during a save or equal to the current value, saves without being
 * cancelled, then goes back to Idle or to Failed. The failure count belongs to this slot, so a failure of another
 * store never changes it.
 */
internal class SaveSlot<T> {
    var state: SaveState<T> by mutableStateOf(SaveState.Idle)
        private set
    private var failures = 0

    /** The failed attempt to announce, if the last save failed. */
    val failure: Int? get() = (state as? SaveState.Failed)?.attempt

    /** The value being saved, else [stored]. */
    fun shown(stored: T): T = (state as? SaveState.Saving<T>)?.next ?: stored

    /** [onSaved] runs after the write, so it reads the latest state of its caller. */
    fun change(
        scope: CoroutineScope,
        current: T,
        next: T,
        save: suspend (T) -> Boolean,
        onSaved: (T) -> Unit,
        start: CoroutineStart = CoroutineStart.DEFAULT,
    ) {
        if (state is SaveState.Saving<*> || next == current) return
        state = SaveState.Saving(next)
        scope.launch(start = start) {
            val saved = withContext(NonCancellable) { save(next) }
            if (saved) onSaved(next)
            state = if (saved) SaveState.Idle else SaveState.Failed(++failures)
        }
    }
}
