/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.intelligence.modules.transit.service;

import com.google.android.settings.intelligence.modules.transit.service.IDataAccessCallback;

/** Client copy of the SettingsIntelligence transit DataAccessService interface. */
interface IDataAccessService {
    void requestBackendData(String requestJson, IDataAccessCallback callback);
}
