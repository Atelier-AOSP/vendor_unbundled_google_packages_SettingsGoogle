/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.deviceinfo.legal;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

import com.google.android.settings.R;

/** Opens the page about getting the device's open source code. */
public class SourceCodeController extends BasePreferenceController {

    public SourceCodeController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!TextUtils.equals(preference.getKey(), mPreferenceKey)) {
            return false;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setData(Uri.parse(mContext.getString(R.string.help_url_legal_source_code)));
        mContext.startActivity(intent);
        return true;
    }
}
