package com.eno33.foulee.usecase

import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.Release
import com.eno33.foulee.domain.toShow
import kotlinx.coroutines.flow.first

/** Decides whether the "Nouveautés" sheet is due at the home's opening (iOS `WhatsNewStore`). */
class WhatsNew<T>(
    private val store: PreferencesStore,
    private val releases: List<Release<T>>,
    private val current: AppVersion,
) {
    /** The release to show now, or null. Nothing to show marks [current] as seen at once. */
    suspend fun pending(): Release<T>? {
        val prefs = when (val read = store.preferences.first()) {
            is PreferencesRead.Read -> read.preferences
            PreferencesRead.Failed -> return null
        }
        val lastSeen = prefs.whatsNewLastSeen
        if (lastSeen == current) return null
        // Differs from iOS on purpose (story AC4): a release without notes must not hide an older one with notes.
        val release = releases.filter { it.items.isNotEmpty() }.toShow(current, lastSeen)
        if (release == null) store.saveWhatsNewSeen(current)
        return release
    }

    suspend fun markSeen(): PreferenceSave = store.saveWhatsNewSeen(current)
}
