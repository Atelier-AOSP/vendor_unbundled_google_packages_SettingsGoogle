/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;

import com.android.settings.slices.SliceBuilderUtils;
import com.android.settings.slices.SliceData;

/** A setting that {@link ExternalSettingsProvider} can read or change. */
public interface Queryable {

    default boolean shouldChangeValue(int availability, int currentValue, int newValue) {
        return availability == AVAILABILITY_AVAILABLE && currentValue != newValue;
    }

    default Cursor getUpdateCursor(Context context, SliceData sliceData, String newValue) {
        try {
            return getUpdateCursor(context, sliceData, Integer.valueOf(newValue));
        } catch (NumberFormatException e) {
            return new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        }
    }

    default Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        throw new UnsupportedOperationException("Method not supported");
    }

    default String getIntentString(
            Context context,
            String key,
            Class<?> fragmentClass,
            String screenTitle,
            int highlightMenuRes) {
        return SliceBuilderUtils.buildSearchResultPageIntent(
                        context,
                        fragmentClass.getName(),
                        key,
                        screenTitle,
                        SettingsEnums.TRAMPOLINE_SETTINGS_EVENT,
                        highlightMenuRes)
                .toUri(/* flags= */ 0);
    }
}
