package com.eno33.foulee

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.GoalActivity
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.CurrentAccess
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.LocalDay
import com.eno33.foulee.usecase.localDays
import com.eno33.foulee.usecase.TodayAndStreak
import com.eno33.foulee.usecase.TodayResult
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val ports: Ports get() = (application as FouleeApplication).ports
    private var state by mutableStateOf<AccessState?>(null)
    private var home by mutableStateOf<Home?>(null)
    private var canOpenSettings by mutableStateOf(false)
    private var goalOpening = false
    private val settingsIntent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Today's minutes and the streak are health data: keep them out of the recent-apps thumbnail.
        setRecentsScreenshotEnabled(false)
        lifecycleScope.launch {
            // Resuming restarts the flow, so it also refreshes the sessions; a save while resumed refreshes at once.
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(ports.goals.goal, localDays(ports.clock), retries) { goal, day, _ -> goal to day }
                    .collectLatest { (goal, day) -> load(goal, day) }
            }
        }
        setContent {
            // The returned set is ignored on purpose: coming back resumes the activity, and that check decides.
            val request = rememberLauncherForActivityResult(
                PermissionController.createRequestPermissionResultContract(),
            ) {}
            FouleeTheme {
                val onAsk = { request.launch(setOf(HealthPermission.getReadPermission(ExerciseSessionRecord::class))) }
                val onAskWhole = { request.launch(setOf(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)) }
                val onOpenSettings = { startActivity(settingsIntent) }
                val onOpenGoal = {
                    // A second tap before the goal screen covers this one must not start a second copy.
                    if (!goalOpening) {
                        goalOpening = true
                        startActivity(Intent(this, GoalActivity::class.java))
                    }
                }
                when (val access = state) {
                    null, AccessState.Granted -> {
                        val shown = home
                        // The date is not read while loading. Today, now and the zone all come from one LocalDay.
                        val day = shown?.day ?: ports.clock().let { LocalDay(LocalDate.now(it), it.zone) }
                        HomeScreen(
                            result = shown?.result,
                            today = day.date,
                            // Only the date of `now` is read (the moment of the last outing), so the start of the loaded day serves.
                            now = day.date.atStartOfDay(day.zone).toInstant(),
                            zone = day.zone,
                            onRetry = { retries.value++ },
                            onAsk = onAsk,
                            onAskWhole = onAskWhole,
                            onOpenSettings = onOpenSettings,
                            onOpenGoal = onOpenGoal,
                            canOpenSettings = canOpenSettings,
                        )
                    }
                    AccessState.Missing, AccessState.Unavailable, AccessState.Failed ->
                        AccessScreen(access, onAsk, onOpenSettings, { retries.value++ }, canOpenSettings)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        goalOpening = false
    }

    // Counts the taps on "Try again": a counter, so every tap is a new value.
    private val retries = MutableStateFlow(0)

    // Cancelled by collectLatest when the day, the zone, the goal or a retry changes, so only the latest read writes the state.
    private suspend fun load(emitted: GoalRead, day: LocalDay) {
        canOpenSettings = settingsIntent.resolveActivity(packageManager) != null
        // Figures stay only if computed for this day, zone and goal, and are not a failure.
        val shown = home
        if (shown == null || shown.day != day || shown.result == TodayResult.Failed || shown.goal != emitted) {
            home = null
        }
        val currentAccess = CurrentAccess(ports.access, ports.history)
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
            if (again == AccessState.Granted) Home(TodayResult.Failed, day, goal) else null
        } else {
            Home(result, day, goal)
        }
    }

    private class Home(val result: TodayResult, val day: LocalDay, val goal: GoalRead)
}
