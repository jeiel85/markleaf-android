package com.markleaf.notes.feature.settings

import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.security.LockPasscodeKind
import com.markleaf.notes.core.security.LockPattern
import com.markleaf.notes.data.backup.BackupArchive
import com.markleaf.notes.data.backup.BackupCrypto
import com.markleaf.notes.data.backup.BackupManager
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.LockPasscodeAttempt
import com.markleaf.notes.feature.lock.PatternPad
import com.markleaf.notes.feature.lock.formatLockoutWait
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Settings → Sync & export → Backup (#623, D090): everything in one file, and
 * back again.
 *
 * The password lives only in memory, never in saved state, so it can't end up
 * in a saved-instance bundle. If the activity is recreated while the file
 * picker is open the password is gone; the flag that one was set survives,
 * and the backup then stops and removes the empty file rather than writing an
 * unencrypted one the person didn't ask for.
 */
@Composable
internal fun BackupSettings(anchors: SectionAnchors) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember { BackupManager(context.applicationContext) }
    val settingsRepository = remember { AppSettingsRepository(context.applicationContext) }
    val lockPasscodeSet by remember { settingsRepository.settings.map { it.lockPasscodeSet } }
        .collectAsState(initial = false)
    val lockPasscodeIsPattern by remember {
        settingsRepository.settings.map { it.lockPasscodeKind == LockPasscodeKind.PATTERN }
    }.collectAsState(initial = false)

    var askingBackupPassword by rememberSaveable { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    // Not saveable: lost with the activity, it falls back to leaving locked notes out.
    var backupIncludeLocked by remember { mutableStateOf(false) }
    var backupWantsPassword by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf<Int?>(null) }

    var restoreUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var confirmingRestore by rememberSaveable { mutableStateOf(false) }
    var askingRestorePassword by rememberSaveable { mutableStateOf(false) }
    var restorePasswordWrong by remember { mutableStateOf(false) }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupArchive.MIME_TYPE)
    ) { uri ->
        val password = backupPassword
        backupPassword = ""
        val includeLocked = backupIncludeLocked
        backupIncludeLocked = false
        val wanted = backupWantsPassword
        backupWantsPassword = false
        if (uri == null) return@rememberLauncherForActivityResult
        if (wanted && password.isEmpty()) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
            toast(context.getString(R.string.backup_lost_password))
            return@rememberLauncherForActivityResult
        }
        busy = R.string.backup_in_progress
        scope.launch {
            val result = runCatching {
                val out = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("no output stream")
                manager.backup(out, password.takeIf { it.isNotEmpty() }?.toCharArray(), includeLocked)
            }
            busy = null
            result.onSuccess { done ->
                toast(context.getString(R.string.backup_done_format, done.notes, done.attachments))
            }.onFailure { error ->
                // The screen went away (a rotation) while the backup, which
                // isn't cancellable, finished writing: the file is complete
                // and stays (Codex on #630).
                if (error is CancellationException) throw error
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                toast(context.getString(R.string.backup_failed))
            }
        }
    }

    fun runRestore(password: String?) {
        val uri = restoreUri ?: return
        busy = R.string.restore_in_progress
        scope.launch {
            val result = runCatching {
                val input = context.contentResolver.openInputStream(uri) ?: error("no input stream")
                manager.restore(input, password?.toCharArray())
            }
            busy = null
            result.onSuccess { done ->
                askingRestorePassword = false
                restoreUri = null
                toast(context.getString(R.string.restore_done_format, done.added, done.replaced, done.kept))
            }.onFailure { error ->
                when (error) {
                    is BackupManager.PasswordNeeded -> {
                        restorePasswordWrong = false
                        askingRestorePassword = true
                    }
                    is BackupCrypto.WrongPasswordOrDamaged -> {
                        if (password == null) {
                            restoreUri = null
                            toast(context.getString(R.string.restore_failed))
                        } else {
                            restorePasswordWrong = true
                            askingRestorePassword = true
                        }
                    }
                    is BackupArchive.Unreadable.Newer -> {
                        restoreUri = null
                        askingRestorePassword = false
                        toast(context.getString(R.string.restore_newer_format, error.appVersion))
                    }
                    is BackupArchive.Unreadable.NotABackup -> {
                        restoreUri = null
                        askingRestorePassword = false
                        toast(context.getString(R.string.restore_not_a_backup))
                    }
                    else -> {
                        restoreUri = null
                        askingRestorePassword = false
                        toast(context.getString(R.string.restore_failed))
                    }
                }
            }
        }
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            restoreUri = uri
            confirmingRestore = true
        }
    }

    Text(
        text = stringResource(R.string.backup_description),
        modifier = anchors.item(SettingsItem.BACKUP),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { askingBackupPassword = true },
        enabled = busy == null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.backup_create))
    }
    OutlinedButton(
        onClick = { openLauncher.launch(arrayOf("*/*")) },
        enabled = busy == null,
        modifier = anchors.item(SettingsItem.RESTORE, focusable = false).fillMaxWidth()
    ) {
        Text(stringResource(R.string.backup_restore))
    }

    if (askingBackupPassword) {
        var password by remember { mutableStateOf("") }
        var repeat by remember { mutableStateOf("") }
        var lockPasscode by remember { mutableStateOf("") }
        var lockPatternDots by remember { mutableStateOf(emptyList<Int>()) }
        var lockProblem by remember { mutableStateOf<String?>(null) }
        var checking by remember { mutableStateOf(false) }
        val mismatch = repeat.isNotEmpty() && password != repeat
        // Locked notes ride along only with a backup password and the lock's
        // own passcode: a password the person just picked proves nothing about
        // the lock (Codex on #630). With no passcode set there's no lock to prove.
        val asksForLockPasscode = lockPasscodeSet && password.isNotEmpty()
        val proceed: (Boolean) -> Unit = { includeLocked ->
            askingBackupPassword = false
            backupPassword = password
            backupWantsPassword = password.isNotEmpty()
            backupIncludeLocked = includeLocked
            createLauncher.launch(BackupManager.fileName())
        }
        AlertDialog(
            onDismissRequest = { askingBackupPassword = false },
            title = { Text(stringResource(R.string.backup_dialog_title)) },
            text = {
                // Scrolls when a tall keyboard or a large font leaves too little
                // room for the message and up to three fields; without it the
                // dialog squeezed the fields until they drew wrongly (#675).
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.backup_dialog_message), style = MaterialTheme.typography.bodyMedium)
                    PasswordField(password, { password = it }, stringResource(R.string.backup_password))
                    PasswordField(
                        repeat,
                        { repeat = it },
                        stringResource(R.string.backup_password_repeat),
                        error = if (mismatch) stringResource(R.string.backup_password_mismatch) else null
                    )
                    if (asksForLockPasscode && lockPasscodeIsPattern) {
                        // The lock is a drawn pattern (#643): draw it here the
                        // same way. A pattern too short to be one counts as none.
                        Text(
                            stringResource(R.string.locked_passcode_setting_title),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        PatternPad(
                            dots = lockPatternDots,
                            onDotsChange = { lockPatternDots = it; lockProblem = null },
                            onFinished = { dots ->
                                if (dots.size < LockPattern.MIN_DOTS) {
                                    lockPatternDots = emptyList()
                                    lockPasscode = ""
                                } else {
                                    lockPasscode = LockPattern.encode(dots)
                                }
                            },
                            modifier = Modifier
                                .widthIn(max = 200.dp)
                                .align(Alignment.CenterHorizontally),
                            isError = lockProblem != null
                        )
                        Text(
                            lockProblem ?: stringResource(R.string.backup_lock_pattern_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lockProblem != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    } else if (asksForLockPasscode) {
                        PasswordField(
                            lockPasscode,
                            { lockPasscode = it; lockProblem = null },
                            stringResource(R.string.locked_passcode_setting_title),
                            error = lockProblem,
                            supporting = stringResource(R.string.backup_lock_passcode_hint)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!asksForLockPasscode) {
                            proceed(!lockPasscodeSet && password.isNotEmpty())
                        } else if (lockPasscode.isEmpty()) {
                            proceed(false)
                        } else {
                            checking = true
                            scope.launch {
                                when (val attempt = settingsRepository.attemptLockPasscode(lockPasscode)) {
                                    LockPasscodeAttempt.Success -> proceed(true)
                                    is LockPasscodeAttempt.Wrong ->
                                        lockProblem = context.getString(
                                            if (lockPasscodeIsPattern) {
                                                R.string.locked_wrong_pattern
                                            } else {
                                                R.string.locked_wrong_passcode
                                            }
                                        )
                                    is LockPasscodeAttempt.LockedOut ->
                                        lockProblem = context.getString(
                                            R.string.locked_too_many_attempts,
                                            formatLockoutWait(attempt.retryAtMillis - System.currentTimeMillis())
                                        )
                                }
                                checking = false
                            }
                        }
                    },
                    enabled = password == repeat && !checking
                ) {
                    Text(stringResource(R.string.backup_choose_location))
                }
            },
            dismissButton = {
                TextButton(onClick = { askingBackupPassword = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (confirmingRestore) {
        AlertDialog(
            onDismissRequest = {
                confirmingRestore = false
                restoreUri = null
            },
            title = { Text(stringResource(R.string.restore_dialog_title)) },
            text = { Text(stringResource(R.string.restore_dialog_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingRestore = false
                    runRestore(password = null)
                }) {
                    Text(stringResource(R.string.restore_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmingRestore = false
                    restoreUri = null
                }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (askingRestorePassword && busy == null) {
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {
                askingRestorePassword = false
                restoreUri = null
            },
            title = { Text(stringResource(R.string.restore_password_title)) },
            text = {
                PasswordField(
                    password,
                    { password = it; restorePasswordWrong = false },
                    stringResource(R.string.restore_password),
                    error = if (restorePasswordWrong) stringResource(R.string.restore_wrong_password) else null
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        askingRestorePassword = false
                        runRestore(password)
                    },
                    enabled = password.isNotEmpty()
                ) {
                    Text(stringResource(R.string.restore_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    askingRestorePassword = false
                    restoreUri = null
                }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    busy?.let { label ->
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(Modifier.size(16.dp))
                    Text(stringResource(label))
                }
            }
        )
    }
}

@Composable
private fun PasswordField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    error: String? = null,
    supporting: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = (error ?: supporting)?.let { { Text(it) } },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}
