/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;

/** Adapter for candidate apps that can be added to the VPN bypass list. */
final class AppBypassCandidateAdapter extends AppBypassBaseAdapter {

    AppBypassCandidateAdapter(Context context, AppBypassAdapterCallback callback) {
        super(context, callback);
    }

    @Override
    public int getEndIcon() {
        return com.android.settings.R.drawable.ic_add_circle;
    }

    @Override
    public String getEndIconContentDescription() {
        return mContext.getResources().getString(com.android.settings.R.string.add);
    }

    @Override
    public AppBypassAdapterCallback.Action getClickAction() {
        return AppBypassAdapterCallback.Action.ADD;
    }
}
