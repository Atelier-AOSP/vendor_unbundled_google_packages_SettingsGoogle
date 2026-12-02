/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.retaildemo;

import android.app.Activity;
import android.os.Bundle;
import android.os.LocaleList;
import android.provider.Settings;

import com.android.internal.app.LocalePicker;

/** Lets the retail demo app set the system locales. */
public class RetailDemoLocaleUpdateActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final RetailDemoLocaleUpdateController controller =
                new RetailDemoLocaleUpdateController(this);
        if (!controller.isPassEachCondition()) {
            finishActivityAndSendResult(RESULT_CANCELED);
            return;
        }
        final LocaleList locales =
                getIntent()
                        .getExtras()
                        .getParcelable(Settings.EXTRA_EXPLICIT_LOCALES, LocaleList.class);
        final boolean updatable = RetailDemoLocaleUpdateController.checkLocalesUpdatable(locales);
        finishActivityAndSendResult(updatable ? RESULT_OK : RESULT_CANCELED);
        if (updatable) {
            LocalePicker.updateLocales(locales);
        }
    }

    private void finishActivityAndSendResult(int resultCode) {
        setResult(resultCode);
        finish();
    }
}
