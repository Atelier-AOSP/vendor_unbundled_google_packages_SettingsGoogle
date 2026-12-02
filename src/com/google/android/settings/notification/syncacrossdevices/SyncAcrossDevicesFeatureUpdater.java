/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification.syncacrossdevices;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.ArrayMap;
import android.util.Log;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.settings.notification.syncacrossdevices.SyncAcrossDevicesFeatureCallback;
import com.android.settingslib.widget.AdaptiveOutlineDrawable;

import com.google.android.settings.R;
import com.google.android.settings.experiments.PhenotypeProxy;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Lists the Pixel sync across devices features (DC Service) in the notification settings. */
public class SyncAcrossDevicesFeatureUpdater
        implements com.android.settings.notification.syncacrossdevices
                .SyncAcrossDevicesFeatureUpdater {
    private static final String TAG = "SyncXDevicesFeatureUpd";
    private static final boolean DEBUG = Log.isLoggable(TAG, Log.DEBUG);

    public static final String DC_SERVICE_PACKAGE_NAME = "com.google.android.apps.pixel.dcservice";
    public static final String DC_SERVICE_MENDEL_PACKAGE =
            DC_SERVICE_PACKAGE_NAME + "#" + DC_SERVICE_PACKAGE_NAME;
    public static final String EXTRA_FEATURE_SETTINGS_COMPONENT = "extra_settings_component";
    public static final String EXTRA_FEATURE_SUMMARY = "extra_feature_summary";
    public static final String EXTRA_FEATURE_TITLE = "extra_feature_title";
    public static final String EXTRA_SYNC_ACROSS_DEVICES_FEATURES =
            "extra_sync_across_devices_features";
    public static final String NOTIFICATION_DISMISSAL_SYNC_FEATURE_FLAG_KEY = "45615481";
    public static final String NOTIFICATION_DISMISSAL_SYNC_SETTINGS_ACTIVITY =
            "com.google.android.apps.pixel.dcservice.feature.notificationsync.settings"
                    + ".NotificationSyncSettingsActivity";

    private final Context mContext;
    private final SyncAcrossDevicesFeatureCallback mSyncAcrossDevicesFeatureCallback;
    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
    private Context mPreferenceContext;

    @VisibleForTesting
    final Map<SyncAcrossDevicesFeature, Preference> mPreferenceMap = new ArrayMap<>();

    public SyncAcrossDevicesFeatureUpdater(
            Context context, SyncAcrossDevicesFeatureCallback syncAcrossDevicesFeatureCallback) {
        mContext = context;
        mSyncAcrossDevicesFeatureCallback = syncAcrossDevicesFeatureCallback;
    }

    @Override
    public void setPreferenceContext(Context preferenceContext) {
        mPreferenceContext = preferenceContext;
    }

    @Override
    public void forceUpdate() {
        fetchSyncAcrossDevicesFeatures();
    }

    private void fetchSyncAcrossDevicesFeatures() {
        if (DEBUG) {
            Log.d(TAG, "Trigger fetch Sync Across Devices features.");
        }
        Futures.addCallback(
                Futures.submit(this::loadSyncAcrossDevicesFeatures, mExecutor),
                new FutureCallback<Bundle>() {
                    @Override
                    public void onSuccess(Bundle result) {
                        if (result != null) {
                            updatePreferences(result);
                        }
                    }

                    @Override
                    public void onFailure(Throwable t) {}
                },
                mContext.getMainExecutor());
    }

    private Bundle loadSyncAcrossDevicesFeatures() {
        Bundle result = new Bundle();
        ArrayList<Bundle> features = new ArrayList<>();
        if (isNotificationDismissalSyncEnabled()) {
            Bundle feature = new Bundle();
            feature.putString(
                    EXTRA_FEATURE_TITLE,
                    mContext.getString(R.string.notification_dismissal_sync_title));
            feature.putString(
                    EXTRA_FEATURE_SUMMARY,
                    mContext.getString(R.string.notification_dismissal_sync_summary));
            feature.putParcelable(
                    EXTRA_FEATURE_SETTINGS_COMPONENT,
                    new ComponentName(
                            DC_SERVICE_PACKAGE_NAME,
                            NOTIFICATION_DISMISSAL_SYNC_SETTINGS_ACTIVITY));
            features.add(feature);
        }
        result.putParcelableArrayList(EXTRA_SYNC_ACROSS_DEVICES_FEATURES, features);
        return result;
    }

    private void updatePreferences(Bundle result) {
        List<SyncAcrossDevicesFeature> features =
                result.<Bundle>getParcelableArrayList(EXTRA_SYNC_ACROSS_DEVICES_FEATURES).stream()
                        .map(this::convertToSyncAcrossDevicesFeature)
                        .toList();
        Iterator<Map.Entry<SyncAcrossDevicesFeature, Preference>> iterator =
                mPreferenceMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<SyncAcrossDevicesFeature, Preference> entry = iterator.next();
            if (!features.contains(entry.getKey())) {
                mSyncAcrossDevicesFeatureCallback.onFeatureRemoved(entry.getValue());
                iterator.remove();
            }
        }
        for (SyncAcrossDevicesFeature feature : features) {
            if (mPreferenceMap.keySet().contains(feature)) {
                continue;
            }
            if (mPreferenceContext == null) {
                Log.w(TAG, "Skip build preference due to context is null");
            } else if (getSettingsActivityIntent(feature) != null) {
                Preference preference = buildPreference(feature);
                mPreferenceMap.put(feature, preference);
                mSyncAcrossDevicesFeatureCallback.onFeatureAdded(preference);
            }
        }
    }

    private Preference buildPreference(SyncAcrossDevicesFeature feature) {
        Objects.requireNonNull(mPreferenceContext);
        Preference preference = new Preference(mPreferenceContext);
        preference.setTitle(feature.getTitle());
        preference.setSummary(feature.getSummary());
        if (feature.getIcon() != null) {
            int iconSize =
                    mContext.getResources()
                            .getDimensionPixelSize(R.dimen.sync_across_devices_feature_icon_size);
            preference.setIcon(
                    new AdaptiveOutlineDrawable(
                            mContext.getResources(),
                            Bitmap.createScaledBitmap(
                                    feature.getIcon(), iconSize, iconSize, /* filter= */ false)));
        }
        preference.setOnPreferenceClickListener(pref -> {
            Intent intent = getSettingsActivityIntent(feature);
            if (intent != null) {
                mContext.startActivity(intent);
            }
            return true;
        });
        return preference;
    }

    private SyncAcrossDevicesFeature convertToSyncAcrossDevicesFeature(Bundle bundle) {
        return SyncAcrossDevicesFeature.builder()
                .setTitle(bundle.getString(EXTRA_FEATURE_TITLE))
                .setSummary(bundle.getString(EXTRA_FEATURE_SUMMARY))
                .setIcon(null)
                .setComponentName(bundle.getParcelable(EXTRA_FEATURE_SETTINGS_COMPONENT))
                .build();
    }

    private boolean isNotificationDismissalSyncEnabled() {
        return PhenotypeProxy.getBooleanFlagByPackageAndKey(
                mContext,
                DC_SERVICE_MENDEL_PACKAGE,
                NOTIFICATION_DISMISSAL_SYNC_FEATURE_FLAG_KEY,
                false);
    }

    private Intent getSettingsActivityIntent(SyncAcrossDevicesFeature feature) {
        Intent intent = new Intent().setComponent(feature.getComponentName());
        if (mContext.getPackageManager().resolveActivity(intent, /* flags= */ 0) != null) {
            return intent;
        }
        return null;
    }
}
