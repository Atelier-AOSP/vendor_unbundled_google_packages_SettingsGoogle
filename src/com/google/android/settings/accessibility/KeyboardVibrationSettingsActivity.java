/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;

import com.android.internal.R;
import com.android.settings.SettingsActivity;

/** Opens the vibration settings scrolled to the keyboard vibration toggle. */
public class KeyboardVibrationSettingsActivity extends SettingsActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        final Intent intent = getIntent();
        if (savedInstanceState == null) {
            final Bundle args = new Bundle(1);
            final boolean intensitySupported =
                    getResources()
                            .getBoolean(R.bool.config_keyboardVibrationSettingsIntensitySupported);
            args.putString(
                    EXTRA_FRAGMENT_ARG_KEY,
                    intensitySupported
                            ? Settings.System.KEYBOARD_VIBRATION_INTENSITY
                            : Settings.System.KEYBOARD_VIBRATION_ENABLED);
            intent.putExtra(EXTRA_SHOW_FRAGMENT_ARGUMENTS, args);
        } else {
            final Bundle args = intent.getBundleExtra(EXTRA_SHOW_FRAGMENT_ARGUMENTS);
            if (args != null) {
                args.remove(EXTRA_FRAGMENT_ARG_KEY);
            }
        }
        super.onCreate(savedInstanceState);
    }
}
