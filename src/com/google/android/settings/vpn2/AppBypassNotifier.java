/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import com.google.android.settings.R;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Posts carrier app VPN bypass suggestion notifications. */
final class AppBypassNotifier {
    private static final String CHANNEL_ID = "vpn_bypass_notification_channel";
    private static final String CHANNEL_NAME = "channel_name_vpn";
    static final String NOTIFICATION_TAG = "VPN_BYPASS_SUGGESTION";
    static final int NOTIFICATION_ID = 1;
    static final String EXTRA_SHOW_BYPASS_SUGGESTION = "show_bypass_suggestion";

    private final Context mContext;
    private final NotificationManager mNotificationManager;

    AppBypassNotifier(Context context) {
        mContext = context;
        mNotificationManager = context.getSystemService(NotificationManager.class);
        if (mNotificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            mNotificationManager.createNotificationChannel(
                    new NotificationChannel(
                            CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH));
        }
    }

    void sendVpnBypassSuggestionNotification(List<String> carrierApps) {
        List<String> existingApps =
                carrierApps.stream()
                        .filter(pkg -> PackageUtils.isExistApp(mContext, pkg))
                        .collect(Collectors.toCollection(ArrayList::new));
        if (existingApps.size() == 0) {
            return;
        }
        Intent intent =
                new Intent(mContext, AppBypassActivity.class)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        .putExtra(EXTRA_SHOW_BYPASS_SUGGESTION, true);
        PendingIntent contentIntent =
                PendingIntent.getActivity(mContext, 0, intent, PendingIntent.FLAG_MUTABLE);
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(mContext, CHANNEL_ID)
                        .setContentTitle(mContext.getString(R.string.vpn_exclude_ntf_title))
                        .setContentText(mContext.getString(R.string.vpn_exclude_ntf_content))
                        .setContentIntent(contentIntent)
                        .setSmallIcon(R.drawable.ic_vpn_saver_gshield)
                        .setAutoCancel(true);
        mNotificationManager.notify(NOTIFICATION_TAG, NOTIFICATION_ID, builder.build());
    }
}
