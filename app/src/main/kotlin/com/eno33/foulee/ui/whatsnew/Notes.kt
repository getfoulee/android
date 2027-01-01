package com.eno33.foulee.ui.whatsnew

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.eno33.foulee.domain.Release

/** One line of the "Nouveautés" sheet. */
data class Note(@DrawableRes val icon: Int, @StringRes val title: Int, @StringRes val text: Int)

/** The notes per release, in any order. Empty until a release has something to announce. */
val releaseNotes: List<Release<Note>> = emptyList()
