package com.eno33.foulee

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import android.os.SystemClock
import com.eno33.foulee.adapter.healthconnect.dayPermissions
import com.eno33.foulee.ui.firstlaunch.FirstLaunchFlow
import com.eno33.foulee.usecase.Entry
import com.eno33.foulee.usecase.FirstLaunch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.eno33.foulee.domain.Release
import com.eno33.foulee.ui.whatsnew.Note
import com.eno33.foulee.ui.whatsnew.WhatsNewSheet
import com.eno33.foulee.usecase.WhatsNew
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.settings.SettingsActivity
import com.eno33.foulee.ui.recap.RecapActivity
import com.eno33.foulee.ui.HomeLoading
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.CurrentAccess
import com.eno33.foulee.usecase.DayFigures
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.LocalDay
import com.eno33.foulee.usecase.localDays
import com.eno33.foulee.usecase.TodayAndStreak
import com.eno33.foulee.usecase.TodayFigures
import com.eno33.foulee.usecase.TodayResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val ports: Ports get() = (application as FouleeApplication).ports
    private var state by mutableStateOf<AccessState?>(null)
    private var home by mutableStateOf<Home?>(null)
    private var canOpenSettings by mutableStateOf(false)
    private var whatsNew by mutableStateOf<Release<Note>?>(null)
    private var whatsNewChecked = false
    private var settingsOpening = false
    private var recapOpening = false
    private val entry = MutableStateFlow<Entry>(Entry.Loading)
    private val firstLaunch by lazy {
        FirstLaunch(
            ports.preferences,
            { WhatsNew(ports.preferences, ports.releases, ports.version).markSeen() },
            SystemClock::elapsedRealtime,
        )
    }
    private val settingsIntent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Marked seen before a recreation (rotation, dark mode): the open sheet must come back.
        whatsNew = savedInstanceState?.getString(WHATS_NEW_OPEN)?.let { name -> ports.releases.firstOrNull { it.version.name == name } }
        enableEdgeToEdge()
        // Today's minutes and the streak are health data: keep them out of the recent-apps thumbnail.
        setRecentsScreenshotEnabled(false)
        lifecycleScope.launch { firstLaunch.entry.collect { entry.value = it } }
        lifecycleScope.launch {
            // No Health Connect read, and no sheet, while the first launch runs, also after a reset.
            entry.map { it is Entry.App || it is Entry.Failed }.distinctUntilChanged().collectLatest { over ->
                if (!over) return@collectLatest
                // Resuming restarts the flow, so it also refreshes the sessions; a save while resumed refreshes at once.
                repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    combine(ports.goals.goal, localDays(ports.clock), retries) { goal, day, _ -> goal to day }
                        .collectLatest { (goal, day) -> load(goal, day) }
                }
            }
        }
        setContent {
            // The returned set is ignored on purpose: coming back resumes the activity, and that check decides.
            val request = rememberLauncherForActivityResult(
                PermissionController.createRequestPermissionResultContract(),
            ) {}
            // Only the day request marks it asked: a history answer says nothing about the day types.
            val requestDay = rememberLauncherForActivityResult(
                PermissionController.createRequestPermissionResultContract(),
            ) { lifecycleScope.launch { ports.asked.markAsked() } }
            FouleeTheme {
                val onAsk = { requestDay.launch(dayPermissions()) }
                val onAskWhole = { request.launch(setOf(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)) }
                val onOpenSettings = { startActivity(settingsIntent) }
                val onOpenRecap = {
                    // A second tap before the summary covers this one must not start a second copy.
                    if (!recapOpening) {
                        recapOpening = true
                        startActivity(Intent(this, RecapActivity::class.java))
                    }
                }
                val onOpenAppSettings = {
                    // A second tap before the settings screen covers this one must not start a second copy.
                    if (!settingsOpening) {
                        settingsOpening = true
                        startActivity(Intent(this, SettingsActivity::class.java))
                    }
                }
                val shownEntry by entry.collectAsState()
                when (val now = shownEntry) {
                    Entry.Loading -> Surface(Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {}
                    is Entry.FirstLaunch -> FirstLaunchFlow(now, firstLaunch, ports.goals)
                    Entry.App, Entry.Failed -> when (val access = state) {
                    null, AccessState.Granted -> {
                        // Today and the zone come from the LocalDay of the figures: while loading there is none.
                        val shown = home
                        if (shown == null) {
                            HomeLoading()
                        } else {
                            HomeScreen(
                                result = shown.result,
                                today = shown.day.date,
                                zone = shown.day.zone,
                                onRetry = { retries.value++ },
                                onAsk = onAsk,
                                onAskWhole = onAskWhole,
                                onOpenSettings = onOpenSettings,
                                onOpenAppSettings = onOpenAppSettings,
                                onOpenRecap = onOpenRecap,
                                canOpenSettings = canOpenSettings,
                                figures = shown.figures,
                            )
                            // Only here: never over the access screen or the loading home.
                            whatsNew?.let { WhatsNewSheet(it, onClose = { whatsNew = null }) }
                        }
                    }
                    AccessState.Missing, AccessState.DayTypesNotAsked, AccessState.Unavailable, AccessState.Failed ->
                        AccessScreen(access, onAsk = onAsk, onOpenSettings = onOpenSettings, onRetry = { retries.value++ }, canOpenSettings = canOpenSettings)
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        whatsNew?.let { outState.putString(WHATS_NEW_OPEN, it.version.name) }
    }

    override fun onResume() {
        super.onResume()
        settingsOpening = false
        recapOpening = false
    }

    // Counts the taps on "Try again": a counter, so every tap is a new value.
    private val retries = MutableStateFlow(0)

    // Cancelled by collectLatest when the day, the zone, the goal or a retry changes, so only the latest read writes the state.
    private suspend fun load(emitted: GoalRead, day: LocalDay) {
        canOpenSettings = settingsIntent.resolveActivity(packageManager) != null
        // Figures already read for this same day and goal are not loading: kept while the next read runs.
        val kept = home?.takeIf { it.day == day && it.goal == emitted }?.figures
        // Figures stay only if computed for this day, zone and goal, and are not a failure.
        val shown = home
        if (shown == null || shown.day != day || shown.result == TodayResult.Failed || shown.goal != emitted) {
            home = null
        }
        val currentAccess = CurrentAccess(ports.access, ports.history, ports.asked)
        val access = currentAccess.state()
        state = access
        if (access != AccessState.Granted) {
            // A result from an earlier grant must not show under a new one.
            home = null
            return
        }
        // Read again, not the emitted value: after GoalRead.Failed the flow has ended and only this read lets a retry recover.
        val goal = ports.goals.goal.first()
        val result = when (val read = goal) {
            is GoalRead.Read -> TodayAndStreak(ports.sessions, ports.history).of(read.goal, day.date, day.zone)
            GoalRead.Failed -> TodayResult.Failed
        }
        // Write once, after the re-check: a refused read must not show "Allow access" meanwhile.
        home = if (result == TodayResult.NotAllowed || result == TodayResult.Unavailable) {
            // The permission may have been removed meanwhile: let the access screen take over.
            val again = currentAccess.state()
            state = again
            // Granted yet refused: the cause is unknown, so offer a retry rather than a permission already given.
            if (again == AccessState.Granted) Home(TodayResult.Failed, day, goal, kept) else null
        } else {
            Home(result, day, goal, kept)
        }
        if (home != null) checkWhatsNew()
        // After the minutes are shown: the figures never feed the result, and a failed read leaves it as it is.
        val ready = home
        if (ready != null && ready.result.hasFigures()) {
            home = Home(ready.result, day, goal, TodayFigures(ports.dayTotals).of(day))
        }
    }

    // Once per activity, when the home first shows. Own scope: a reload cancels `load`, not this check.
    private fun checkWhatsNew() {
        if (whatsNewChecked) return
        whatsNewChecked = true
        lifecycleScope.launch {
            val useCase = WhatsNew(ports.preferences, ports.releases, ports.version)
            // Null: nothing due, already seen, or the read failed.
            val release = useCase.pending() ?: return@launch
            // Set before the suspending save: a recreation during the write still saves the open release.
            whatsNew = release
            // Saved as soon as the sheet appears, so a process death while it is open does not show it again.
            // A failed save is dropped: the sheet may come back once, an acceptable degradation.
            useCase.markSeen()
        }
    }

    private class Home(val result: TodayResult, val day: LocalDay, val goal: GoalRead, val figures: DayFigures? = null)

    private fun TodayResult.hasFigures() = this is TodayResult.Ready || this is TodayResult.NothingRecorded
}

private const val WHATS_NEW_OPEN = "whatsNewOpen"
