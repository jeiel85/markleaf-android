package com.markleaf.notes.feature.lock

import androidx.biometric.BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE
import androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED
import androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
import androidx.biometric.BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED
import androidx.biometric.BiometricManager.BIOMETRIC_STATUS_UNKNOWN
import androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLockCheckTest {
    @Test
    fun aWorkingSensorIsAskedAlone() {
        assertEquals(AppLockCheck.BIOMETRIC, appLockCheck(BIOMETRIC_SUCCESS, deviceSecure = true))
    }

    @Test
    fun aSensorThatDoesNotAnswerFallsBackToTheScreenLock() {
        listOf(
            BIOMETRIC_ERROR_HW_UNAVAILABLE,
            BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED,
            BIOMETRIC_STATUS_UNKNOWN
        ).forEach { status ->
            assertEquals(
                "status $status",
                AppLockCheck.BIOMETRIC_OR_DEVICE_CREDENTIAL,
                appLockCheck(status, deviceSecure = true)
            )
        }
    }

    @Test
    fun aDeviceWithNothingToAskForIsLetThrough() {
        listOf(BIOMETRIC_ERROR_NO_HARDWARE, BIOMETRIC_ERROR_NONE_ENROLLED).forEach { status ->
            assertEquals("status $status", AppLockCheck.NOT_POSSIBLE, appLockCheck(status, deviceSecure = true))
        }
        assertEquals(
            AppLockCheck.NOT_POSSIBLE,
            appLockCheck(BIOMETRIC_ERROR_HW_UNAVAILABLE, deviceSecure = false)
        )
    }
}
