package com.eno33.foulee.ui.settings

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.health.connect.client.HealthConnectClient
import com.eno33.foulee.R
import com.eno33.foulee.ui.ScreenColumn
import com.eno33.foulee.ui.components.Notice
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.theme.FouleeTheme

/** Hands the page its effect: the pill starts the Health Connect settings, and is hidden when nothing handles them. */
@Composable
fun AccessRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val canOpen = remember(context) { healthConnectSettings().resolveActivity(context.packageManager) != null }
    BackHandler(onBack = onBack)
    AccessPage(canOpenHealthConnect = canOpen, onOpenHealthConnect = { openHealthConnect(context) }, onBack = onBack)
}

private fun healthConnectSettings() = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

private fun openHealthConnect(context: Context) {
    val intent = healthConnectSettings()
    if (intent.resolveActivity(context.packageManager) != null) context.startActivity(intent)
}

/** Stateless, as `design/screens/ReglageAutorisations.png` without the notifications and position cards (M6, M8, M9). */
@Composable
internal fun AccessPage(canOpenHealthConnect: Boolean, onOpenHealthConnect: () -> Unit, onBack: () -> Unit) {
    val space = FouleeTheme.space
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        ScreenColumn(title = null, spacing = space.cardGap) {
            // ScreenColumn pads the top by the gutter; the rest brings the button to y = 52 of the picture.
            RoundButton(R.drawable.ic_back, stringResource(R.string.goal_back), onBack, Modifier.padding(top = space.settingsTop))
            Text(
                stringResource(R.string.access_title),
                style = FouleeTheme.type.largeTitle,
                color = FouleeTheme.colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Notice(
                icon = R.drawable.ic_heart_outline,
                tint = FouleeTheme.colors.danger,
                text = stringResource(R.string.access_page_health_line),
                actionLabel = if (canOpenHealthConnect) stringResource(R.string.access_open) else null,
                onAction = onOpenHealthConnect,
            )
        }
    }
}
