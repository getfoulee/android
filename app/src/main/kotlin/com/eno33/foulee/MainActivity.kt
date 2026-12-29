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
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.FouleeTheme
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.TodayAndStreak
import com.eno33.foulee.usecase.TodayResult
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val ports: Ports get() = (application as FouleeApplication).ports
    private var state by mutableStateOf<AccessState?>(null)
    private var today by mutableStateOf<TodayResult?>(null)
    private var day by mutableStateOf(LocalDate.now())
    private var canOpenSettings by mutableStateOf(false)
    private val settingsIntent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Today's minutes and the streak are health data: keep them out of the recent-apps thumbnail.
        setRecentsScreenshotEnabled(false)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { refresh() }
        }
        setContent {
            // The returned set is ignored on purpose: coming back resumes the activity, and that check decides.
            val request = rememberLauncherForActivityResult(
                PermissionController.createRequestPermissionResultContract(),
            ) {}
            FouleeTheme {
                val onAsk = { request.launch(setOf(HealthPermission.getReadPermission(ExerciseSessionRecord::class))) }
                val onOpenSettings = { startActivity(settingsIntent) }
                when (val access = state) {
                    null, AccessState.Granted -> HomeScreen(today, day, ::refresh, onAsk, onOpenSettings, canOpenSettings)
                    else -> AccessScreen(access, onAsk, onOpenSettings, ::refresh, canOpenSettings)
                }
            }
        }
    }

    // Only the latest refresh may write the state.
    private var check: Job? = null

    private fun refresh() {
        check?.cancel()
        canOpenSettings = settingsIntent.resolveActivity(packageManager) != null
        check = lifecycleScope.launch {
            val access = ports.access.state()
            state = access
            if (access != AccessState.Granted) return@launch
            // Read once per refresh: the zone must follow the phone.
            val clock = ports.clock()
            val date = LocalDate.now(clock)
            val result = TodayAndStreak(ports.sessions, ports.history).of(Goal.Default, date, clock.zone)
            day = date
            today = result
            // The permission may have been removed meanwhile: let the access screen take over.
            if (result == TodayResult.NotAllowed || result == TodayResult.Unavailable) state = ports.access.state()
        }
    }
}
