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
import androidx.health.connect.client.permission.HealthPermission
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
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.CurrentAccess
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

    // First day of the week shown, null for the week in progress. Kept across rotation and process death.
    private val pageStart = MutableStateFlow<LocalDate?>(null)
    private val settingsIntent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
    // Asked once, not in composition: resolveActivity is a binder call.
    private val canOpenSettings by lazy { settingsIntent.resolveActivity(packageManager) != null }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pageStart.value = savedInstanceState?.takeIf { it.containsKey(PAGE_START) }?.let { LocalDate.ofEpochDay(it.getLong(PAGE_START)) }
        enableEdgeToEdge()
        // The minutes, the streak and the sessions are health data: keep them out of the recent-apps thumbnail.
        setRecentsScreenshotEnabled(false)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(ports.goals.goal, localDays(ports.clock), retries, pageStart) { _, day, _, start -> day to start }
                    .collectLatest { (day, start) -> load(day, start) }
            }
        }
        setContent {
            // The returned set is ignored: coming back resumes the activity, and the read decides.
            val requestDay = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
                lifecycleScope.launch { ports.asked.markAsked() }
            }
            val requestWhole = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {}
            FouleeTheme {
                val now = shown
                RecapScreen(
                    result = now?.result,
                    access = now?.access ?: AccessState.Granted,
                    today = now?.day?.date ?: LocalDate.now(ports.clock()),
                    zone = now?.day?.zone ?: ports.clock().zone,
                    onClose = ::finish,
                    onRetry = { retries.value++ },
                    onAsk = { requestDay.launch(dayPermissions()) },
                    onOpenSettings = { startActivity(settingsIntent) },
                    canOpenSettings = canOpenSettings,
                    onEarlier = { (shown?.result as? RecapResult.Ready)?.let { pageStart.value = it.period.earlier().first } },
                    onLater = { now?.day?.let { day -> (now.result as? RecapResult.Ready)?.period?.later(day.date)?.let { pageStart.value = it.first } } },
                    onAskWhole = { requestWhole.launch(setOf(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)) },
                )
            }
        }
    }

    // Cancelled by collectLatest when the day, the goal or a retry changes, so only the latest read writes the state.
    private suspend fun load(day: LocalDay, start: LocalDate?) {
        val currentAccess = CurrentAccess(ports.access, ports.history, ports.asked)
        val access = currentAccess.state()
        if (access != AccessState.Granted) {
            shown = Shown(null, day, access)
            return
        }
        // Read again, not the emitted value: after GoalRead.Failed the flow has ended and only this read lets a retry recover.
        val result = when (val read = ports.goals.goal.first()) {
            is GoalRead.Read -> RecapPage(ports.sessions, ports.history)
                .of(periodOf(day.date, start), read.goal, day.date, day.zone)
            GoalRead.Failed -> RecapResult.Failed
        }
        shown = if (result == RecapResult.NotAllowed || result == RecapResult.Unavailable) {
            // The permission may have been removed meanwhile: let the access screen take over, as the home does.
            val again = currentAccess.state()
            // Granted yet refused: the cause is unknown, so offer a retry rather than a permission already given.
            if (again == AccessState.Granted) Shown(RecapResult.Failed, day, again) else Shown(null, day, again)
        } else {
            Shown(result, day, AccessState.Granted)
        }
    }

    private fun periodOf(today: LocalDate, start: LocalDate?): RecapPeriod {
        val current = RecapPeriod.current(PeriodKind.Week, today)
        return if (start == null || start >= current.first) current else RecapPeriod(PeriodKind.Week, start, start.plusDays(6))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pageStart.value?.let { outState.putLong(PAGE_START, it.toEpochDay()) }
    }

    private class Shown(val result: RecapResult?, val day: LocalDay, val access: AccessState)

    private companion object {
        const val PAGE_START = "pageStart"
    }
}
