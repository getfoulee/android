package com.eno33.foulee.usecase

import kotlinx.coroutines.flow.firstOrNull

/** Makes the whole app draw in [Theme]. `Theme.System` hands the choice back to the phone. */
fun interface AppTheme {
    fun apply(theme: Theme)
}

/**
 * Re-applies the stored theme at start, in case the system copy was lost. `Theme.System` (also the default of a fresh
 * install) applies nothing. An unreadable store applies nothing either: the system copy stays as it is.
 */
suspend fun applyStoredTheme(preferences: PreferencesStore, appTheme: AppTheme) {
    val read = preferences.preferences.firstOrNull() as? PreferencesRead.Read ?: return
    if (read.preferences.theme != Theme.System) appTheme.apply(read.preferences.theme)
}
