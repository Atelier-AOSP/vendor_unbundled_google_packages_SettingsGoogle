/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn.receiver;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.SystemProperties;
import android.util.Log;

import com.google.android.settings.dawn.OnboardingSettingsActivity;

import java.util.Arrays;
import java.util.List;

public class ComponentCheckReceiver extends BroadcastReceiver {
    private static final String TAG = "ComponentCheckReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        Log.d(TAG, "updating component state");
        // ??? Stock also logs "Flag is disabled" on this path; the flag check was folded away
        // by R8 (always enabled).
        if (isUnsupportedDevice()) {
            Log.i(TAG, "Unsupported device");
            setComponentEnabledState(context, OnboardingSettingsActivity.class, false);
            return;
        }
        Log.i(TAG, "Supported device");
        setComponentEnabledState(context, OnboardingSettingsActivity.class, true);
    }

    private static boolean isUnsupportedDevice() {
        List<String> characteristics =
                Arrays.asList(SystemProperties.get("ro.build.characteristics").split(","));
        return characteristics.contains("tablet") || characteristics.contains("desktop");
    }

    private void setComponentEnabledState(Context context, Class<?> cls, boolean enabled) {
        PackageManager packageManager = context.getPackageManager();
        ComponentName componentName = new ComponentName(context, cls);
        int state =
                enabled
                        ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        try {
            if (packageManager.getComponentEnabledSetting(componentName) != state) {
                packageManager.setComponentEnabledSetting(
                        componentName, state, PackageManager.DONT_KILL_APP);
                Log.i(TAG, "enabled state set to: " + enabled);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error changing component state for " + cls.getSimpleName(), e);
        }
    }
}
