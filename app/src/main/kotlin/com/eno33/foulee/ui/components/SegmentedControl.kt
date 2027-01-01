package com.eno33.foulee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.theme.FouleeTheme

/**
 * Segmented control of `design/html/ReglageAffichage.html`: a quiet track with one white thumb under [selected].
 * Each option is a radio button of a group named [label], at least 48 dp high, growing with the text.
 */
@Composable
fun SegmentedControl(options: List<String>, selected: Int, onSelect: (Int) -> Unit, label: String, modifier: Modifier = Modifier) {
    val colors = FouleeTheme.colors
    Row(
        modifier.fillMaxWidth().clip(FouleeTheme.shapes.full).background(colors.quietControl).padding(4.dp)
            .selectableGroup().semantics { contentDescription = label },
    ) {
        options.forEachIndexed { index, option ->
            val on = index == selected
            Box(
                Modifier.weight(1f).heightIn(min = FouleeTheme.space.touchTarget).clip(FouleeTheme.shapes.full)
                    .background(if (on) colors.card else colors.quietControl)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(index) })
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    style = FouleeTheme.type.subheadline,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
