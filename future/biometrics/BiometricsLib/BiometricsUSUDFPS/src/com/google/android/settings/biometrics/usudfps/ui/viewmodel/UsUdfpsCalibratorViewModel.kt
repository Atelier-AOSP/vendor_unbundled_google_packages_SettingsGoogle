/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.usudfps.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.android.settings.biometrics.fingerprint.feature.UdfpsEnrollCalibratorImpl
import com.google.android.settings.biometrics.fingerprint.ui.model.EnrollmentRequest
import java.util.UUID

abstract class UsUdfpsCalibratorViewModel : ViewModel() {
    abstract val calibrator: UdfpsEnrollCalibratorImpl?
    abstract val calibratorUuid: UUID?
}

class UsUdfpsCalibratorViewModelImpl(
    override val calibrator: UdfpsEnrollCalibratorImpl?,
    private val request: EnrollmentRequest,
) : UsUdfpsCalibratorViewModel() {

    init {
        if (calibrator != null) {
            request.calibratorUuid = calibrator.uuid
        }
    }

    override val calibratorUuid: UUID?
        get() = request.calibratorUuid
}
