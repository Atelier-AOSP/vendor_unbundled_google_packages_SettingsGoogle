/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.sfps.widget

import android.os.RemoteException
import android.util.Log
import com.google.hardware.biometrics.sidefps.IFingerprintExt
import java.util.function.Supplier

/** Pauses and resumes SFPS enrollment through the fingerprint HAL extension. */
class PauseEnrollUseCase(private val fingerprintExtSupplier: Supplier<IFingerprintExt?>) {

    fun resumeEnroll() {
        val fingerprintExt = fingerprintExtSupplier.get()
        if (fingerprintExt == null) {
            Log.e(TAG, "Failed to connect to the fingerprint extension")
            return
        }
        try {
            fingerprintExt.resumeEnroll()
        } catch (e: RemoteException) {
            Log.e(TAG, "RemoteException", e)
        }
    }

    fun getPauseEnrollThreshold(): Int {
        val fingerprintExt = fingerprintExtSupplier.get()
        if (fingerprintExt == null) {
            Log.e(TAG, "Failed to connect to the fingerprint extension")
            return -1
        }
        return try {
            fingerprintExt.pauseEnrollThreshold
        } catch (e: RemoteException) {
            Log.e(TAG, "RemoteException", e)
            -1
        }
    }

    private companion object {
        const val TAG = "PauseEnrollUseCase"
    }
}
