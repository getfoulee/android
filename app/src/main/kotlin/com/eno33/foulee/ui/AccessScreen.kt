package com.eno33.foulee.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeTheme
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
                gutter = FouleeTheme.space.onboardingGutter,
            ) {
                Button(onClick = onAsk) { Text(stringResource(R.string.access_allow)) }
                if (canOpenSettings) OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.access_open_settings)) }
            }
            AccessState.Unavailable -> Message(
                title = R.string.access_unavailable_title,
                body = listOf(R.string.access_unavailable_body),
                gutter = FouleeTheme.space.onboardingGutter,
            ) {
                if (canOpenSettings) Button(onClick = onOpenSettings) { Text(stringResource(R.string.access_open_settings)) }
            }
            AccessState.Failed -> Message(
                title = R.string.access_failed_title,
                body = listOf(R.string.access_failed_body),
                gutter = FouleeTheme.space.onboardingGutter,
            ) {
                Button(onClick = onRetry) { Text(stringResource(R.string.access_retry)) }
            }
        }
    }
}

@Composable
internal fun Message(
    @StringRes title: Int,
    body: List<Int>,
    gutter: Dp = FouleeTheme.space.gutter,
    actions: @Composable () -> Unit,
) {
    ScreenColumn(title, gutter = gutter) {
        body.forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
        actions()
    }
}
