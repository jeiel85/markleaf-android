package com.markleaf.notes.feature.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.repository.LocalTagRepository
import com.markleaf.notes.feature.notes.PINNED_GROUP
import com.markleaf.notes.feature.notes.TAG_GROUPS_OPEN_ALL
import com.markleaf.notes.feature.notes.TAG_GROUPS_OPEN_NONE
import com.markleaf.notes.feature.notes.UNTAGGED_GROUP
import com.markleaf.notes.feature.notes.tagGroupKey
import com.markleaf.notes.util.TagParser

/**
 * Settings → Notes → the two choices under "Group notes by tag" (#632): which
 * groups are open when the list opens, and the order of the tag groups.
 *
 * Pinned and Untagged always come first and aren't in the order list. The
 * order lists the top-level tags in use: those the reader placed, in their
 * order, then the rest alphabetically — the order the list itself uses. A
 * move saves the whole list shown, so it stays put as tags come and go.
 */
@Composable
internal fun TagGroupsSetting(
    open: String,
    order: List<String>,
    db: AppDatabase,
    onOpenChange: (String) -> Unit,
    onOrderChange: (List<String>) -> Unit
) {
    val tagRepository = remember(db) { LocalTagRepository(db) }
    val tags by tagRepository.observeVisibleTags().collectAsState(initial = emptyList())
    // Normalized top-level tag → the way it is spelled.
    val topLevel = remember(tags) {
        val map = LinkedHashMap<String, String>()
        for (tag in tags) {
            val top = tag.name.substringBefore('/')
            if (top.isNotEmpty()) map.getOrPut(TagParser.normalizeTagName(top)) { top }
        }
        map
    }
    val rank = order.withIndex().associate { (i, name) -> name to i }
    val ordered = topLevel.keys.sortedWith(compareBy<String> { rank[it] ?: Int.MAX_VALUE }.thenBy { it })
    var picking by rememberSaveable { mutableStateOf(false) }

    val allGroups = stringResource(R.string.tag_groups_open_all)
    val noGroups = stringResource(R.string.tag_groups_open_none)
    val pinned = stringResource(R.string.section_pinned)
    val untagged = stringResource(R.string.tag_group_untagged)
    fun label(choice: String): String = when (choice) {
        TAG_GROUPS_OPEN_ALL -> allGroups
        TAG_GROUPS_OPEN_NONE -> noGroups
        PINNED_GROUP -> pinned
        UNTAGGED_GROUP -> untagged
        else -> choice.removePrefix("#").let { "#" + (topLevel[it] ?: it) }
    }

    Text(
        text = stringResource(R.string.tag_groups_open),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = { picking = true }) { Text(label(open)) }
    Spacer(Modifier.height(12.dp))

    Text(
        text = stringResource(R.string.tag_groups_order),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(
            if (ordered.isEmpty()) R.string.tag_groups_order_empty else R.string.tag_groups_order_description
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    ordered.forEachIndexed { index, key ->
        val name = "#" + topLevel.getValue(key)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1
            )
            IconButton(onClick = { onOrderChange(ordered.swapped(index, index - 1)) }, enabled = index > 0) {
                Icon(
                    Icons.Filled.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.row_formatting_actions_move_up, name)
                )
            }
            IconButton(
                onClick = { onOrderChange(ordered.swapped(index, index + 1)) },
                enabled = index < ordered.lastIndex
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.row_formatting_actions_move_down, name)
                )
            }
        }
    }

    if (picking) {
        val choices = listOf(TAG_GROUPS_OPEN_ALL, TAG_GROUPS_OPEN_NONE, PINNED_GROUP, UNTAGGED_GROUP) +
            ordered.map(::tagGroupKey)
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(stringResource(R.string.tag_groups_open)) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(choices, key = { it }) { choice ->
                        TextButton(onClick = {
                            onOpenChange(choice)
                            picking = false
                        }) { Text(label(choice)) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { picking = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

private fun <T> List<T>.swapped(a: Int, b: Int): List<T> =
    toMutableList().also { list -> list[a] = list[b].also { list[b] = list[a] } }
