/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.widget.ImageView;

import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settingslib.utils.ThreadUtils;

import com.google.android.settings.R;

/** An app row of the expressive VPN app bypass screen, with an add or remove button. */
public class AppBypassPreference extends Preference {
    private static final String TAG = "AppBypassPreference";

    private final String mPackageName;
    private final boolean mIsCandidate;
    private final AppBypassAdapterCallback mCallback;

    public AppBypassPreference(
            Context context,
            String packageName,
            boolean isCandidate,
            AppBypassAdapterCallback callback) {
        super(context);
        mPackageName = packageName;
        mIsCandidate = isCandidate;
        mCallback = callback;
        setKey(packageName);
        setTitle(AppBypassUtils.getApplicationLabel(context, packageName));
        setWidgetLayoutResource(R.layout.vpn_app_bypass_preference_widget);
        loadIcon(context, packageName);
    }

    private void loadIcon(Context context, String packageName) {
        ThreadUtils.postOnBackgroundThread(() -> {
            Drawable icon;
            try {
                icon = context.getPackageManager().getApplicationIcon(packageName);
            } catch (PackageManager.NameNotFoundException e) {
                Log.d(TAG, "Unable to find " + packageName);
                icon = null;
            }
            if (icon != null) {
                final Drawable finalIcon = icon;
                ThreadUtils.postOnMainThread(() -> setIcon(finalIcon));
            }
        });
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        ImageView endIcon = (ImageView) holder.findViewById(R.id.end_icon);
        if (endIcon == null) {
            return;
        }
        endIcon.setImageDrawable(
                UiUtils.mutateAndSetTintByColorAttr(
                        getContext(),
                        mIsCandidate
                                ? com.android.settings.R.drawable.ic_add_circle
                                : com.android.settings.R.drawable.ic_delete,
                        android.R.attr.colorAccent));
        String description =
                getContext()
                        .getResources()
                        .getString(
                                mIsCandidate
                                        ? com.android.settings.R.string.add
                                        : com.android.settings.R.string.remove);
        endIcon.setContentDescription(description);
        ViewCompat.replaceAccessibilityAction(
                endIcon, AccessibilityActionCompat.ACTION_CLICK, description, null);
        endIcon.setOnClickListener(v -> {
            if (mCallback != null) {
                mCallback.onItemClick(
                        mPackageName,
                        mIsCandidate
                                ? AppBypassAdapterCallback.Action.ADD
                                : AppBypassAdapterCallback.Action.REMOVE);
            }
        });
    }
}
