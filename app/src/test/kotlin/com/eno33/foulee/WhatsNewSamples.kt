package com.eno33.foulee

import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.Release
import com.eno33.foulee.ui.whatsnew.Note

/**
 * Notes for tests only: the real list is empty until a release has news.
 * Unit tests do not merge `src/test/res`, so the text borrows existing strings.
 */
val sampleRelease = Release(
    AppVersion("1.76"),
    listOf(
        Note(R.drawable.ic_steps, R.string.welcome_row_sports, R.string.privacy_local),
        Note(R.drawable.ic_check, R.string.welcome_row_goal, R.string.privacy_write),
    ),
)
