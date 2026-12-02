/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;

/** Adapter for apps currently bypassing the Pixel VPN. */
final class AppBypassEnabledAdapter extends AppBypassBaseAdapter {

    AppBypassEnabledAdapter(Context context, AppBypassAdapterCallback callback) {
        super(context, callback);
    }

    @Override
    public int getEndIcon() {
        return com.android.settings.R.drawable.ic_delete;
    }

    @Override
    public String getEndIconContentDescription() {
        return mContext.getResources().getString(com.android.settings.R.string.remove);
    }

    @Override
    public AppBypassAdapterCallback.Action getClickAction() {
        return AppBypassAdapterCallback.Action.REMOVE;
    }
}
