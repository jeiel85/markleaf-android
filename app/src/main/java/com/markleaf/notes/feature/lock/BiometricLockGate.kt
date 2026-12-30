package com.markleaf.notes.feature.lock

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.markleaf.notes.R

/**
 * Whether the user has authenticated in this activity.
 *
 * Input: set to true by [BiometricLockGate]. Output: read by it to show content.
 *
 * A ViewModel because its lifetime is the one wanted: it survives a rotation or
 * `recreate()`, and ends with the activity or the process. Saved instance state
 * outlives the process, so it must not hold this.
 */
internal class AppLockSession : ViewModel() {
    var unlocked by mutableStateOf(false)
}

/**
 * Gates the wrapped [content] behind a [BiometricPrompt] when [enabled] is true.
 *
 * Why this is local-first safe: BiometricPrompt is part of AOSP / androidx and runs
 * entirely on-device. We never read the credential itself — only an authenticated /
 * not-authenticated signal. Notes remain in the same Room DB; lock only hides the UI.
 */
@Composable
fun BiometricLockGate(
    enabled: Boolean,
    check: (Context) -> AppLockCheck = Context::appLockCheck,
    content: @Composable () -> Unit
) {
    val session = viewModel { AppLockSession() }
    if (!enabled) {
        // The session outlives this branch, so an earlier unlock would still count
        // when the lock is turned back on.
        SideEffect { session.unlocked = false }
        content()
        return
    }

    val context = LocalContext.current
    val activity = context.findFragmentActivity()
    var lastError by remember { mutableStateOf<String?>(null) }

    if (session.unlocked) {
        content()
        return
    }

    val promptTitle = stringResource(R.string.biometric_lock_prompt_title)
    val promptSubtitle = stringResource(R.string.biometric_lock_prompt_subtitle)
    val cancelLabel = stringResource(R.string.biometric_lock_cancel)
    val unavailableMessage = stringResource(R.string.biometric_lock_unavailable)

    // Checked on every attempt, because the sensor can come back between two.
    fun authenticate() {
        val required = check(context)
        if (required == AppLockCheck.NOT_POSSIBLE) {
            // Hardware/enrollment missing — fail open rather than locking the user out
            // forever. The settings screen explains how to re-enable.
            lastError = unavailableMessage
            session.unlocked = true
        } else if (activity != null) {
            showPrompt(
                activity = activity,
                title = promptTitle,
                subtitle = promptSubtitle,
                cancelLabel = cancelLabel,
                allowDeviceCredential = required == AppLockCheck.BIOMETRIC_OR_DEVICE_CREDENTIAL,
                onSuccess = { session.unlocked = true },
                onError = { msg -> lastError = msg }
            )
        }
    }

    LaunchedEffect(activity) { authenticate() }

    LockScaffold(
        message = lastError ?: stringResource(R.string.biometric_lock_locked_message),
        onRetry = { authenticate() }
    )
}

@Composable
private fun LockScaffold(message: String, onRetry: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                Button(onClick = onRetry) {
                    Text(stringResource(R.string.biometric_lock_retry))
                }
            }
        }
    }
}

private fun showPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    cancelLabel: String,
    allowDeviceCredential: Boolean,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val executor = androidx.core.content.ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString.toString())
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .apply {
            if (allowDeviceCredential) {
                // The system supplies its own way out here; setting ours as well throws.
                setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                setNegativeButtonText(cancelLabel)
                setAllowedAuthenticators(BIOMETRIC)
            }
        }
        .build()
    prompt.authenticate(info)
}

private const val BIOMETRIC =
    BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.BIOMETRIC_STRONG

private fun Context.biometricStatus(): Int = BiometricManager.from(this).canAuthenticate(BIOMETRIC)

fun Context.canUseBiometric(): Boolean = biometricStatus() == BiometricManager.BIOMETRIC_SUCCESS

/** What the app lock can ask for right now. */
enum class AppLockCheck { BIOMETRIC, BIOMETRIC_OR_DEVICE_CREDENTIAL, NOT_POSSIBLE }

/** Whether an enabled app lock asks for anything on this device right now. */
fun Context.canEnforceAppLock(): Boolean = appLockCheck() != AppLockCheck.NOT_POSSIBLE

private fun Context.appLockCheck(): AppLockCheck = appLockCheck(
    status = biometricStatus(),
    hasFingerprintSensor = packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT),
    deviceSecure = getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
)

/**
 * Decides what the app lock asks for.
 *
 * Input: the `canAuthenticate` result, whether the device was built with a
 * fingerprint sensor, and whether it has a screen lock.
 * Output: the check to run.
 *
 * Only a device with nothing to authenticate with is let through. A sensor that
 * is enrolled but not answering may stay that way, so the lock then also accepts
 * the device's own screen lock instead of either opening or locking for good.
 *
 * The sensor is asked about separately because Android 8 reports one that is not
 * answering as missing hardware. Android 9 reports "nothing enrolled" as an unknown
 * status, so there the screen lock is asked for as well.
 */
internal fun appLockCheck(
    status: Int,
    hasFingerprintSensor: Boolean,
    deviceSecure: Boolean
): AppLockCheck = when {
    status == BiometricManager.BIOMETRIC_SUCCESS -> AppLockCheck.BIOMETRIC
    (status == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE && !hasFingerprintSensor) ||
        status == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ||
        !deviceSecure -> AppLockCheck.NOT_POSSIBLE
    else -> AppLockCheck.BIOMETRIC_OR_DEVICE_CREDENTIAL
}

internal tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is android.content.ContextWrapper -> this.baseContext.findFragmentActivity()
    else -> null
}
