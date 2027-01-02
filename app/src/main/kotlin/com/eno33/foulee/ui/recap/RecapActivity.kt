package com.eno33.foulee.ui.recap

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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDate
import com.eno33.foulee.FouleeApplication
import com.eno33.foulee.adapter.healthconnect.dayPermissions
import com.eno33.foulee.domain.PeriodKind
import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.LocalDay
import com.eno33.foulee.usecase.RecapPage
import com.eno33.foulee.usecase.RecapResult
import com.eno33.foulee.usecase.localDays
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/**
 * The summary of the week in progress, opened from the home "Ta semaine" card. It reads on every resume (the grants change
 * in Health Connect, outside the app), at each new day and on a retry. System back and "Fermer" close it.
 */
class RecapActivity : ComponentActivity() {
    private val ports get() = (application as FouleeApplication).ports
    private var shown by mutableStateOf<Shown?>(null)
    private val retries = MutableStateFlow(0)
    private val settingsIntent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The minutes, the streak and the sessions are health data: keep them out of the recent-apps thumbnail.
        setRecentsScreenshotEnabled(false)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(ports.goals.goal, localDays(ports.clock), retries) { _, day, _ -> day }.collectLatest { load(it) }
            }
        }
        setContent {
            // The returned set is ignored: coming back resumes the activity, and the read decides.
            val requestDay = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
                lifecycleScope.launch { ports.asked.markAsked() }
            }
            FouleeTheme {
                val now = shown
                RecapScreen(
                    result = now?.result,
                    today = now?.day?.date ?: LocalDate.now(ports.clock()),
                    zone = now?.day?.zone ?: ports.clock().zone,
                    onClose = ::finish,
                    onRetry = { retries.value++ },
                    onAsk = { requestDay.launch(dayPermissions()) },
                    onOpenSettings = { startActivity(settingsIntent) },
                    canOpenSettings = settingsIntent.resolveActivity(packageManager) != null,
                )
            }
        }
    }

    // Cancelled by collectLatest when the day, the goal or a retry changes, so only the latest read writes the state.
    private suspend fun load(day: LocalDay) {
        // Read again, not the emitted value: after GoalRead.Failed the flow has ended and only this read lets a retry recover.
        val result = when (val read = ports.goals.goal.first()) {
            is GoalRead.Read -> RecapPage(ports.sessions, ports.history)
                .of(RecapPeriod.current(PeriodKind.Week, day.date), read.goal, day.date, day.zone)
            GoalRead.Failed -> RecapResult.Failed
        }
        shown = Shown(result, day)
    }

    private class Shown(val result: RecapResult, val day: LocalDay)
}
