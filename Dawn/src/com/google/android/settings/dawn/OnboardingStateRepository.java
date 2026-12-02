/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.accounts.Account;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.android.settings.dawn.proto.MyCommuteOnboardingState;
import com.google.protobuf.ExtensionRegistryLite;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class OnboardingStateRepository {
    private static final String TAG = "OnboardingStateRepository";
    private static final String STATE_FILE_NAME = "my_commute_onboarding";
    private static final long TTL_IN_MILLIS = TimeUnit.DAYS.toMillis(30);

    private final Context appContext;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainThreadHandler = new Handler(Looper.getMainLooper());

    public OnboardingStateRepository(Context context) {
        appContext = context.getApplicationContext();
    }

    public void loadOnboardingState(OnboardingStateCallback callback) {
        executor.execute(() -> {
            try (FileInputStream input = appContext.openFileInput(STATE_FILE_NAME)) {
                MyCommuteOnboardingState state =
                        MyCommuteOnboardingState.parseFrom(
                                input, ExtensionRegistryLite.getEmptyRegistry());
                MyCommuteOnboardingState filtered = filterExpiredRecords(state);
                Log.d(
                        TAG,
                        "State loaded. Original size: "
                                + state.getCompletionTimestampsByGaiaIdMap().size()
                                + ", Filtered size: "
                                + filtered.getCompletionTimestampsByGaiaIdMap().size());
                mainThreadHandler.post(() -> callback.onStateLoaded(filtered));
            } catch (FileNotFoundException e) {
                Log.d(TAG, "Onboarding state file not found, returning default instance.");
                mainThreadHandler.post(() ->
                        callback.onStateLoaded(MyCommuteOnboardingState.getDefaultInstance()));
            } catch (IOException e) {
                Log.e(TAG, "Error loading onboarding state.", e);
                mainThreadHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void saveOnboardingState(
            MyCommuteOnboardingState state, OnboardingSaveCallback callback) {
        executor.execute(() -> {
            try (FileOutputStream output =
                    appContext.openFileOutput(STATE_FILE_NAME, Context.MODE_PRIVATE)) {
                state.writeTo(output);
                Log.d(TAG, "Onboarding state saved to file.");
                mainThreadHandler.post(callback::onSaveComplete);
            } catch (IOException e) {
                Log.e(TAG, "Error saving onboarding state", e);
                mainThreadHandler.post(() -> callback.onError(e));
            }
        });
    }

    private MyCommuteOnboardingState filterExpiredRecords(MyCommuteOnboardingState state) {
        long cutoff = System.currentTimeMillis() - TTL_IN_MILLIS;
        Map<String, Long> records = new HashMap<>();
        for (Map.Entry<String, Long> entry :
                state.getCompletionTimestampsByGaiaIdMap().entrySet()) {
            if (entry.getValue() > cutoff) {
                records.put(entry.getKey(), entry.getValue());
            } else {
                Log.d(TAG, "Filtered expired record for key: " + entry.getKey());
            }
        }
        if (records.size() == state.getCompletionTimestampsByGaiaIdMap().size()) {
            return state;
        }
        return MyCommuteOnboardingState.newBuilder()
                .putAllCompletionTimestampsByGaiaId(records)
                .build();
    }

    public boolean performFullCleanupBlocking(Account[] accounts) throws IOException {
        MyCommuteOnboardingState state;
        try (FileInputStream input = appContext.openFileInput(STATE_FILE_NAME)) {
            state =
                    MyCommuteOnboardingState.parseFrom(
                            input, ExtensionRegistryLite.getEmptyRegistry());
        } catch (FileNotFoundException e) {
            Log.d(TAG, "Cleanup: State file not found. No action needed.");
            return false;
        }
        MyCommuteOnboardingState filtered = filterExpiredRecords(state);
        Set<String> accountNames = new HashSet<>();
        for (Account account : accounts) {
            accountNames.add(account.name);
        }
        Map<String, Long> records = new HashMap<>();
        for (Map.Entry<String, Long> entry :
                filtered.getCompletionTimestampsByGaiaIdMap().entrySet()) {
            if (accountNames.contains(entry.getKey())) {
                records.put(entry.getKey(), entry.getValue());
            } else {
                Log.d(TAG, "Cleanup: Removing orphaned account record");
            }
        }
        if (records.size() == state.getCompletionTimestampsByGaiaIdMap().size()) {
            Log.d(
                    TAG,
                    "Cleanup: No expired or orphaned records found. No file modification"
                            + " needed.");
            return false;
        }
        MyCommuteOnboardingState newState =
                MyCommuteOnboardingState.newBuilder()
                        .putAllCompletionTimestampsByGaiaId(records)
                        .build();
        try (FileOutputStream output =
                appContext.openFileOutput(STATE_FILE_NAME, Context.MODE_PRIVATE)) {
            newState.writeTo(output);
            Log.d(
                    TAG,
                    "Cleanup: Successfully performed full cleanup and saved new state."
                            + " Original size: "
                            + state.getCompletionTimestampsByGaiaIdMap().size()
                            + ", New size: "
                            + newState.getCompletionTimestampsByGaiaIdMap().size());
            return true;
        }
    }
}
