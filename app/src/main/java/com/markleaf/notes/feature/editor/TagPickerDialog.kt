package com.markleaf.notes.feature.editor

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.util.TagParser

/**
 * Pick several of the tags already in use and insert them at the caret in one
 * go (#681). The list is the tags the notes carry, so there is no second list
 * to keep in step with them. Tags the note already has show ticked and can't be
 * picked again; [insertTags] would leave them out anyway.
 */
@Composable
internal fun TagPickerDialog(
    tags: List<String>,
    noteText: String,
    onInsert: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val present = remember(noteText) {
        TagParser.parseTags(noteText).mapTo(HashSet()) { TagParser.normalizeTagName(it) }
    }
    // In tap order, which is the order they are written in.
    val picked = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.insert_tags)) },
        text = {
            if (tags.isEmpty()) {
                Text(
                    text = stringResource(R.string.insert_tags_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(tags, key = { it }) { tag ->
                        val inNote = TagParser.normalizeTagName(tag) in present
                        val checked = inNote || tag in picked
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = checked,
                                    enabled = !inNote,
                                    role = Role.Checkbox,
                                    onValueChange = { on -> if (on) picked.add(tag) else picked.remove(tag) }
                                )
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null, enabled = !inNote)
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (inNote) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onInsert(picked.toList()) },
                enabled = picked.isNotEmpty()
            ) {
                Text(stringResource(R.string.insert_tags_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
