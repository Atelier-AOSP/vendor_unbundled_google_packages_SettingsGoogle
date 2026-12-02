/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.applications.specialaccess;

import android.content.Context;
import android.os.Build;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;
import com.android.settings.spa.SpaActivity;

import com.google.android.settings.spa.app.specialaccess.DebuggingDataAppListProvider;

/** Special app access entry for capturing bug reports without consent (userdebug, eng). */
public class DebuggingDataPreferenceController extends BasePreferenceController {

    public DebuggingDataPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return Build.IS_USERDEBUG || Build.IS_ENG ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!TextUtils.equals(preference.getKey(), mPreferenceKey)) {
            return false;
        }
        SpaActivity.startSpaActivity(
                mContext, DebuggingDataAppListProvider.INSTANCE.getAppListRoute());
        return true;
    }
}
