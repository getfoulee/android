package com.eno33.foulee.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.eno33.foulee.ui.theme.FouleeTheme

/** Small capitals heading above a section. Capitalising is idempotent, so a caller may pass either case. */
@Composable
fun SectionEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = FouleeTheme.type.eyebrow,
        color = FouleeTheme.colors.secondaryText,
        modifier = modifier.semantics { heading() },
    )
}
