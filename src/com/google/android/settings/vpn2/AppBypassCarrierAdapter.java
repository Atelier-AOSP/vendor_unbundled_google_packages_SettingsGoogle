/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;

/** Read-only adapter displaying carrier apps in the bypass bottom sheet. */
final class AppBypassCarrierAdapter extends AppBypassBaseAdapter {

    AppBypassCarrierAdapter(Context context, AppBypassAdapterCallback callback) {
        super(context, callback);
    }

    @Override
    public int getEndIcon() {
        return 0;
    }

    @Override
    public String getEndIconContentDescription() {
        return null;
    }

    @Override
    public AppBypassAdapterCallback.Action getClickAction() {
        return null;
    }
}
