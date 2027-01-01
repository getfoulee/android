package com.eno33.foulee.ui.whatsnew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.Release
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.theme.FouleeTheme

/** Full-height modal sheet over the home. Back, swipe and the close button all end in [onClose]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewSheet(release: Release<Note>, onClose: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = FouleeTheme.colors.background,
        contentColor = FouleeTheme.colors.ink,
        dragHandle = null,
    ) {
        WhatsNewContent(release, onClose, Modifier.fillMaxSize())
    }
}

/** The sheet's body, apart from the window so a picture can render it. */
@Composable
fun WhatsNewContent(release: Release<Note>, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val space = FouleeTheme.space
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(start = space.onboardingGutter, end = space.onboardingGutter, top = space.sportsTop),
        verticalArrangement = Arrangement.spacedBy(space.onboardingGap),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.whats_new_version, release.version.name).uppercase(),
                    style = FouleeTheme.type.eyebrow,
                    color = FouleeTheme.colors.secondaryText,
                )
                Text(
                    stringResource(R.string.whats_new_title),
                    style = FouleeTheme.type.largeTitle,
                    color = FouleeTheme.colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
            }
            RoundButton(R.drawable.ic_close, stringResource(R.string.whats_new_close), onClose)
        }
        release.items.forEach { note -> NoteRow(note) }
    }
}

@Composable
private fun NoteRow(note: Note) {
    val space = FouleeTheme.space
    Row(horizontalArrangement = Arrangement.spacedBy(space.onboardingGap)) {
        // Decoration: the title and the line carry the meaning.
        Icon(painterResource(note.icon), contentDescription = null, tint = FouleeTheme.colors.accent, modifier = Modifier.size(28.dp))
        Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(stringResource(note.title), style = FouleeTheme.type.headline, color = FouleeTheme.colors.ink)
            Text(stringResource(note.text), style = FouleeTheme.type.callout, color = FouleeTheme.colors.secondaryText)
        }
    }
}
