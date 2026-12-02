/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import com.android.settings.R;

import com.google.android.settings.experiments.PhenotypeProxy;

public class ContextualTimeoutPreferenceReceiver extends BroadcastReceiver {

    private static final String ACTION_CONTEXTUAL_TIMEOUT_UPDATE =
            "com.google.android.settings.intelligence.action.CONTEXTUAL_TIMEOUT_UPDATE";
    private static final String FLAG_CONTEXTUAL_TIMEOUT_ENABLED = "ContextualTimeout__is_enabled";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!TextUtils.equals(ACTION_CONTEXTUAL_TIMEOUT_UPDATE, intent.getAction())) {
            return;
        }
        if (PhenotypeProxy.getBooleanFlagByPackageAndKey(
                context,
                context.getString(R.string.config_settingsintelligence_package_name),
                FLAG_CONTEXTUAL_TIMEOUT_ENABLED,
                false)) {
            ContextualTimeoutPreferenceController.phenotypeEnable(context);
        } else {
            ContextualTimeoutPreferenceController.phenotypeRollback(context);
        }
    }
}
