package com.eno33.foulee

import com.eno33.foulee.usecase.AppTheme
import com.eno33.foulee.usecase.Theme

class FakeAppTheme : AppTheme {
    /** Runs on every apply: a test recreates the activity here, as the system does. */
    var onApply: () -> Unit = {}

    val applied = mutableListOf<Theme>()

    override fun apply(theme: Theme) {
        applied += theme
        onApply()
    }
}
