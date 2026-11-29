package com.markleaf.notes.feature.editor

import android.text.format.DateFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.markleaf.notes.R
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * Pick a date (#617): a date picker, then — when the date format writes a
 * time — a time picker. Any past or future date; the weekday in the inserted
 * text comes from the formatter, so it always matches the date.
 *
 * The date picker speaks UTC midnight, so the chosen day is read back in UTC;
 * reading it in the device's zone would give the day before west of Greenwich.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateTimePickDialog(
    withTime: Boolean,
    onDismiss: () -> Unit,
    onPick: (LocalDateTime) -> Unit
) {
    val now = LocalDateTime.now()
    // Survives rotation between the two steps.
    var pickedDateEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val pickedDate = pickedDateEpochDay?.let(LocalDate::ofEpochDay)

    if (pickedDate == null) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = now.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    enabled = dateState.selectedDateMillis != null,
                    onClick = {
                        val millis = dateState.selectedDateMillis ?: return@TextButton
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        if (withTime) {
                            pickedDateEpochDay = date.toEpochDay()
                        } else {
                            onPick(date.atStartOfDay())
                        }
                    }
                ) {
                    Text(stringResource(if (withTime) R.string.pick_date_next else R.string.pick_date_insert))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = dateState)
        }
    } else {
        val timeState = rememberTimePickerState(
            initialHour = now.hour,
            initialMinute = now.minute,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current)
        )
        AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = { onPick(pickedDate.atTime(LocalTime.of(timeState.hour, timeState.minute))) }) {
                    Text(stringResource(R.string.pick_date_insert))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state = timeState) }
        )
    }
}
