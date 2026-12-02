/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.bluetooth

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.common.collect.ImmutableList

/**
 * Registered for A2DP and headset connection state changes. Stock's onReceive handles nothing: the
 * profile retry data below (a "settings_profile_retry" DataStore and a headset model list) has no
 * reader left in stock.
 */
class BluetoothProfileStateChangeReceiver : BroadcastReceiver() {

    private val bluetoothFiendlyNameModelPatterns =
        listOf(
            ModelPattern("Ultra Easy > Others", "ultra easy"),
            ModelPattern("Zhuhai Jieli > Others", "zhuhaijieli"),
            ModelPattern("Jabra > Elite 7 Active", "jabra elite 7 active"),
            ModelPattern("Jabra > Elite 7 Pro", "jabra elite 7 pro"),
            ModelPattern("Jabra > Evolve 2", "jabra evolve 2"),
            ModelPattern("Jabra > Others", "jabra"),
            ModelPattern("Google > Pixel Buds Pro 2(Largo)", "pixel buds pro 2"),
            ModelPattern("Google > Pixel Buds Pro(Allegro)", "pixel buds pro"),
            ModelPattern("Google > Pixel Buds A-Series(Stretto)", "pixel buds a-series"),
            ModelPattern("Google > Others", "google"),
            ModelPattern("Texas instruments > Others", "texasinstruments"),
            ModelPattern("Logilink > Others", "logilink"),
            ModelPattern("Realtek > Others", "realteksemiconductor"),
            ModelPattern("Apple > Airpods Pro(all models)", "airpods pro"),
            ModelPattern("Apple > Airpods(all models)", "airpods"),
            ModelPattern("Apple > Others", "apple"),
            ModelPattern("Action > Others", "actionssemiconductor"),
            ModelPattern("Anker > Others", "anker"),
            ModelPattern("Soundcore > Others", "soundcore"),
            ModelPattern("JBL > Others", "jbl"),
            ModelPattern("Oneplus > Others", "oneplus"),
            ModelPattern("Skullcandy > Others", "skullcandy"),
            ModelPattern("Sony > WH1000-XM4", "wh-1000xm4"),
            ModelPattern("Sony > WH1000-Others", "wh-1000"),
            ModelPattern("Sony > Others", "sony"),
            ModelPattern("Oppo > Others", "oppo"),
            ModelPattern("Bose > Others", "bose"),
            ModelPattern("Samsung > Galaxy", "galaxy"),
            ModelPattern("Samsung > Others", "samsung"),
            ModelPattern("Beats > Others", "beats"),
        )

    override fun onReceive(context: Context, intent: Intent) {}

    data class ModelPattern(val model: String, val regex_pattern: String)

    companion object {
        private val DATA_STORE_KEY_A2DP_DISALLOW_RETRY =
            stringSetPreferencesKey("a2dp_disallow_retry")
        private val DATA_STORE_KEY_HEADSET_DISALLOW_RETRY =
            stringSetPreferencesKey("headset_disallow_retry")
        private val DATA_STORE_KEY_A2DP_WAIT_FOR_RETRYING =
            stringSetPreferencesKey("a2dp_disallow_delay")
        private val DATA_STORE_KEY_HEADSET_WAIT_FOR_RETRYING =
            stringSetPreferencesKey("headset_disallow_delay")
        private val DATA_STORE_KEY_RETRY_DELAY_PREFIX = "retry_delay"

        private val Context.dataStore: DataStore<Preferences> by
            preferencesDataStore(
                name = "settings_profile_retry",
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            )

        private val RETRY_DELAY_MILLIS_CHOICES: ImmutableList<Long> =
            ImmutableList.of(3000L, 10000L, 20000L, 30000L)
    }
}
