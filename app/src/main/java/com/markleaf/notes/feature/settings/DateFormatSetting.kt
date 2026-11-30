package com.markleaf.notes.feature.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.data.settings.DateInsertStyle
import com.markleaf.notes.feature.editor.formatCustom
import com.markleaf.notes.feature.editor.formatInsertedDate
import java.time.LocalDateTime

/**
 * The moment the Date format examples are written for. A screenshot test pins
 * it, so the Settings golden doesn't change every day.
 */
internal val LocalDateExampleClock = staticCompositionLocalOf<() -> LocalDateTime> { { LocalDateTime.now() } }

/**
 * Settings → Editor → Date format (#617), and the notes list's date format
 * in Settings → Notes (#631). Each preset is shown as what it would write
 * right now, which says more than a name for it would, and needs no
 * translation; only "Custom" has a label.
 *
 * With [relativeExample], a first choice — null as [style] — stands for the
 * list's short "Today 14:05" form, shown by that example.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DateFormatSetting(
    style: DateInsertStyle?,
    pattern: String,
    titleModifier: Modifier,
    onStyleChange: (DateInsertStyle?) -> Unit,
    onPatternChange: (String) -> Unit,
    label: String = stringResource(R.string.date_format_label),
    description: String = stringResource(R.string.date_format_description),
    relativeExample: ((LocalDateTime) -> String)? = null
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(context)
    // Fixed for the life of the page, so the examples don't tick under the finger.
    val clock = LocalDateExampleClock.current
    val now = remember(clock) { clock() }
    var draft by rememberSaveable { mutableStateOf(pattern) }

    Text(
        text = label,
        modifier = titleModifier,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val options: List<DateInsertStyle?> =
            (if (relativeExample != null) listOf(null) else emptyList()) + DateInsertStyle.entries
        options.forEach { option ->
            val optionLabel = when (option) {
                null -> relativeExample!!(now)
                DateInsertStyle.CUSTOM -> stringResource(R.string.date_format_custom)
                else -> formatInsertedDate(now, option, "", locale, is24Hour)
            }
            if (option == style) {
                Button(onClick = {}) { Text(optionLabel) }
            } else {
                OutlinedButton(onClick = { onStyleChange(option) }) { Text(optionLabel) }
            }
        }
    }
    if (style == DateInsertStyle.CUSTOM) {
        Spacer(Modifier.height(8.dp))
        val example = formatCustom(now, draft, locale)
        OutlinedTextField(
            value = draft,
            onValueChange = { typed ->
                draft = typed
                onPatternChange(typed)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.date_format_pattern)) },
            placeholder = { Text("MMMM d, yyyy, EEEE, HH:mm") },
            singleLine = true,
            isError = draft.isNotBlank() && example == null,
            supportingText = {
                Text(
                    when {
                        draft.isBlank() -> stringResource(R.string.date_format_pattern_help)
                        example == null -> stringResource(R.string.date_format_pattern_invalid)
                        else -> stringResource(R.string.date_format_pattern_example, example)
                    }
                )
            }
        )
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
