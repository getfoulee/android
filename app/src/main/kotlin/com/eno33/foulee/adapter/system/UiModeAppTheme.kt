package com.eno33.foulee.adapter.system

import android.app.UiModeManager
import android.content.Context
import com.eno33.foulee.usecase.AppTheme
import com.eno33.foulee.usecase.Theme

internal fun nightMode(theme: Theme): Int = when (theme) {
    Theme.Light -> UiModeManager.MODE_NIGHT_NO
    Theme.Dark -> UiModeManager.MODE_NIGHT_YES
    Theme.System -> UiModeManager.MODE_NIGHT_AUTO
}

/**
 * Sets the night mode of the application: the system keeps it for the app and recreates the running activities.
 * The platform call is the [setMode] seam.
 */
class UiModeAppTheme(private val setMode: (Int) -> Unit) : AppTheme {
    override fun apply(theme: Theme) = setMode(nightMode(theme))
}

fun uiModeAppTheme(context: Context): AppTheme {
    val manager = context.getSystemService(UiModeManager::class.java)
    return UiModeAppTheme { mode -> manager?.setApplicationNightMode(mode) }
}
