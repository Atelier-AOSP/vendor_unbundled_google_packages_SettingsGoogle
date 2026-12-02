/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.common.collect.ImmutableList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/** SharedPreferences storage for Pixel VPN app bypass state. */
final class AppBypassSharedPreferenceUtils {
    private static final String PREFS_NAME = "vpn_app_bypass_prefs";
    private static final String KEY_PREDEFINED_BYPASS_LIST = "predefined_bypass_list";
    private static final String KEY_CARRIER_APP_BYPASS_STATUS = "carrier_app_bypass_status";
    private static final String KEY_CARRIER_APP_LIST = "carrier_app_list";
    private static final String KEY_SUGGESTED_APP_BYPASS_LIST = "suggested_app_bypass_list";
    private static final String KEY_FIRST_TIME_SET_BYPASS_TOGGLE = "first_time_set_bypass_toggle";
    private static final String KEY_CARRIER_APP_BYPASS_NOTIFICATION =
            "carrier_app_bypass_notification";

    private AppBypassSharedPreferenceUtils() {}

    static ImmutableList<String> getPredefinedExclusionList(Context context) {
        return ImmutableList.copyOf(
                getSharedPreferences(context)
                        .getStringSet(KEY_PREDEFINED_BYPASS_LIST, Collections.emptySet()));
    }

    static void setPredefinedExclusionList(Context context, List<String> list) {
        getSharedPreferences(context)
                .edit()
                .putStringSet(KEY_PREDEFINED_BYPASS_LIST, new HashSet<>(list))
                .apply();
    }

    static void setIgnoreVpnForCarrierApp(Context context, boolean ignore) {
        getSharedPreferences(context)
                .edit()
                .putBoolean(KEY_CARRIER_APP_BYPASS_STATUS, ignore)
                .apply();
    }

    static boolean isIgnoreVpnForCarrierApp(Context context) {
        return getSharedPreferences(context).getBoolean(KEY_CARRIER_APP_BYPASS_STATUS, false);
    }

    static ImmutableList<String> getCarrierAppList(Context context) {
        return ImmutableList.copyOf(
                getSharedPreferences(context)
                        .getStringSet(KEY_CARRIER_APP_LIST, Collections.emptySet()));
    }

    static void setCarrierAppList(Context context, List<String> list) {
        getSharedPreferences(context)
                .edit()
                .putStringSet(KEY_CARRIER_APP_LIST, new HashSet<>(list))
                .apply();
    }

    static ImmutableList<String> getSuggestedCarrierAppList(Context context) {
        return ImmutableList.copyOf(
                getSharedPreferences(context)
                        .getStringSet(KEY_SUGGESTED_APP_BYPASS_LIST, Collections.emptySet()));
    }

    static void setSuggestedBypassList(Context context, List<String> list) {
        getSharedPreferences(context)
                .edit()
                .putStringSet(KEY_SUGGESTED_APP_BYPASS_LIST, new HashSet<>(list))
                .apply();
    }

    static void removeFromSuggestedBypassList(Context context, List<String> list) {
        List<String> remaining = new ArrayList<>(getSuggestedCarrierAppList(context));
        remaining.removeAll(list);
        getSharedPreferences(context)
                .edit()
                .putStringSet(KEY_SUGGESTED_APP_BYPASS_LIST, new HashSet<>(remaining))
                .apply();
    }

    static void setFirstTimeSetBypassToggle(Context context, boolean firstTime) {
        getSharedPreferences(context)
                .edit()
                .putBoolean(KEY_FIRST_TIME_SET_BYPASS_TOGGLE, firstTime)
                .apply();
    }

    static boolean isFirstTimeSetBypassToggle(Context context) {
        return getSharedPreferences(context).getBoolean(KEY_FIRST_TIME_SET_BYPASS_TOGGLE, true);
    }

    static void setupFirstTimeSetBypassToggle(Context context, boolean ignore) {
        setIgnoreVpnForCarrierApp(context, ignore);
        setFirstTimeSetBypassToggle(context, false);
    }

    static boolean isShowAppBypassNotification(Context context) {
        return getSharedPreferences(context).getBoolean(KEY_CARRIER_APP_BYPASS_NOTIFICATION, false);
    }

    static void setShowAppBypassNotification(Context context, boolean show) {
        getSharedPreferences(context)
                .edit()
                .putBoolean(KEY_CARRIER_APP_BYPASS_NOTIFICATION, show)
                .apply();
    }

    static SharedPreferences getSharedPreferences(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
