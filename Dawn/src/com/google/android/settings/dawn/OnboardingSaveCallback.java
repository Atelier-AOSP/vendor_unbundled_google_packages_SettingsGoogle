/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

public interface OnboardingSaveCallback {
    void onError(Exception e);

    void onSaveComplete();
}
