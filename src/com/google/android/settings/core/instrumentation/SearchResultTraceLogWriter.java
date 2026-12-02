/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.core.instrumentation;

import android.content.ContentProviderClient;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.RemoteException;
import android.provider.Settings;
import android.util.Log;
import android.util.Pair;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.LogWriter;
import com.android.settingslib.utils.ThreadUtils;

import java.sql.Timestamp;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Sends the actions taken after a search to Settings Intelligence, from the moment the search
 * results page is shown until the logging provider goes away.
 */
public class SearchResultTraceLogWriter implements LogWriter {
    private static final String TAG = "SRTraceLogWriter";
    private static final String LOGGING_AUTHORITY =
            "com.google.android.settings.intelligence.modules.search.logging";

    static final int DASHBOARD_SEARCH_RESULTS = MetricsEvent.DASHBOARD_SEARCH_RESULTS;
    static final String KEY_LOG_TO_DATABASE_ENABLED = "log_to_database_enabled";
    static final int OFF = 0;
    static final int ON = 1;

    @Override
    public void visible(Context context, int source, int category, int latency) {
        if (source == DASHBOARD_SEARCH_RESULTS) {
            setLogToDatabaseEnabled(true);
        }
    }

    @Override
    public void hidden(Context context, int category, int visibleTime) {}

    @Override
    public void clicked(int category, String key) {}

    @Override
    public void changed(int category, String key, int value) {}

    @Override
    public void action(Context context, int category, Pair<Integer, Object>... taggedData) {}

    @Override
    public void action(Context context, int category, int value) {}

    @Override
    public void action(Context context, int category, boolean value) {}

    @Override
    public void action(Context context, int category, String pkg) {}

    @Override
    public void action(int attribution, int action, int pageId, String key, int value) {
        if (!isLogToDatabaseEnabled()) {
            return;
        }
        final Uri uri =
                new Uri.Builder()
                        .scheme(ContentResolver.SCHEME_CONTENT)
                        .authority(LOGGING_AUTHORITY)
                        .build();
        final Context context = FeatureFactory.getAppContext();
        ThreadUtils.postOnBackgroundThread(() -> {
            try (ContentProviderClient client =
                    context.getContentResolver().acquireUnstableContentProviderClient(uri)) {
                if (client == null) {
                    Log.w(TAG, "Client not found. Skipping logging.");
                    setLogToDatabaseEnabled(false);
                } else {
                    client.insert(
                            uri, generateContentValues(attribution, action, pageId, key, value));
                }
            } catch (RemoteException e) {
                setLogToDatabaseEnabled(false);
                Log.w(TAG, "Unable to send logs. Skipping.", e);
            }
        });
    }

    boolean isLogToDatabaseEnabled() {
        final Context context = FeatureFactory.getAppContext();
        return context != null
                && Settings.Global.getInt(
                                context.getContentResolver(), KEY_LOG_TO_DATABASE_ENABLED, OFF)
                        == ON;
    }

    void setLogToDatabaseEnabled(boolean enabled) {
        final Context context = FeatureFactory.getAppContext();
        if (context == null) {
            Log.w(TAG, "Context not found.");
            return;
        }
        Settings.Global.putInt(
                context.getContentResolver(), KEY_LOG_TO_DATABASE_ENABLED, enabled ? ON : OFF);
    }

    ContentValues generateContentValues(
            int attribution, int action, int pageId, String key, int value) {
        final ContentValues values = new ContentValues();
        values.put(
                "created_time",
                Timestamp.from(ZonedDateTime.now(ZoneId.systemDefault()).toInstant()).getTime());
        values.put("parent_page", attribution);
        values.put("action", action);
        values.put("current_page", pageId);
        values.put("pref_key", key);
        values.put("value", value);
        return values;
    }
}
