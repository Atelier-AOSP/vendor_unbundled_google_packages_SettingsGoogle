/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.wifi.calling;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.util.Log;

import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;

import com.android.settings.network.telephony.AbstractSubscriptionPreferenceController;
import com.android.settingslib.widget.IntroPreference;

import com.google.android.settings.R;

/** Shows the Wi-Fi calling recovery state that the carrier app reports. */
public class WfcAssistMessageController extends AbstractSubscriptionPreferenceController
        implements DefaultLifecycleObserver {
    private static final String TAG = "WfcAssistMessageController";

    static final String KEY_CATEGORY_WFC_INSTRUCTIONS = "key_category_wfc_instructions";

    private int mState = WfcRecoveryState.UNKNOWN;
    private PreferenceScreen mPreferenceScreen;
    WfcAssistanceSettingsObserver mWfcAssistanceSettingsObserver;

    public WfcAssistMessageController(Context context, String key) {
        super(context, key);
    }

    @Override
    public void init(int subId) {
        super.init(subId);
        mWfcAssistanceSettingsObserver =
                new WfcAssistanceSettingsObserver(mContext, Looper.getMainLooper(), subId) {
                    @Override
                    public void onChange(boolean selfChange) {
                        super.onChange(selfChange);
                        displayPreference(mPreferenceScreen);
                    }
                };
    }

    @Override
    public void onResume(LifecycleOwner owner) {
        displayPreference(mPreferenceScreen);
        mWfcAssistanceSettingsObserver.startObserver();
    }

    @Override
    public void onPause(LifecycleOwner owner) {
        mWfcAssistanceSettingsObserver.stopObserver();
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        mState = getRecoveryEventStatus();
        super.displayPreference(screen);
        Log.d(TAG, "WFC assistance state : " + mState);
        mPreferenceScreen = screen;
        refreshUi(screen);
    }

    @Override
    public int getAvailabilityStatus(int subId) {
        if (subId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        return mState == WfcRecoveryState.TEMPORARILY_UNAVAILABLE
                        || mState == WfcRecoveryState.UNAVAILABLE
                ? AVAILABLE_UNSEARCHABLE
                : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        if (mState == WfcRecoveryState.TEMPORARILY_UNAVAILABLE) {
            return mContext.getResources()
                    .getString(R.string.description_wfc_assistance_try_again_later);
        }
        return "";
    }

    private void refreshUi(PreferenceScreen screen) {
        final IntroPreference banner = screen.findPreference(getPreferenceKey());
        if (banner != null) {
            banner.setTitle(getTitle());
            banner.setSummary(getSummary());
            banner.setVisible(
                    mState != WfcRecoveryState.AVAILABLE && mState != WfcRecoveryState.UNKNOWN);
            banner.setCollapsable(false);
        }
        final PreferenceCategory instructions =
                screen.findPreference(KEY_CATEGORY_WFC_INSTRUCTIONS);
        if (instructions != null) {
            instructions.setVisible(mState == WfcRecoveryState.UNAVAILABLE);
        }
    }

    private String getTitle() {
        switch (mState) {
            case WfcRecoveryState.TEMPORARILY_UNAVAILABLE:
                return mContext.getResources()
                        .getString(R.string.title_wfc_assistance_state_is_temporarily_unavailable);
            case WfcRecoveryState.UNAVAILABLE:
                return mContext.getResources()
                        .getString(R.string.title_wfc_assistance_state_is_unavailable);
            default:
                return "";
        }
    }

    private int getRecoveryEventStatus() {
        return Settings.Global.getInt(
                mContext.getContentResolver(),
                WfcAssistanceSettingsObserver.getWfcRecoveryEventStatusConfigName(mSubId),
                WfcRecoveryState.UNKNOWN);
    }

    /**
     * Values of the cm_wfc_recovery_event_status_<subId> global setting. R8 inlined them, so the
     * names are reconstructed from how the page uses them.
     */
    static final class WfcRecoveryState {
        static final int UNKNOWN = -1;
        static final int TEMPORARILY_UNAVAILABLE = 0;
        static final int AVAILABLE = 1; // ???
        static final int UNAVAILABLE = 2;

        private WfcRecoveryState() {}
    }

    abstract static class WfcAssistanceSettingsObserver extends ContentObserver {
        private static final String WFC_RECOVERY_EVENT_STATUS_PREFIX =
                "cm_wfc_recovery_event_status_";

        private final Context mObserverContext;
        private final Uri mWfcRecoverEventStatusUri;

        WfcAssistanceSettingsObserver(Context context, Looper looper, int subId) {
            super(new Handler(looper));
            mObserverContext = context;
            mWfcRecoverEventStatusUri = getWfcRecoverEventStatusUri(subId);
        }

        void startObserver() {
            if (mWfcRecoverEventStatusUri != null) {
                registerContentObserver(mWfcRecoverEventStatusUri);
            }
        }

        void stopObserver() {
            if (mWfcRecoverEventStatusUri != null) {
                unregisterContentObserver();
            }
        }

        static String getWfcRecoveryEventStatusConfigName(int subId) {
            return WFC_RECOVERY_EVENT_STATUS_PREFIX + subId;
        }

        private Uri getWfcRecoverEventStatusUri(int subId) {
            if (subId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                return null;
            }
            return Settings.Global.getUriFor(getWfcRecoveryEventStatusConfigName(subId));
        }

        private void registerContentObserver(Uri uri) {
            try {
                mObserverContext
                        .getContentResolver()
                        .registerContentObserver(uri, /* notifyForDescendants= */ false, this);
            } catch (RuntimeException e) {
                Log.e(TAG, "Failed to register content observer for " + uri, e);
            }
        }

        private void unregisterContentObserver() {
            try {
                mObserverContext.getContentResolver().unregisterContentObserver(this);
            } catch (RuntimeException e) {
                Log.e(TAG, "Failed to unregister content observer for ", e);
            }
        }
    }
}
