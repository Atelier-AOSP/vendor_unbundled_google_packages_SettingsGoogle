/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.face;

import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_VENDOR;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_VENDOR_BASE;

import android.content.Context;

import com.android.internal.util.FrameworkStatsLog;

public abstract class FaceUtils {
    // ??? Pixel face HAL vendor codes for the center buckets; no public names.
    public static final int[] CENTER_BUCKETS = {
        FACE_ACQUIRED_VENDOR_BASE + 108,
        FACE_ACQUIRED_VENDOR_BASE + 112,
        FACE_ACQUIRED_VENDOR_BASE + 113,
        FACE_ACQUIRED_VENDOR_BASE + 114,
        FACE_ACQUIRED_VENDOR_BASE + 118
    };

    private FaceUtils() {}

    public static void writeVendorLog(int userId, int vendorCode) {
        FrameworkStatsLog.write(
                FrameworkStatsLog.BIOMETRIC_ACQUIRED,
                FrameworkStatsLog.BIOMETRIC_ACQUIRED__MODALITY__MODALITY_FACE,
                userId,
                /* isCrypto= */ false,
                FrameworkStatsLog.BIOMETRIC_ACQUIRED__ACTION__ACTION_ENROLL,
                FrameworkStatsLog.BIOMETRIC_ACQUIRED__CLIENT__CLIENT_UNKNOWN,
                FACE_ACQUIRED_VENDOR,
                vendorCode,
                /* debug= */ false,
                /* sensorId= */ -1,
                /* sessionId= */ 0,
                FrameworkStatsLog.BIOMETRIC_ACQUIRED__SESSION_TYPE__SESSION_TYPE_UNKNOWN,
                /* isAod= */ false,
                /* isDisplayOn= */ false,
                FrameworkStatsLog.BIOMETRIC_ACQUIRED__DOCK_STATE__DOCK_STATE_UNDOCKED,
                FrameworkStatsLog.BIOMETRIC_ACQUIRED__ORIENTATION__ORIENTATION_UNKNOWN,
                FrameworkStatsLog.BIOMETRIC_ACQUIRED__FOLD_STATE__FOLD_UNKNOWN,
                /* sessionOrder= */ -1,
                FrameworkStatsLog.BIOMETRIC_ACQUIRED__WAKE_REASON__WAKE_REASON_UNKNOWN);
    }

    public static boolean isOneOfCenterBuckets(int acquired) {
        for (int bucket : CENTER_BUCKETS) {
            if (acquired == bucket) {
                return true;
            }
        }
        return false;
    }

    public static boolean isFoldable(Context context) {
        return context != null
                && context.getResources()
                                .getIntArray(com.android.internal.R.array.config_foldedDeviceStates)
                                .length
                        > 0;
    }
}
