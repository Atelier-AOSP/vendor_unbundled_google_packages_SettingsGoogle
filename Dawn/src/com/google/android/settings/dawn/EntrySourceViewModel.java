/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.android.settings.dawn.MetricEventProperties.ONBOARDING_SOURCE_TYPE;

public class EntrySourceViewModel extends ViewModel {
    private final MutableLiveData<Integer> mEntrySource = new MutableLiveData<>();

    public void setEntrySource(ONBOARDING_SOURCE_TYPE entrySource) {
        if (entrySource != null) {
            mEntrySource.setValue(entrySource.getValue());
        } else {
            mEntrySource.setValue(ONBOARDING_SOURCE_TYPE.UNKNOWN.getValue());
        }
    }

    public int getEntrySourceValue() {
        if (mEntrySource.getValue() != null) {
            return mEntrySource.getValue();
        }
        return ONBOARDING_SOURCE_TYPE.UNKNOWN.getValue();
    }
}
