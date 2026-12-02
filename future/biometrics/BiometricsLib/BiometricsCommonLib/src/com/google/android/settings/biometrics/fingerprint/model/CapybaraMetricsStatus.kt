/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.fingerprint.model

enum class CapybaraMetricsStatus(val value: Int) {
    NOT_SUPPORTED(0),
    UNSET(1),
    NO_SCREEN_PROTECTOR(2),
    HAS_SCREEN_PROTECTOR(3),
}
