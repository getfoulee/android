package com.eno33.foulee.adapter.system

import android.app.UiModeManager
import com.eno33.foulee.usecase.Theme
import org.junit.Assert.assertEquals
import org.junit.Test

class UiModeAppThemeTest {
    @Test
    fun `each theme maps to its night mode`() {
        assertEquals(UiModeManager.MODE_NIGHT_NO, nightMode(Theme.Light))
        assertEquals(UiModeManager.MODE_NIGHT_YES, nightMode(Theme.Dark))
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, nightMode(Theme.System))
    }

    @Test
    fun `apply hands the mapped mode to the seam`() {
        val modes = mutableListOf<Int>()
        UiModeAppTheme { modes += it }.apply(Theme.Dark)
        assertEquals(listOf(UiModeManager.MODE_NIGHT_YES), modes)
    }
}
