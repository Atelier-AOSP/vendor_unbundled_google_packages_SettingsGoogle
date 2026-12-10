/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.media.RingtoneManager;

import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceScreen;

import com.android.settings.DefaultRingtonePreference;
import com.android.settings.Utils;

/** Pixel phone ringtone entry, refreshed when the ringer mode changes. */
public class GooglePhoneRingtonePreferenceController extends BaseRingtonePreferenceController
        implements DefaultLifecycleObserver {
    private final RingerModeReceiver mReceiver = new RingerModeReceiver();
    private DefaultRingtonePreference mPreference;

    public GooglePhoneRingtonePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return isVibrationSupported() && Utils.isVoiceCapable(mContext)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
    }

    @Override
    public void onStart(LifecycleOwner owner) {
        mReceiver.setListening(true);
    }

    @Override
    public void onStop(LifecycleOwner owner) {
        mReceiver.setListening(false);
    }

    @Override
    public int getRingtoneType() {
        return RingtoneManager.TYPE_RINGTONE;
    }

    @Override
    public boolean isVibrationSupported() {
        return mContext.getResources()
                .getBoolean(com.android.internal.R.bool.config_ringtoneVibrationSettingsSupported);
    }

    private class RingerModeReceiver extends BroadcastReceiver {
        private boolean mListening;

        void setListening(boolean listening) {
            if (mListening == listening) {
                return;
            }
            mListening = listening;
            if (listening) {
                mContext.registerReceiver(
                        this, new IntentFilter(AudioManager.INTERNAL_RINGER_MODE_CHANGED_ACTION));
            } else {
                mContext.unregisterReceiver(this);
            }
        }

        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null
                    || !AudioManager.INTERNAL_RINGER_MODE_CHANGED_ACTION.equals(
                            intent.getAction())) {
                return;
            }
            updateState(mPreference);
        }
    }
}
