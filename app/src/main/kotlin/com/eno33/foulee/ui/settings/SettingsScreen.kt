package com.eno33.foulee.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.eno33.foulee.R
import com.eno33.foulee.ui.ScreenColumn
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.components.SettingsRow
import com.eno33.foulee.ui.theme.FouleeTheme

/** Stateless, as `design/screens/Reglages.png`. [aboutSummary] is "Version <name>"; [goalsSummary] is null while the goal is unread or could not be read, [accessSummary] while the grants are unknown, unavailable or unreadable; [displaySummary] is the theme label, null while it is unread or could not be read. */
@Composable
fun SettingsScreen(
    goalsSummary: String?,
    accessSummary: String?,
    displaySummary: String?,
    aboutSummary: String,
    onOpenGoals: () -> Unit,
    onOpenDisplay: () -> Unit,
    onOpenAccess: () -> Unit,
    onOpenAbout: () -> Unit,
    onClose: () -> Unit,
) {
    val space = FouleeTheme.space
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        ScreenColumn(title = null, spacing = space.cardGap) {
            // ScreenColumn pads the top by the gutter; the rest brings the eyebrow to y = 52 of the picture.
            Row(Modifier.fillMaxWidth().padding(top = space.welcomeTop - space.gutter), horizontalArrangement = Arrangement.spacedBy(space.eyebrowGap), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_name).uppercase(), style = FouleeTheme.type.eyebrow, color = FouleeTheme.colors.secondaryText)
                    Text(
                        stringResource(R.string.settings_title),
                        style = FouleeTheme.type.largeTitle,
                        color = FouleeTheme.colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                RoundButton(R.drawable.ic_close, stringResource(R.string.settings_close), onClose)
            }
            SettingsCard {
                SettingsRow(R.drawable.ic_goal, FouleeTheme.colors.success, stringResource(R.string.goals_title), goalsSummary, onOpenGoals)
            }
            SettingsCard {
                Column(verticalArrangement = Arrangement.spacedBy(space.settingsCardGap)) {
                    SettingsRow(R.drawable.ic_display, FouleeTheme.colors.displayTint, stringResource(R.string.display_title), displaySummary, onOpenDisplay)
                    HorizontalDivider(color = FouleeTheme.colors.divider)
                    SettingsRow(R.drawable.ic_shield_check, FouleeTheme.colors.accessTint, stringResource(R.string.access_title), accessSummary, onOpenAccess)
                }
            }
            SettingsCard {
                SettingsRow(R.drawable.ic_info, FouleeTheme.colors.aboutTint, stringResource(R.string.about_title), aboutSummary, onOpenAbout)
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().clip(FouleeTheme.shapes.card).background(FouleeTheme.colors.card).padding(FouleeTheme.space.settingsCardInset),
    content = content,
)
