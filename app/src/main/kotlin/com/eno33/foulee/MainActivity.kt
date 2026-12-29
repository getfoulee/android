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
import com.eno33.foulee.ui.FouleeTheme
import com.eno33.foulee.ui.GoalActivity
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.TodayAndStreak
import com.eno33.foulee.usecase.TodayResult
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Job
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
                // The value is read again inside refresh, so a retry also reads the goal first.
                ports.goals.goal.collect { refresh(it) }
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
                        // The date is not read while loading.
                        val day = shown?.day ?: LocalDate.now(ports.clock())
                        HomeScreen(
                            result = shown?.result,
                            today = day,
                            onRetry = { refresh() },
                            onAsk = onAsk,
                            onAskWhole = onAskWhole,
                            onOpenSettings = onOpenSettings,
                            onOpenGoal = onOpenGoal,
                            canOpenSettings = canOpenSettings,
                        )
                    }
                    AccessState.Missing, AccessState.Unavailable, AccessState.Failed ->
                        AccessScreen(access, onAsk, onOpenSettings, { refresh() }, canOpenSettings)
                }
            }
        }
    }

    // Only the latest refresh may write the state.
    private var check: Job? = null

    override fun onResume() {
        super.onResume()
        goalOpening = false
    }

    // A read must not outlive the resumed state: coming back starts a new one.
    override fun onPause() {
        check?.cancel()
        super.onPause()
    }

    // [emitted] is the goal that triggered the refresh, null for a retry.
    private fun refresh(emitted: GoalRead? = null) {
        check?.cancel()
        canOpenSettings = settingsIntent.resolveActivity(packageManager) != null
        // Read once per refresh: the zone must follow the phone.
        val clock = ports.clock()
        val date = LocalDate.now(clock)
        // Figures stay only if computed for this day, zone and goal, and are not a failure.
        val shown = home
        if (shown == null || shown.day != date || shown.zone != clock.zone ||
            shown.result == TodayResult.Failed || (emitted != null && shown.goal != emitted)
        ) {
            home = null
        }
        check = lifecycleScope.launch {
            val access = ports.access.state()
            state = access
            if (access != AccessState.Granted) {
                // A result from an earlier grant must not show under a new one.
                home = null
                return@launch
            }
            val goal = ports.goals.goal.first()
            val result = when (val read = goal) {
                is GoalRead.Read -> TodayAndStreak(ports.sessions, ports.history).of(read.goal, date, clock.zone)
                GoalRead.Failed -> TodayResult.Failed
            }
            // Write once, after the re-check: a refused read must not show "Allow access" meanwhile.
            home = if (result == TodayResult.NotAllowed || result == TodayResult.Unavailable) {
                // The permission may have been removed meanwhile: let the access screen take over.
                val again = ports.access.state()
                state = again
                // Granted yet refused: the cause is unknown, so offer a retry rather than a permission already given.
                if (again == AccessState.Granted) Home(TodayResult.Failed, date, clock.zone, goal) else null
            } else {
                Home(result, date, clock.zone, goal)
            }
        }
    }

    private class Home(val result: TodayResult, val day: LocalDate, val zone: ZoneId, val goal: GoalRead)
}
