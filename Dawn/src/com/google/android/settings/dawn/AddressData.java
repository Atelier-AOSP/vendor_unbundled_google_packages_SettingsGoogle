/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

public class AddressData {
    public final String address;
    public final Status status;

    public enum Status {
        SUCCESS,
        EMPTY,
        ERROR_CANNOT_FETCH
    }

    public AddressData(Status status, String address) {
        this.status = status;
        this.address = address;
    }
}
