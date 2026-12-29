package com.eno33.foulee.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.eno33.foulee.ui.theme.FouleeTheme

/** The padded, scrolling column every screen uses, with its heading when [title] is given. */
@Composable
internal fun ScreenColumn(
    @StringRes title: Int?,
    spacing: Dp = FouleeTheme.space.cardGap,
    gutter: Dp = FouleeTheme.space.gutter,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(gutter),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        if (title != null) {
            Text(
                stringResource(title),
                style = FouleeTheme.type.largeTitle,
                modifier = Modifier.semantics { heading() },
            )
        }
        content()
    }
}
