package com.eno33.foulee.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import com.eno33.foulee.R
import com.eno33.foulee.ui.ScreenColumn
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.SaveFailedNote
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.ResetFoulee
import com.eno33.foulee.usecase.ResetResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val AUTHOR = "EnO33"
private const val LICENCE = "MIT"

/**
 * Hands the page its effects: the version goes to the clipboard, a link starts an `ACTION_VIEW` intent.
 * With no app to show the address, the tap does nothing (no crash). The app opens no connection itself.
 */
@Composable
fun AboutRoute(versionName: String, reset: ResetFoulee, onReset: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val versionLabel = stringResource(R.string.about_version)
    var confirming by rememberSaveable { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var failures by remember { mutableIntStateOf(0) }
    var failure by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    // One handler: back closes the dialog first, then leaves the page.
    BackHandler { if (confirming) confirming = false else onBack() }
    AboutPage(
        versionName = versionName,
        links = appLinks(appLocale()),
        onCopyVersion = { copyToClipboard(context, versionLabel, versionName) },
        onOpenLink = { openInBrowser(context, it) },
        confirming = confirming,
        failure = failure,
        onAskReset = { confirming = true },
        onCancelReset = { confirming = false },
        onConfirmReset = {
            confirming = false
            if (!running) {
                running = true
                scope.launch {
                    val result = withContext(NonCancellable) { reset.reset() }
                    running = false
                    if (result == ResetResult.Done) onReset() else failure = ++failures
                }
            }
        },
        onBack = onBack,
    )
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    // Android 13+ shows its own confirmation, so no toast.
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun openInBrowser(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    if (intent.resolveActivity(context.packageManager) != null) context.startActivity(intent)
}

/** Stateless, as `design/screens/ReglageApropos.png` without the blocks that wait for other stories. */
@Composable
internal fun AboutPage(
    versionName: String,
    links: AppLinks,
    onCopyVersion: () -> Unit,
    onOpenLink: (String) -> Unit,
    confirming: Boolean,
    failure: Int?,
    onAskReset: () -> Unit,
    onCancelReset: () -> Unit,
    onConfirmReset: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = FouleeTheme.colors
    val space = FouleeTheme.space
    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        ScreenColumn(title = null, spacing = space.cardGap) {
            // ScreenColumn pads the top by the gutter; the rest brings the button to y = 52 of the picture.
            RoundButton(R.drawable.ic_back, stringResource(R.string.goal_back), onBack, Modifier.padding(top = space.settingsTop))
            Text(
                stringResource(R.string.about_title),
                style = FouleeTheme.type.largeTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            AboutCard(Arrangement.spacedBy(space.aboutInfoGap)) {
                val copyLabel = stringResource(R.string.about_copy_version)
                val copy by rememberUpdatedState(onCopyVersion)
                InfoRow(
                    stringResource(R.string.about_version),
                    versionName,
                    Modifier.semantics(mergeDescendants = true) { onLongClick(copyLabel) { copy(); true } }
                        .pointerInput(Unit) { detectTapGestures(onLongPress = { copy() }) },
                )
                HorizontalDivider(color = colors.divider)
                InfoRow(stringResource(R.string.about_author), AUTHOR)
                HorizontalDivider(color = colors.divider)
                InfoRow(stringResource(R.string.about_licence), LICENCE)
                Text(stringResource(R.string.about_copy_hint), style = FouleeTheme.type.footnote, color = colors.secondaryText)
            }
            AboutCard(Arrangement.spacedBy(space.tightGap)) {
                LinkRow(R.drawable.ic_shield_check, stringResource(R.string.about_privacy)) { onOpenLink(links.privacy) }
                HorizontalDivider(color = colors.divider)
                LinkRow(R.drawable.ic_help, stringResource(R.string.about_support)) { onOpenLink(links.support) }
                HorizontalDivider(color = colors.divider)
                LinkRow(R.drawable.ic_code, stringResource(R.string.about_source)) { onOpenLink(links.source) }
            }
            AboutCard(Arrangement.spacedBy(space.aboutInfoGap)) {
                ResetRow(onAskReset)
                Text(stringResource(R.string.reset_footer), style = FouleeTheme.type.footnote, color = colors.secondaryText)
            }
            SaveFailedNote(failure, R.string.reset_failed)
        }
        if (confirming) Dialog(onDismissRequest = onCancelReset) { ResetDialogBody(onCancelReset, onConfirmReset) }
    }
}

@Composable
private fun AboutCard(arrangement: Arrangement.Vertical, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(FouleeTheme.shapes.card).background(FouleeTheme.colors.card)
            .padding(FouleeTheme.space.settingsCardInset),
        verticalArrangement = arrangement,
    ) { content() }
}

@Composable
private fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.aboutRowGap), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = FouleeTheme.type.body, color = FouleeTheme.colors.ink, modifier = Modifier.weight(1f))
        Text(value, style = FouleeTheme.type.body, color = FouleeTheme.colors.secondaryText)
    }
}

@Composable
private fun LinkRow(@DrawableRes icon: Int, title: String, onClick: () -> Unit) {
    val colors = FouleeTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = FouleeTheme.space.touchTarget)
            .clickable(onClickLabel = stringResource(R.string.about_opens_in_browser), role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.aboutRowGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(FouleeTheme.space.aboutLinkIcon), tint = colors.accent)
        Text(title, style = FouleeTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_external), contentDescription = null, modifier = Modifier.size(FouleeTheme.space.externalIcon), tint = colors.secondaryText)
    }
}

@Composable
private fun ResetRow(onClick: () -> Unit) {
    val colors = FouleeTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = FouleeTheme.space.resetRowHeight).clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.resetRowGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(FouleeTheme.space.resetIconBox).clip(FouleeTheme.shapes.chip).background(colors.danger.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_reset), contentDescription = null, modifier = Modifier.size(FouleeTheme.space.aboutLinkIcon), tint = colors.danger)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.rowTextGap)) {
            Text(stringResource(R.string.reset_title), style = FouleeTheme.type.headline, color = colors.ink)
            Text(stringResource(R.string.reset_summary), style = FouleeTheme.type.footnote, color = colors.secondaryText)
        }
        Icon(painterResource(R.drawable.ic_chevron), contentDescription = null, modifier = Modifier.size(FouleeTheme.space.resetChevron), tint = colors.outline)
    }
}

/** The card of `design/screens/Reinitialiser.png`; the dialog window around it dims the page. */
@Composable
internal fun ResetDialogBody(onCancel: () -> Unit, onConfirm: () -> Unit) {
    val colors = FouleeTheme.colors
    val title = stringResource(R.string.reset_dialog_title)
    Column(
        Modifier.fillMaxWidth().clip(FouleeTheme.shapes.hero).background(colors.card).padding(FouleeTheme.space.resetDialogInset)
            .semantics { paneTitle = title },
        verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.aboutInfoGap),
    ) {
        Text(title, style = FouleeTheme.type.title2, color = colors.ink, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.reset_dialog_message), style = FouleeTheme.type.callout.copy(lineHeight = 22.sp), color = colors.secondaryText)
        Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.tightGap)) {
            DialogButton(stringResource(R.string.reset_cancel), colors.accentText, onCancel)
            DialogButton(stringResource(R.string.reset_confirm), colors.danger, onConfirm)
        }
    }
}

@Composable
private fun DialogButton(text: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = FouleeTheme.space.touchTarget).clickable(role = Role.Button, onClick = onClick).padding(horizontal = FouleeTheme.space.tightGap),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = FouleeTheme.type.callout.copy(fontWeight = FontWeight.Bold), color = color) }
}
