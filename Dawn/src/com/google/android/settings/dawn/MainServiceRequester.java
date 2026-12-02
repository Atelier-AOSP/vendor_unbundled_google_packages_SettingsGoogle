/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

public interface MainServiceRequester {
    void sendServiceRequest(String method, String payload);
}
