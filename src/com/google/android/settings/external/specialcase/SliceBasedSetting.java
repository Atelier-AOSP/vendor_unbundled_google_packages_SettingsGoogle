/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_DISABLED_DEPENDENT_SETTING;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_DISABLED_FOR_USER;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_UNSUPPORTED;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;
import static com.google.android.settings.external.ExternalSettingsContract.NEW_VALUE;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;

import androidx.annotation.VisibleForTesting;

import com.android.settings.core.BasePreferenceController;
import com.android.settings.core.TogglePreferenceController;
import com.android.settings.slices.SliceBuilderUtils;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** A toggle served through its slice preference controller. */
public class SliceBasedSetting implements Queryable {
    private static final int UNKNOWN_VALUE = -1;

    @VisibleForTesting
    static int mapAvailability(int availabilityStatus) {
        switch (availabilityStatus) {
            case BasePreferenceController.AVAILABLE:
            case BasePreferenceController.AVAILABLE_UNSEARCHABLE:
                return AVAILABILITY_AVAILABLE;
            case BasePreferenceController.DISABLED_FOR_USER:
                return AVAILABILITY_DISABLED_FOR_USER;
            case BasePreferenceController.DISABLED_DEPENDENT_SETTING:
                return AVAILABILITY_DISABLED_DEPENDENT_SETTING;
            default:
                return AVAILABILITY_UNSUPPORTED;
        }
    }

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final BasePreferenceController controller =
                SliceBuilderUtils.getPreferenceController(context, sliceData);
        final int currentValue =
                controller instanceof TogglePreferenceController
                        ? (((TogglePreferenceController) controller).isChecked() ? 1 : 0)
                        : UNKNOWN_VALUE;
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, mapAvailability(controller.getAvailabilityStatus()))
                .add(
                        INTENT,
                        getIntentString(
                                context,
                                sliceData.getKey(),
                                sliceData.getFragmentClassName(),
                                sliceData.getScreenTitle().toString(),
                                sliceData.getHighlightMenuRes()))
                .add(ICON, sliceData.getIconResource());
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        final BasePreferenceController controller =
                SliceBuilderUtils.getPreferenceController(context, sliceData);
        if (!(controller instanceof TogglePreferenceController)) {
            return new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        }
        final TogglePreferenceController toggleController = (TogglePreferenceController) controller;
        final int currentValue = toggleController.isChecked() ? 1 : 0;
        // Unlike the access cursor, stock reports the raw availability status here.
        final int availabilityStatus = controller.getAvailabilityStatus();
        if (!shouldChangeValue(availabilityStatus, currentValue, newValue)
                || !toggleController.setChecked(newValue == 1)) {
            newValue = currentValue;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, availabilityStatus)
                .add(
                        INTENT,
                        SliceBuilderUtils.getContentIntent(context, sliceData)
                                .toUri(/* flags= */ 0))
                .add(ICON, sliceData.getIconResource());
        return cursor;
    }

    private static String getIntentString(
            Context context,
            String key,
            String fragmentClassName,
            String screenTitle,
            int highlightMenuRes) {
        return SliceBuilderUtils.buildSearchResultPageIntent(
                        context,
                        fragmentClassName,
                        key,
                        screenTitle,
                        SettingsEnums.TRAMPOLINE_SETTINGS_EVENT,
                        highlightMenuRes)
                .toUri(/* flags= */ 0);
    }
}
