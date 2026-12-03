package com.markleaf.notes.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.security.LockPasscodeKind
import com.markleaf.notes.core.security.LockPattern
import com.markleaf.notes.feature.lock.PatternPad

/**
 * The "Locked notes" passcode control (#155): set, change, or remove the passcode
 * that gates the Locked space. This is a UI-visibility gate — the description says
 * so plainly rather than implying encryption at rest.
 */
@Composable
internal fun LockedNotesPasscodeSetting(
    passcodeSet: Boolean,
    passcodeKind: LockPasscodeKind,
    onSetPasscode: (String, LockPasscodeKind) -> Unit,
    onRemovePasscode: () -> Unit,
    titleModifier: Modifier = Modifier
) {
    var showSetDialog by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.locked_passcode_setting_title),
            modifier = titleModifier,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.locked_passcode_setting_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
        Spacer(Modifier.height(8.dp))
        if (passcodeSet) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showSetDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.locked_passcode_change))
                }
                OutlinedButton(
                    onClick = { showRemoveConfirm = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.locked_passcode_remove))
                }
            }
        } else {
            OutlinedButton(
                onClick = { showSetDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.locked_passcode_set))
            }
        }
    }

    if (showSetDialog) {
        SetPasscodeDialog(
            initialKind = passcodeKind,
            onDismiss = { showSetDialog = false },
            onConfirm = { passcode, kind ->
                showSetDialog = false
                onSetPasscode(passcode, kind)
            }
        )
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text(stringResource(R.string.locked_passcode_remove_confirm_title)) },
            text = { Text(stringResource(R.string.locked_passcode_remove_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveConfirm = false
                    onRemovePasscode()
                }) {
                    Text(stringResource(R.string.locked_passcode_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

/**
 * Sets the passcode, typed or drawn (#643). A pattern is drawn twice, like a
 * typed passcode is entered twice, and saved as soon as the second one matches.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetPasscodeDialog(
    initialKind: LockPasscodeKind,
    onDismiss: () -> Unit,
    onConfirm: (String, LockPasscodeKind) -> Unit
) {
    var kind by remember { mutableStateOf(initialKind) }
    var newPasscode by remember { mutableStateOf("") }
    var confirmPasscode by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    // Pattern mode: the dots on the pad now, and the first drawing once it has
    // been accepted and waits for the second.
    var patternDots by remember { mutableStateOf(emptyList<Int>()) }
    var firstPattern by remember { mutableStateOf<List<Int>?>(null) }

    fun chooseKind(chosen: LockPasscodeKind) {
        if (chosen == kind) return
        kind = chosen
        error = null
        patternDots = emptyList()
        firstPattern = null
    }

    fun onPatternFinished(dots: List<Int>) {
        val first = firstPattern
        when {
            !LockPattern.isValid(dots) -> {
                error = R.string.locked_pattern_too_short
                patternDots = emptyList()
            }
            first == null -> {
                firstPattern = dots
                error = null
                patternDots = emptyList()
            }
            first == dots -> onConfirm(LockPattern.encode(dots), LockPasscodeKind.PATTERN)
            else -> {
                error = R.string.locked_pattern_mismatch
                firstPattern = null
                patternDots = emptyList()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.locked_passcode_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == LockPasscodeKind.PASSWORD,
                        onClick = { chooseKind(LockPasscodeKind.PASSWORD) },
                        label = { Text(stringResource(R.string.locked_passcode_kind_password)) }
                    )
                    FilterChip(
                        selected = kind == LockPasscodeKind.PATTERN,
                        onClick = { chooseKind(LockPasscodeKind.PATTERN) },
                        label = { Text(stringResource(R.string.locked_passcode_kind_pattern)) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (kind == LockPasscodeKind.PATTERN) {
                    Text(
                        text = when {
                            error == R.string.locked_pattern_too_short ->
                                stringResource(R.string.locked_pattern_too_short, LockPattern.MIN_DOTS)
                            error != null -> stringResource(R.string.locked_pattern_mismatch)
                            firstPattern == null ->
                                stringResource(R.string.locked_pattern_draw, LockPattern.MIN_DOTS)
                            else -> stringResource(R.string.locked_pattern_draw_again)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (error != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    PatternPad(
                        dots = patternDots,
                        onDotsChange = { patternDots = it },
                        onFinished = { onPatternFinished(it) },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        isError = error != null
                    )
                } else {
                    OutlinedTextField(
                        value = newPasscode,
                        onValueChange = { newPasscode = it; error = null },
                        label = { Text(stringResource(R.string.locked_passcode_new_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPasscode,
                        onValueChange = { confirmPasscode = it; error = null },
                        label = { Text(stringResource(R.string.locked_passcode_confirm_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = error != null,
                        supportingText = error?.let { { Text(stringResource(it)) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            // A pattern is saved by drawing it the second time; there is
            // nothing to press.
            if (kind == LockPasscodeKind.PASSWORD) {
                TextButton(onClick = {
                    when {
                        newPasscode.length < MIN_PASSCODE_LENGTH ->
                            error = R.string.locked_passcode_too_short
                        newPasscode != confirmPasscode ->
                            error = R.string.locked_passcode_mismatch
                        else -> onConfirm(newPasscode, LockPasscodeKind.PASSWORD)
                    }
                }) {
                    Text(stringResource(R.string.locked_passcode_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private const val MIN_PASSCODE_LENGTH = 4
