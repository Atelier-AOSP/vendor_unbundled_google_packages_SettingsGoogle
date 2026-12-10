/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings;

import com.android.settings.accessibility.VibrationIntensityScreen;
import com.android.settings.display.DisplayScreen;
import com.android.settings.display.ScreenTimeoutScreen;
import com.android.settings.fuelgauge.batterysaver.BatterySaverSchedulePreferenceController;
import com.android.settings.fuelgauge.batterysaver.BatterySaverScreen;
import com.android.settings.fuelgauge.batteryusage.PowerUsageSummaryScreen;
import com.android.settings.security.LockScreenPreferenceScreen;
import com.android.settings.supervision.applimits.view.SupervisionManageAllAppsScreen;
import com.android.settingslib.metadata.FixedArrayMap;
import com.android.settingslib.metadata.PreferenceScreenMetadataFactory;

import com.google.android.settings.accessibility.AdaptiveVibrationScreen;
import com.google.android.settings.accessibility.VibrationIntensityGoogleScreen;
import com.google.android.settings.deviceinfo.legal.LegalSettingsGoogleScreen;
import com.google.android.settings.display.DisplayGoogleScreen;
import com.google.android.settings.display.ScreenTimeoutGoogleScreen;
import com.google.android.settings.fuelgauge.batterysaver.AdaptiveBatteryScreen;
import com.google.android.settings.fuelgauge.batterysaver.BatterySaverGoogleApiScreen;
import com.google.android.settings.fuelgauge.batterysaver.BatterySaverGoogleScreen;
import com.google.android.settings.fuelgauge.batterysaver.BatterySaverScheduleScreen;
import com.google.android.settings.fuelgauge.batteryusage.PowerUsageSummaryGoogleScreen;
import com.google.android.settings.fuelgauge.reversecharging.ReverseChargingScreen;
import com.google.android.settings.security.LockScreenGooglePreferenceScreen;
import com.google.android.settings.supervision.applimits.SupervisionManageAllAppsGoogleScreen;
import com.google.android.settings.system.lights.LightAnimationsSettingsScreen;
import com.google.android.settings.touch.TouchSensitivityScreen;
import com.google.android.settings.update.SoftwareUpdateScreen;

public abstract class SettingsGoogleScreenCollector {

    public static FixedArrayMap<String, PreferenceScreenMetadataFactory> get() {
        return new FixedArrayMap<>(16, SettingsGoogleScreenCollector::init);
    }

    private static void init(
            FixedArrayMap.OrderedInitializer<String, PreferenceScreenMetadataFactory>
                    orderedInitializer) {
        orderedInitializer.put(AdaptiveBatteryScreen.KEY, AdaptiveBatteryScreen::new);
        orderedInitializer.put(AdaptiveVibrationScreen.KEY, AdaptiveVibrationScreen::new);
        orderedInitializer.put(
                BatterySaverGoogleApiScreen.KEY, context -> new BatterySaverGoogleApiScreen());
        orderedInitializer.put(
                BatterySaverSchedulePreferenceController.KEY_BATTERY_SAVER_SCHEDULE,
                context -> new BatterySaverScheduleScreen());
        orderedInitializer.put(BatterySaverScreen.KEY, context -> new BatterySaverGoogleScreen());
        orderedInitializer.put(DisplayScreen.KEY, context -> new DisplayGoogleScreen());
        orderedInitializer.put(
                LegalSettingsGoogleScreen.KEY, context -> new LegalSettingsGoogleScreen());
        orderedInitializer.put(
                LightAnimationsSettingsScreen.KEY, context -> new LightAnimationsSettingsScreen());
        orderedInitializer.put(
                LockScreenPreferenceScreen.KEY, LockScreenGooglePreferenceScreen::new);
        orderedInitializer.put(
                PowerUsageSummaryScreen.KEY, context -> new PowerUsageSummaryGoogleScreen());
        orderedInitializer.put(ReverseChargingScreen.KEY, context -> new ReverseChargingScreen());
        orderedInitializer.put(ScreenTimeoutScreen.KEY, context -> new ScreenTimeoutGoogleScreen());
        orderedInitializer.put(SoftwareUpdateScreen.KEY, context -> new SoftwareUpdateScreen());
        orderedInitializer.put(
                SupervisionManageAllAppsScreen.KEY,
                context -> new SupervisionManageAllAppsGoogleScreen());
        orderedInitializer.put(TouchSensitivityScreen.KEY, context -> new TouchSensitivityScreen());
        orderedInitializer.put(
                VibrationIntensityScreen.KEY, context -> new VibrationIntensityGoogleScreen());
    }
}
