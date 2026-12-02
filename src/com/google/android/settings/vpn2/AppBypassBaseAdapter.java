/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settingslib.utils.ThreadUtils;

import com.google.android.settings.R;
import com.google.common.base.Verify;

import java.util.ArrayList;
import java.util.List;

/** Base RecyclerView adapter for Pixel VPN app bypass lists. */
abstract class AppBypassBaseAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final String TAG = "AppBypassBaseAdapter";

    final Context mContext;
    final List<String> mDataList = new ArrayList<>();
    private final AppBypassAdapterCallback mCallback;

    AppBypassBaseAdapter(Context context, AppBypassAdapterCallback callback) {
        mContext = context;
        mCallback = callback;
    }

    abstract int getEndIcon();

    abstract String getEndIconContentDescription();

    abstract AppBypassAdapterCallback.Action getClickAction();

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view =
                LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.vpn_app_bypass_list_item, parent, false);
        return new AppBypassViewHolder(view);
    }

    public void updateDataList(List<String> list) {
        mDataList.clear();
        mDataList.addAll(list);
    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
        String packageName = getItem(position);
        Verify.verify(packageName != null);
        ((AppBypassViewHolder) holder).fillItemInfo(packageName);
    }

    @Override
    public int getItemCount() {
        return mDataList.size();
    }

    private String getItem(int position) {
        Verify.verify(position >= 0 && position < mDataList.size());
        return mDataList.get(position);
    }

    final class AppBypassViewHolder extends RecyclerView.ViewHolder {
        private final TextView mDisplayName;
        private final ImageView mHeadIcon;
        private final ImageView mEndIcon;
        private String mPackageName;

        AppBypassViewHolder(View itemView) {
            super(itemView);
            mDisplayName = itemView.requireViewById(R.id.app_name);
            mHeadIcon = itemView.requireViewById(R.id.header_icon);
            mEndIcon = itemView.requireViewById(R.id.end_icon);
            mEndIcon.setOnClickListener(this::onItemClicked);
        }

        private void fillItemInfo(String packageName) {
            mPackageName = packageName;
            mDisplayName.setText(AppBypassUtils.getApplicationLabel(mContext, packageName));
            drawHeaderIcon();
            drawEndIcon();
            if (mEndIcon.getVisibility() == View.VISIBLE) {
                mEndIcon.setContentDescription(
                        AppBypassUtils.getApplicationLabel(mContext, packageName));
                ViewCompat.replaceAccessibilityAction(
                        mEndIcon,
                        AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                        getEndIconContentDescription(),
                        null);
            }
        }

        private void drawHeaderIcon() {
            ThreadUtils.postOnBackgroundThread(() -> {
                Drawable icon;
                try {
                    icon = mContext.getPackageManager().getApplicationIcon(mPackageName);
                } catch (PackageManager.NameNotFoundException e) {
                    Log.d(TAG, "Unable to find " + mPackageName);
                    icon = null;
                }
                if (icon != null) {
                    Drawable finalIcon = icon;
                    ThreadUtils.postOnMainThread(() -> mHeadIcon.setImageDrawable(finalIcon));
                }
            });
        }

        private void drawEndIcon() {
            int endIcon = getEndIcon();
            if (endIcon == 0) {
                return;
            }
            mEndIcon.setVisibility(View.VISIBLE);
            mEndIcon.setImageDrawable(
                    UiUtils.mutateAndSetTintByColorAttr(
                            mContext, endIcon, android.R.attr.colorAccent));
        }

        private void onItemClicked(View view) {
            if (mCallback == null) {
                return;
            }
            mCallback.onItemClick(mPackageName, getClickAction());
        }
    }
}
