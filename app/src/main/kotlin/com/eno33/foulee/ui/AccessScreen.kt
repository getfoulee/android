package com.eno33.foulee.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.usecase.AccessState

/** Stateless. A null [state] means the first check has not answered yet. [canOpenSettings] hides the settings button when nothing handles it. */
@Composable
fun AccessScreen(
    state: AccessState?,
    onAsk: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    canOpenSettings: Boolean,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        when (state) {
            null, AccessState.Granted ->
                // Not reached from MainActivity: it shows the home screen on Granted.
                Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                }
            AccessState.Missing -> Message(
                title = R.string.access_missing_title,
                body = listOf(R.string.access_missing_read, R.string.access_missing_why),
            ) {
                Button(onClick = onAsk) { Text(stringResource(R.string.access_allow)) }
                if (canOpenSettings) OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.access_open_settings)) }
            }
            AccessState.Unavailable -> Message(
                title = R.string.access_unavailable_title,
                body = listOf(R.string.access_unavailable_body),
            ) {
                if (canOpenSettings) Button(onClick = onOpenSettings) { Text(stringResource(R.string.access_open_settings)) }
            }
            AccessState.Failed -> Message(
                title = R.string.access_failed_title,
                body = listOf(R.string.access_failed_body),
            ) {
                Button(onClick = onRetry) { Text(stringResource(R.string.access_retry)) }
            }
        }
    }
}

@Composable
internal fun Message(@StringRes title: Int, body: List<Int>, actions: @Composable () -> Unit) {
    Column(
        modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        body.forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
        actions()
    }
}
