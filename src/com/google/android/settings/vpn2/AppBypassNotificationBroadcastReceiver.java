/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Handles accept and dismiss actions on VPN bypass suggestion notifications. */
public class AppBypassNotificationBroadcastReceiver extends BroadcastReceiver {
    private static final String ACTION_ACCEPT =
            "com.google.android.settings.action.VPN_SUGGESTION_NOTIFICATION_ACCEPT";
    private static final String ACTION_DISMISS =
            "com.google.android.settings.action.VPN_SUGGESTION_NOTIFICATION_DISMISS";
    private static final String EXTRA_CARRIER_APP_LIST =
            "com.google.android.wildlife.extra.CARRIER_APP_LIST";

    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationManager notificationManager =
                context.getSystemService(NotificationManager.class);
        if (TextUtils.equals(ACTION_ACCEPT, intent.getAction())) {
            List<String> carrierApps = intent.getStringArrayListExtra(EXTRA_CARRIER_APP_LIST);
            List<String> updatedExclusionList = new ArrayList<>();
            if (carrierApps != null && !carrierApps.isEmpty()) {
                Set<String> merged = new HashSet<>();
                merged.addAll(AppBypassUtils.getAppExclusionList(context));
                merged.addAll(carrierApps);
                updatedExclusionList.addAll(merged.stream().toList());
                AppBypassUtils.setAppExclusionList(context, updatedExclusionList);
                AppBypassSharedPreferenceUtils.removeFromSuggestedBypassList(context, carrierApps);
            }
            notificationManager.cancel(
                    AppBypassNotifier.NOTIFICATION_TAG, AppBypassNotifier.NOTIFICATION_ID);
            return;
        }
        if (TextUtils.equals(ACTION_DISMISS, intent.getAction())) {
            notificationManager.cancel(
                    AppBypassNotifier.NOTIFICATION_TAG, AppBypassNotifier.NOTIFICATION_ID);
        }
    }
}
