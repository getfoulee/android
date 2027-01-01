package com.eno33.foulee.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.eno33.foulee.R
import com.eno33.foulee.ui.SaveFailedNote
import com.eno33.foulee.ui.ScreenColumn
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.components.SegmentedControl
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AppTheme
import com.eno33.foulee.usecase.PreferenceSave
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.PreferencesStore
import com.eno33.foulee.usecase.Theme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val themes = listOf(Theme.Light, Theme.Dark, Theme.System)

/** The label of [theme] on the control and in the settings row. */
@Composable
internal fun themeLabel(theme: Theme): String = stringResource(
    when (theme) {
        Theme.Light -> R.string.display_theme_light
        Theme.Dark -> R.string.display_theme_dark
        Theme.System -> R.string.display_theme_system
    },
)

/**
 * Shows the stored theme, saves a pick, then applies it to the app. The pick is shown at once; when the save fails it
 * snaps back, the theme is not applied and a message says so. A pick during a save is ignored.
 * If the read failed, only the back button, the title and a message show: nothing is saved on top of an unknown value.
 */
@Composable
fun DisplayRoute(preferences: PreferencesStore, appTheme: AppTheme, onBack: () -> Unit) {
    var read by remember { mutableStateOf<PreferencesRead?>(null) }
    var pending by remember { mutableStateOf<Theme?>(null) }
    var failures by remember { mutableIntStateOf(0) }
    var failure by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onBack)
    LaunchedEffect(preferences) { preferences.preferences.collect { read = it } }

    when (val now = read) {
        null -> Unit
        PreferencesRead.Failed -> DisplayFrame(onBack) {
            Text(stringResource(R.string.display_read_failed), style = FouleeTheme.type.body, color = FouleeTheme.colors.danger)
        }
        is PreferencesRead.Read -> {
            val stored = now.preferences.theme
            DisplayPage(
                theme = pending ?: stored,
                onTheme = { next ->
                    if (pending == null && next != stored) {
                        pending = next
                        scope.launch {
                            val saved = withContext(NonCancellable) { preferences.saveTheme(next) } == PreferenceSave.Saved
                            if (saved) read = PreferencesRead.Read(now.preferences.copy(theme = next))
                            failure = if (saved) null else ++failures
                            pending = null
                            if (saved) appTheme.apply(next)
                        }
                    }
                },
                onBack = onBack,
                failure = failure,
            )
        }
    }
}

/** Stateless, as `design/screens/ReglageAffichage.png` without the blocks that wait for other stories. [failure] counts failed saves. */
@Composable
fun DisplayPage(theme: Theme, onTheme: (Theme) -> Unit, onBack: () -> Unit, failure: Int? = null) {
    DisplayFrame(onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(FouleeTheme.shapes.card).background(FouleeTheme.colors.card)
                .padding(FouleeTheme.space.settingsCardInset),
            verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.settingsDaysGap),
        ) {
            val title = stringResource(R.string.display_theme_title)
            Text(title, style = FouleeTheme.type.headline, color = FouleeTheme.colors.ink, modifier = Modifier.semantics { heading() })
            SegmentedControl(
                options = themes.map { themeLabel(it) },
                selected = themes.indexOf(theme),
                onSelect = { onTheme(themes[it]) },
                label = title,
            )
            Text(stringResource(R.string.display_theme_footer), style = FouleeTheme.type.footnote, color = FouleeTheme.colors.secondaryText)
        }
        SaveFailedNote(failure, R.string.display_save_failed)
    }
}

@Composable
private fun DisplayFrame(onBack: () -> Unit, content: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        ScreenColumn(title = null, spacing = FouleeTheme.space.cardGap) {
            // ScreenColumn pads the top by the gutter; the rest brings the button to y = 52 of the picture.
            RoundButton(R.drawable.ic_back, stringResource(R.string.goal_back), onBack, Modifier.padding(top = FouleeTheme.space.settingsTop))
            Text(
                stringResource(R.string.display_title),
                style = FouleeTheme.type.largeTitle,
                color = FouleeTheme.colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}
