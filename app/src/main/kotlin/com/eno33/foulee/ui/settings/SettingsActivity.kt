package com.eno33.foulee.ui.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eno33.foulee.FouleeApplication
import com.eno33.foulee.Ports
import com.eno33.foulee.R
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.DayTypesRead
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.ResetFoulee

private enum class Page { List, Goals, Display, Access, About }

/**
 * Hosts the settings list and its pages in one activity, with one page state: system back goes page, list, home.
 * It shows no health figure, so the recents thumbnail stays as it is.
 */
class SettingsActivity : ComponentActivity() {
    // Outlives the activity: resetting the theme recreates it while the reset runs.
    private val reset: ResetModel by viewModels {
        viewModelFactory {
            initializer {
                val ports = (application as FouleeApplication).ports
                ResetModel(ResetFoulee(ports.preferences, ports.goals, ports.asked, ports.theme))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ports = (application as FouleeApplication).ports
        setContent { FouleeTheme { SettingsHost(ports, reset, onClose = ::finish) } }
    }
}

@Composable
private fun SettingsHost(ports: Ports, reset: ResetModel, onClose: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(Page.List) }
    // Watched here, not in À propos: the reset may end after the person went back to the list.
    LaunchedEffect(reset.done) { if (reset.done) onClose() }
    val read by produceState<GoalRead?>(null, ports.goals) { ports.goals.goal.collect { value = it } }
    // Read again on every resume: the grants change in Health Connect, outside the app (ADR 0006).
    var missing by remember { mutableStateOf<DayTypesRead?>(null) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, ports.access) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { missing = ports.access.missingDayTypes() }
    }
    val resources = LocalResources.current
    val locale = appLocale()
    val aboutSummary = stringResource(R.string.settings_about_summary, ports.version.name)
    val preferencesRead by produceState<PreferencesRead?>(null, ports.preferences) { ports.preferences.preferences.collect { value = it } }
    val displaySummary = (preferencesRead as? PreferencesRead.Read)?.let { themeLabel(it.preferences.theme) }
    val summary = remember(read, locale) { (read as? GoalRead.Read)?.let { goalsSummary(it.goal, locale, resources) } }
    val accessSummary = remember(missing, locale) { accessSummary(missing, locale, resources) }
    when (page) {
        Page.Goals -> GoalsRoute(ports.goals, ports.preferences, onBack = { page = Page.List })
        Page.Display -> DisplayRoute(ports.preferences, ports.theme, onBack = { page = Page.List })
        Page.Access -> AccessRoute(onBack = { page = Page.List })
        Page.About -> AboutRoute(
            ports.version.name, reset.failures.takeIf { it > 0 }, onConfirmReset = reset::start,
            // A reset must not race the writes of other pages: stay here until it ends.
            onBack = { if (!reset.running) { reset.dismissFailure(); page = Page.List } },
        )
        Page.List -> SettingsScreen(
            summary, accessSummary, displaySummary, aboutSummary,
            onOpenGoals = { page = Page.Goals }, onOpenDisplay = { page = Page.Display }, onOpenAccess = { page = Page.Access }, onOpenAbout = { page = Page.About }, onClose = onClose,
        )
    }
}
