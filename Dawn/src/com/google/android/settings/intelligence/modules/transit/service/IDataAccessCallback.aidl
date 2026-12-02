/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.intelligence.modules.transit.service;

/** Callback of the SettingsIntelligence transit DataAccessService. */
interface IDataAccessCallback {
    void onDataReceived(String dataJson);

    void onError(String action, String errorCode, String errorMessage);
}
