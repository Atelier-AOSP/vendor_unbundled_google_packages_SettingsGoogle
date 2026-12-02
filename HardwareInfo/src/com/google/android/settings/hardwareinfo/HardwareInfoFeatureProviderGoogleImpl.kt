/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.hardwareinfo

import android.os.Build
import android.util.Log
import com.android.settings.deviceinfo.hardwareinfo.HardwareInfoFeatureProvider
import com.android.settings.deviceinfo.regulatory.RegulatoryInfo

object HardwareInfoFeatureProviderGoogleImpl : HardwareInfoFeatureProvider {
    private const val TAG = "HardwareInfoFeatureProviderImpl"

    override val manufacturedYear: String?
        get() =
            try {
                // The first serial digit is the last digit of the year: 9 is 2019, 0-8 are 2020s.
                val yearDigit = Integer.valueOf(Build.getSerial().substring(0, 1))
                ((if (yearDigit >= 9) 2010 else 2020) + yearDigit).toString()
            } catch (e: Exception) {
                Log.e(TAG, "Could not parse manufactured year from serial.", e)
                null
            }

    override val countryOfOriginLabel: String = getCountryOfOriginLabel(RegulatoryInfo.getCoo())

    fun getCountryOfOriginLabel(coo: String): String =
        when (coo) {
            "CN" -> "Made in China"
            "IN" -> "Made in India"
            "VN" -> "Made in Vietnam"
            "TH" -> "Made in Thailand"
            else -> ""
        }
}
