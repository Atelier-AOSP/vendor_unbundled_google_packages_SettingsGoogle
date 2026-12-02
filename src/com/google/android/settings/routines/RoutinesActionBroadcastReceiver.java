/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.routines;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.util.Log;

/** Handles the actions Routines sends to Settings. */
public class RoutinesActionBroadcastReceiver extends BroadcastReceiver {
    private static final String TAG = RoutinesActionBroadcastReceiver.class.getName();
    private static final String ACTION_RINGER_MODE_SILENCE =
            "com.google.android.settings.routines.RoutinesActionBroadcastReceiver"
                    + ".RINGER_MODE_SILENCE_ACTION";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_RINGER_MODE_SILENCE.equals(intent.getAction())) {
            handleRingerModeSilenceAction(context);
            return;
        }
        Log.w(TAG, "Unknown action for RoutinesActionBroadcastReceiver: " + intent.getAction());
    }

    private void handleRingerModeSilenceAction(Context context) {
        final AudioManager audioManager = context.getSystemService(AudioManager.class);
        if (audioManager == null) {
            Log.d(TAG, "AudioManager was null. Not able to handleRingerModeSilenceAction.");
            return;
        }
        audioManager.setRingerModeInternal(AudioManager.RINGER_MODE_SILENT);
    }
}
