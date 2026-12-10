/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.fingerprint.factory

import android.os.IBinder
import android.os.RemoteException
import android.os.ServiceManager
import android.util.Log
import com.google.hardware.biometrics.fingerprint.IFingerprintExt
import java.util.function.Supplier

/**
 * Supplies the fingerprint HAL extension, cached until the HAL dies. Returns null when the Pixel
 * HAL features are off.
 */
class UdfpsFingerprintExtSupplier(private val isHalFeature: Boolean) : Supplier<IFingerprintExt?> {

    override fun get(): IFingerprintExt? {
        if (!isHalFeature) {
            Log.w(TAG, "Disable hal feature")
            return null
        }
        return getCachedExtension()
    }

    companion object : IBinder.DeathRecipient {
        private const val TAG = "UdfpsFingerprintExt"
        private const val SERVICE_NAME =
            "android.hardware.biometrics.fingerprint.IFingerprint/default"

        @Volatile private var cachedExt: IFingerprintExt? = null

        @Synchronized
        private fun getCachedExtension(): IFingerprintExt? {
            if (cachedExt == null) {
                cachedExt = fetchExtension()
                cachedExt?.asBinder()?.linkToDeath(this, 0)
            }
            return cachedExt
        }

        private fun fetchExtension(): IFingerprintExt? {
            val binder = ServiceManager.waitForDeclaredService(SERVICE_NAME)
            if (binder == null) {
                Log.e(TAG, "Unable to get fingerprint service")
                return null
            }
            return try {
                IFingerprintExt.Stub.asInterface(binder.extension)
            } catch (e: RemoteException) {
                Log.e(TAG, "IFingerprintExt.Stub.asInterface RemoteException", e)
                null
            }
        }

        override fun binderDied() {
            Log.e(TAG, "Fingerprint HAL died, clearing cached extension")
            synchronized(this) {
                cachedExt?.asBinder()?.unlinkToDeath(this, 0)
                cachedExt = null
            }
        }

        @JvmStatic
        fun resetCache() {
            synchronized(this) { cachedExt = null }
        }
    }
}
