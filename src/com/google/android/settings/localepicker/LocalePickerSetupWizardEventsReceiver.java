/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.localepicker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.LocaleList;
import android.util.Log;

import com.android.internal.app.LocalePicker;
import com.android.internal.app.LocaleStore;

import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class LocalePickerSetupWizardEventsReceiver extends BroadcastReceiver {
    private static final String TAG = "SetupWizardEventsReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Objects.equals(
                intent.getAction(), "com.google.android.setupwizard.SETUP_WIZARD_FINISHED")) {
            return;
        }
        LocaleList localeList = LocaleList.getDefault();
        if (localeList.isEmpty()) {
            return;
        }
        Locale locale = localeList.get(0);
        if (!locale.getCountry().isEmpty()) {
            return;
        }
        Locale localeWithRegion = getLocaleWithDefaultRegion(context, locale);
        if (localeWithRegion == null) {
            Log.w(TAG, "Cannot find default region for " + locale.toLanguageTag());
            return;
        }
        Locale[] locales = new Locale[localeList.size()];
        locales[0] = preserveExtensions(locale, localeWithRegion);
        for (int i = 1; i < localeList.size(); i++) {
            locales[i] = localeList.get(i);
        }
        LocaleList newLocaleList = new LocaleList(locales);
        Log.d(
                TAG,
                "updateLocales: "
                        + localeList.toLanguageTags()
                        + " -> "
                        + newLocaleList.toLanguageTags());
        LocalePicker.updateLocales(newLocaleList);
    }

    private static Locale getLocaleWithDefaultRegion(Context context, Locale locale) {
        for (LocaleStore.LocaleInfo localeInfo :
                LocaleStore.getLevelLocales(context, new HashSet<>(), null, true)) {
            if (sameLanguageAndScript(localeInfo.getLocale(), locale)) {
                Set<LocaleStore.LocaleInfo> regions =
                        LocaleStore.getLevelLocales(context, new HashSet<>(), localeInfo, true);
                if (regions != null && !regions.isEmpty()) {
                    return regions.iterator().next().getLocale();
                }
                break;
            }
        }
        return null;
    }

    /** Copies the extensions (e.g. -u-nu-) of {@code source} onto {@code target}. */
    private static Locale preserveExtensions(Locale source, Locale target) {
        Set<Character> extensionKeys = source.getExtensionKeys();
        if (extensionKeys.isEmpty()) {
            return target;
        }
        Locale.Builder builder = new Locale.Builder().setLocale(target);
        for (Character key : extensionKeys) {
            builder.setExtension(key, source.getExtension(key));
        }
        return builder.build();
    }

    private static boolean sameLanguageAndScript(Locale locale, Locale locale2) {
        String language = locale.getLanguage();
        String language2 = locale2.getLanguage();
        String script = locale.getScript();
        String script2 = locale2.getScript();
        if (!language.equals(language2)) {
            return false;
        }
        if (script.isEmpty() || script2.isEmpty()) {
            return true;
        }
        return script.equals(script2);
    }
}
