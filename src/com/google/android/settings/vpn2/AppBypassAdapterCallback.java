/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

/** Callback for item clicks in {@link AppBypassBaseAdapter}. */
interface AppBypassAdapterCallback {

    enum Action {
        REMOVE,
        ADD
    }

    void onItemClick(String packageName, Action action);
}
