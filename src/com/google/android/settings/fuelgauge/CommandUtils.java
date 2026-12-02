/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.os.Bundle;
import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/** Runs device_config commands for {@link CommandContentProvider}. */
abstract class CommandUtils {
    private static final String TAG = "CommandUtils";
    private static final String DEVICE_CONFIG_PUT_COMMAND = "cmd device_config put ";
    private static final long COMMAND_TIMEOUT_SECONDS = 3;

    static final String EXTRA_COMMAND = "extra_command";
    static final String EXTRA_COMMAND_SUCCESS = "extra_command_success";
    static final String EXTRA_COMMAND_RESULT = "extra_command_result";

    static Bundle injectCommand(Bundle bundle) {
        final CharSequence command = bundle.getCharSequence(EXTRA_COMMAND);
        Log.d(TAG, "injectCommand: " + command);
        if (command == null || command.length() == 0) {
            return Bundle.EMPTY;
        }
        final Bundle result = new Bundle(2);
        Process process = null;
        BufferedReader reader = null;
        try {
            process = Runtime.getRuntime().exec(DEVICE_CONFIG_PUT_COMMAND + command);
            result.putCharSequence(
                    EXTRA_COMMAND_SUCCESS,
                    String.valueOf(process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)));
            final ArrayList<CharSequence> lines = new ArrayList<>();
            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
            if (!lines.isEmpty()) {
                result.putCharSequenceArrayList(EXTRA_COMMAND_RESULT, lines);
            }
        } catch (Exception e) {
            Log.e(TAG, "injectCommand for:" + command, e);
            result.putCharSequence(EXTRA_COMMAND_SUCCESS, String.valueOf(false));
        } finally {
            try {
                if (process != null) {
                    process.destroy();
                }
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "injectCommand for:" + command, e);
            }
        }
        return result;
    }
}
