package com.eno33.foulee

import android.content.Context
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
import com.eno33.foulee.adapter.healthconnect.healthConnectAccessCheck
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.FouleeTheme
import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.AccessState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val accessCheck: AccessCheck by lazy { accessCheckFactory(this) }
    private var state by mutableStateOf<AccessState?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { state = accessCheck.state() }
        }
        setContent {
            // The returned set is ignored on purpose: only a fresh check decides.
            val request = rememberLauncherForActivityResult(
                PermissionController.createRequestPermissionResultContract(),
            ) { refresh() }
            FouleeTheme {
                AccessScreen(
                    state = state,
                    onAsk = { request.launch(setOf(HealthPermission.getReadPermission(ExerciseSessionRecord::class))) },
                    onOpenSettings = { startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)) },
                    onRetry = ::refresh,
                )
            }
        }
    }

    private fun refresh() {
        lifecycleScope.launch { state = accessCheck.state() }
    }

    internal companion object {
        /** Replaced by tests. */
        var accessCheckFactory: (Context) -> AccessCheck = ::healthConnectAccessCheck
    }
}
