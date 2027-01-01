package com.eno33.foulee

import com.eno33.foulee.usecase.AppTheme
import com.eno33.foulee.usecase.Theme

class FakeAppTheme : AppTheme {
    val applied = mutableListOf<Theme>()

    override fun apply(theme: Theme) {
        applied += theme
    }
}
