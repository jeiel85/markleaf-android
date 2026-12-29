package com.markleaf.notes.ui.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable

/**
 * The name of an icon-only button, shown while it is long-pressed or hovered
 * (#786), as the editor's formatting bar already does (D043). [label] is the
 * button's content description, so the tooltip says what TalkBack says.
 *
 * Not for a button whose long press already does something of its own, such
 * as the editor's Preview / Edit toggle, which locks the view mode (#200).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconTooltip(label: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
        content = content
    )
}
