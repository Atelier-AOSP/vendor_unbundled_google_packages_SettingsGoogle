/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty

import android.content.Context
import com.google.android.settings.R
import java.util.Locale

/** A warranty of one country of purchase, optionally in one language. */
class WarrantyInfo(context: Context, country: String, language: String?, val gpn: String) {
    private val countryLabel: String? =
        if (country.isEmpty()) null else Locale.forLanguageTag(country).displayCountry
    private val languageLabel: String? =
        if (language.isNullOrEmpty()) null else Locale.forLanguageTag(language).displayLanguage

    val displayName: String? =
        when {
            countryLabel.isNullOrEmpty() -> null
            languageLabel.isNullOrEmpty() -> countryLabel
            else ->
                context.getString(
                    R.string.warranty_country_information,
                    countryLabel,
                    languageLabel,
                )
        }

    init {
        require(!displayName.isNullOrEmpty() && gpn.isNotEmpty()) {
            "Invalid arguments to create a warranty info."
        }
    }

    fun getWarranty(context: Context): String? = WarrantyUtils.readRawFile(context, gpn)
}
