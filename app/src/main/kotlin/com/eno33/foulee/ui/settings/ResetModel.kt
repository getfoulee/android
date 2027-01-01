package com.eno33.foulee.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eno33.foulee.usecase.ResetFoulee
import com.eno33.foulee.usecase.ResetResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Runs the reset in the view model scope, which outlives the composition: resetting the theme recreates the
 * activity, and the result must still reach the new one.
 */
class ResetModel(private val reset: ResetFoulee) : ViewModel() {
    var done by mutableStateOf(false)
        private set

    /** Counts the failed attempts, so each one announces itself again. */
    var failures by mutableIntStateOf(0)
        private set

    /** Forgets an earlier failure, so leaving and reopening the page shows no old note. */
    fun dismissFailure() {
        failures = 0
    }



    /** True from the start of a reset to its end: the host keeps the person on About meanwhile. */
    var running by mutableStateOf(false)
        private set

    fun start() {
        if (running) return
        running = true
        viewModelScope.launch {
            // A half-done reset would mix old and new settings: once started, it runs to its end.
            if (withContext(NonCancellable) { reset.reset() } == ResetResult.Done) done = true else failures++
            running = false
        }
    }
}
